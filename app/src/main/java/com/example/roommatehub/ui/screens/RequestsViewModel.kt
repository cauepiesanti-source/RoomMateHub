package com.example.roommatehub.ui.screens

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.roommatehub.repository.InterestRepository
import com.example.roommatehub.repository.InterestRow
import com.example.roommatehub.repository.OwnerContact
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

sealed interface RequestsState {
    object Loading : RequestsState
    data class Ready(val rows: List<InterestRow>) : RequestsState
    data class Failed(val message: String) : RequestsState
}

class RequestsViewModel(
    private val uid: String, private val owner: Boolean,
    private val repository: InterestRepository = InterestRepository()
) : ViewModel() {
    private val lock = Mutex()
    private val _state = MutableStateFlow<RequestsState>(RequestsState.Loading)
    val state = _state.asStateFlow()
    private val _busy = MutableStateFlow(false)
    val busy = _busy.asStateFlow()
    private val _message = MutableStateFlow<String?>(null)
    val message = _message.asStateFlow()

    fun refresh() {
        if (!_busy.compareAndSet(false, true)) return
        viewModelScope.launch {
            try { lock.withLock { reload() } }
            finally { _busy.value = false }
        }
    }

    private suspend fun reload() {
        _state.value = RequestsState.Loading
        try {
            _state.value = RequestsState.Ready(repository.list(uid, owner))
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) {
            Log.w("InterestRequests", "Falha ao atualizar solicitações", e)
            _state.value = RequestsState.Failed("Não foi possível consultar solicitações. Tente novamente.")
        }
    }

    fun act(row: InterestRow, approve: Boolean? = null) {
        if (!_busy.compareAndSet(false, true)) return
        viewModelScope.launch {
            try {
                lock.withLock {
                    _message.value = null
                    try {
                        if (owner) repository.decide(uid, row, requireNotNull(approve))
                        else repository.cancel(uid, row)
                        _message.value = if (owner) "Decisão registrada." else "Solicitação cancelada."
                    } catch (e: CancellationException) { throw e }
                    catch (e: Exception) {
                        Log.w("InterestRequests", "Resultado da operação não confirmado", e)
                        _message.value = "Não foi possível confirmar a operação. Confira o estado atualizado."
                    }
                    reload()
                }
            } finally { _busy.value = false }
        }
    }

    // Sensitive contact is never stored in ViewModel or SavedStateHandle.
    suspend fun contact(row: InterestRow): OwnerContact {
        require(!owner)
        return repository.contact(uid, row)
    }

    companion object {
        fun factory(uid: String, owner: Boolean): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    require(modelClass == RequestsViewModel::class.java)
                    return RequestsViewModel(uid, owner) as T
                }
            }
    }
}
