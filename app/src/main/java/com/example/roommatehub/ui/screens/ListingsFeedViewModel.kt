package com.example.roommatehub.ui.screens

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.roommatehub.data.Listing
import com.example.roommatehub.data.ListingStatus
import com.example.roommatehub.repository.ListingDeletionResult
import com.example.roommatehub.repository.ListingRepository
import com.example.roommatehub.repository.InterestRepository
import com.example.roommatehub.repository.InterestState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn

sealed interface ListingsFeedState {
    object Loading : ListingsFeedState
    data class Ready(
        val listings: List<Listing>,
        val fromCache: Boolean
    ) : ListingsFeedState
    data class Failed(val message: String) : ListingsFeedState
}

@OptIn(ExperimentalCoroutinesApi::class)
class ListingsFeedViewModel(
    private val viewerId: String,
    private val ownOnly: Boolean,
    private val repository: ListingRepository,
    private val interests: InterestRepository? = null
) : ViewModel() {
    private val attempts = MutableStateFlow(0)
    private val _deletingId = MutableStateFlow<String?>(null)
    val deletingId: kotlinx.coroutines.flow.StateFlow<String?> = _deletingId
    private val _deletionMessage = MutableStateFlow<String?>(null)
    val deletionMessage: kotlinx.coroutines.flow.StateFlow<String?> = _deletionMessage

    private val interestLock = Mutex()
    private val _interestStates = MutableStateFlow<Map<String, InterestState>>(emptyMap())
    val interestStates: kotlinx.coroutines.flow.StateFlow<Map<String, InterestState>> = _interestStates
    private val _interestBusy = MutableStateFlow<String?>(null)
    val interestBusy: kotlinx.coroutines.flow.StateFlow<String?> = _interestBusy
    private val _interestLoading = MutableStateFlow(false)
    val interestLoading: kotlinx.coroutines.flow.StateFlow<Boolean> = _interestLoading
    private val _interestMessage = MutableStateFlow<String?>(null)
    val interestMessage: kotlinx.coroutines.flow.StateFlow<String?> = _interestMessage

    // Called by the foreground feed effect, so retries stop when the screen
    // is left or the activity goes into the background.
    suspend fun refreshInterests(listingIds: List<String>) {
        val service = interests ?: return
        interestLock.withLock {
            _interestLoading.value = true
            // Retain confirmed labels during a normal refresh; actions remain
            // disabled while a query is in flight. Unknown/new IDs stay disabled.
            _interestStates.value = _interestStates.value.filterKeys { it in listingIds }
            try {
                _interestStates.value = service.states(viewerId, listingIds)
                _interestMessage.value = null
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Log.w("InterestRequests", "Falha ao consultar solicitações", error)
                _interestStates.value = emptyMap()
                _interestMessage.value = "Não foi possível consultar suas solicitações."
            } finally {
                _interestLoading.value = false
            }
        }
    }

    fun manifestInterest(listing: Listing) {
        val service = interests ?: return
        if (ownOnly || listing.status != ListingStatus.ACTIVE ||
            _interestStates.value[listing.id] != InterestState.AVAILABLE ||
            _interestLoading.value
        ) return
        if (!_interestBusy.compareAndSet(null, listing.id)) return
        viewModelScope.launch {
            try {
                interestLock.withLock {
                    if (_interestStates.value[listing.id] != InterestState.AVAILABLE) return@withLock
                    _interestMessage.value = null
                    try {
                        val result = service.manifest(viewerId, listing.id)
                        _interestStates.value = _interestStates.value + (listing.id to result)
                        // The button itself reflects the confirmed server state.
                    } catch (error: CancellationException) {
                        throw error
                    } catch (error: Exception) {
                        Log.w("InterestRequests", "Resultado da manifestação não confirmado", error)
                        // An ambiguous network result must not enable a second attempt
                        // until the current server state has been checked.
                        _interestStates.value = _interestStates.value - listing.id
                        _interestMessage.value = "Não foi possível confirmar a solicitação. O estado será consultado novamente."
                    }
                }
            } finally {
                _interestBusy.value = null
            }
        }
    }

    val state = attempts.flatMapLatest {
        val feed: Flow<ListingsFeedState> =
            repository.observePublishedListings(viewerId, ownOnly).map {
                ListingsFeedState.Ready(it.listings, it.fromCache)
            }

        feed.onStart { emit(ListingsFeedState.Loading) }
            .catch { error ->
                Log.e("ListingsFeed", "Falha ao consultar anúncios", error)
                val message = when ((error as? FirebaseFirestoreException)?.code) {
                    FirebaseFirestoreException.Code.FAILED_PRECONDITION ->
                        "Feed indisponível. Verifique os índices do Firestore."
                    FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                        "Não foi possível acessar os anúncios. Confira a sessão e as permissões."
                    else -> "Não foi possível carregar os anúncios. Tente novamente."
                }
                emit(ListingsFeedState.Failed(message))
            }
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(stopTimeoutMillis = 0, replayExpirationMillis = 0),
        ListingsFeedState.Loading
    )

    fun retry() {
        attempts.value++
    }

    fun dismissDeletionMessage() {
        _deletionMessage.value = null
    }

    fun deleteListing(listing: Listing) {
        if (!ownOnly || listing.ownerId != viewerId ||
            listing.status !in setOf(ListingStatus.ACTIVE, ListingStatus.DELETING)
        ) return
        if (!_deletingId.compareAndSet(null, listing.id)) return
        _deletionMessage.value = null

        viewModelScope.launch {
            try {
                _deletionMessage.value = when (
                    repository.deleteListing(viewerId, listing.id, listing.revision)
                ) {
                    ListingDeletionResult.Deleted -> "Anúncio excluído."
                    ListingDeletionResult.Changed ->
                        "O anúncio foi alterado. Confira os dados e confirme novamente."
                    ListingDeletionResult.Pending ->
                        "Exclusão pendente. Tente concluir a exclusão após restabelecer a conexão."
                    ListingDeletionResult.Unconfirmed ->
                        "Não foi possível confirmar a exclusão. Confira a conexão e o estado do anúncio antes de tentar novamente."
                }
            } finally {
                _deletingId.value = null
            }
        }
    }

    suspend fun loadImage(listing: Listing, path: String): ByteArray =
        repository.loadPublishedImage(viewerId, listing, path)

    companion object {
        fun factory(context: Context, viewerId: String, ownOnly: Boolean): ViewModelProvider.Factory {
            val appContext = context.applicationContext
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    require(modelClass == ListingsFeedViewModel::class.java)
                    return ListingsFeedViewModel(
                        viewerId,
                        ownOnly,
                        ListingRepository(appContext.contentResolver),
                        if (ownOnly) null else InterestRepository()
                    ) as T
                }
            }
        }
    }
}
