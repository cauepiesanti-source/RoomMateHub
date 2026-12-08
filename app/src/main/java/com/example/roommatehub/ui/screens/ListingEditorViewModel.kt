package com.example.roommatehub.ui.screens

import android.content.ContentResolver
import android.net.Uri
import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.roommatehub.data.Listing
import com.example.roommatehub.data.ListingImageDraft
import com.example.roommatehub.repository.*
import com.example.roommatehub.ui.forms.listing.ListingFormRules
import com.example.roommatehub.ui.forms.listing.ListingFormState
import com.example.roommatehub.utils.MAX_IMAGES
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.util.UUID

class ListingEditorViewModel(
    private val ownerId: String,
    private val listingId: String?,
    private val resolver: ContentResolver,
    private val repository: ListingRepository
) : ViewModel() {
    val form = ListingFormState()

    val editing: Boolean
        get() = listingId != null

    var loading by mutableStateOf(false)
        private set

    var saving by mutableStateOf(false)
        private set

    var saveProgress by mutableStateOf<ListingSaveProgress?>(null)
        private set

    var loadError by mutableStateOf<String?>(null)
        private set

    var message by mutableStateOf<String?>(null)
        private set

    var savedListing by mutableStateOf<Listing?>(null)
        private set

    var cleanupPending by mutableStateOf(emptyList<String>())
        private set

    var requiresReload by mutableStateOf(false)
        private set

    private var original: Listing? = null

    private var pendingAttempt by
    mutableStateOf<ListingSaveAttempt?>(null)

    val resultUnknown: Boolean
        get() = pendingAttempt != null

    val blocked: Boolean
        get() = loading || saving || resultUnknown

    val canEdit: Boolean
        get() = !blocked &&
                !requiresReload &&
                savedListing == null &&
                loadError == null

    init {
        if (editing) reload()
    }

    fun reload() {
        val id = listingId ?: return
        if (saving || resultUnknown) return

        viewModelScope.launch {
            loading = true
            loadError = null
            message = null

            try {
                val loaded = repository.load(ownerId, id)
                original = loaded
                form.load(loaded)
                requiresReload = false
                savedListing = null
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                loadError = "Não foi possível carregar o anúncio. " +
                        "Confira a conexão e tente novamente."
            } finally {
                loading = false
            }
        }
    }

    fun addImages(uris: List<Uri>) {
        if (!canEdit) return

        val images = form.draft.images.toMutableList()
        var rejected = false

        for (uri in uris.distinct()) {
            if (
                images.filterIsInstance<ListingImageDraft.Local>()
                    .any { it.uri == uri }
            ) continue

            if (images.size >= MAX_IMAGES) {
                rejected = true
                continue
            }

            val mime = resolver.getType(uri)
            val extension = when (mime) {
                "image/jpeg" -> "jpg"
                "image/png" -> "png"
                "image/webp" -> "webp"
                else -> null
            }

            if (mime == null || extension == null) {
                rejected = true
                continue
            }

            images += ListingImageDraft.Local(
                id = UUID.randomUUID().toString(),
                uri = uri,
                mimeType = mime,
                extension = extension
            )
        }

        form.setImages(images)
        message = if (rejected) {
            "Use até $MAX_IMAGES imagens JPEG, PNG ou WebP. " +
                    "Cada arquivo deve ter no máximo 5 MiB."
        } else {
            null
        }
    }

    fun reset() {
        if (!canEdit) return
        form.restoreOriginal()
        message = null
    }

    fun save() {
        if (!canEdit) return

        if (!form.submit()) {
            message = "Confira os campos indicados."
            return
        }

        if (editing && !form.hasUnsavedChanges) {
            message = "Nenhuma alteração para salvar."
            return
        }

        val attempt = try {
            repository.newAttempt(
                ownerId = ownerId,
                original = original,
                input = ListingFormRules.toInput(
                    form.draft.fields,
                    form.draft.description
                ),
                images = form.draft.images
            )
        } catch (_: Exception) {
            message = "Não foi possível preparar o salvamento."
            return
        }

        viewModelScope.launch {
            saving = true
            saveProgress = null
            message = null
            try {
                applyResult(repository.save(attempt) { progress ->
                    saveProgress = progress
                })
            } finally {
                saveProgress = null
                saving = false
            }
        }
    }

    fun verifyResult() {
        val attempt = pendingAttempt ?: return
        if (saving) return

        viewModelScope.launch {
            saving = true
            try {
                applyResult(repository.reconcile(attempt))
            } finally {
                saving = false
            }
        }
    }

    private fun applyResult(result: ListingSaveResult) {
        when (result) {
            is ListingSaveResult.Saved -> {
                pendingAttempt = null
                original = result.listing
                form.load(result.listing)
                savedListing = result.listing
                cleanupPending =
                    (cleanupPending + result.cleanupPending).distinct()
                message = null
            }

            is ListingSaveResult.Failed -> {
                pendingAttempt = null
                cleanupPending =
                    (cleanupPending + result.cleanupPending).distinct()

                if (editing) {
                    val previous = original
                    val current = result.current

                    val sameContent =
                        previous != null &&
                                current != null &&
                                previous.input == current.input &&
                                previous.imagePaths == current.imagePaths

                    if (sameContent) {
                        // Atualiza apenas a revisão técnica da base.
                        original = current
                    } else {
                        requiresReload = true
                    }
                }

                message = if (requiresReload) {
                    "O anúncio mudou ou não está mais disponível. " +
                            "Recarregue antes de salvar novamente."
                } else {
                    result.message
                }
            }

            is ListingSaveResult.Unknown -> {
                pendingAttempt = result.attempt
                message = "Não foi possível confirmar o resultado. " +
                        "Restabeleça a conexão e use “Verificar resultado”. " +
                        "Anúncio: ${result.attempt.listingId}"
            }
        }
    }

    fun retryCleanup() {
        if (saving || cleanupPending.isEmpty() || resultUnknown) return

        viewModelScope.launch {
            saving = true
            try {
                cleanupPending =
                    repository.cleanup(ownerId, cleanupPending)
            } finally {
                saving = false
            }
        }
    }

    suspend fun loadImage(path: String): ByteArray =
        repository.loadImage(ownerId, path)

    companion object {
        fun factory(
            ownerId: String,
            listingId: String?,
            resolver: ContentResolver
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                override fun <T : ViewModel> create(
                    modelClass: Class<T>
                ): T {
                    require(
                        modelClass.isAssignableFrom(
                            ListingEditorViewModel::class.java
                        )
                    )

                    @Suppress("UNCHECKED_CAST")
                    return ListingEditorViewModel(
                        ownerId = ownerId,
                        listingId = listingId,
                        resolver = resolver,
                        repository = ListingRepository(resolver)
                    ) as T
                }
            }
    }
}