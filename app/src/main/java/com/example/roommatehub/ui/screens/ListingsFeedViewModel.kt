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
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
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
    private val repository: ListingRepository
) : ViewModel() {
    private val attempts = MutableStateFlow(0)
    private val _deletingId = MutableStateFlow<String?>(null)
    val deletingId: kotlinx.coroutines.flow.StateFlow<String?> = _deletingId
    private val _deletionMessage = MutableStateFlow<String?>(null)
    val deletionMessage: kotlinx.coroutines.flow.StateFlow<String?> = _deletionMessage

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
                        ListingRepository(appContext.contentResolver)
                    ) as T
                }
            }
        }
    }
}
