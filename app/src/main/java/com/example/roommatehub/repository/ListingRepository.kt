package com.example.roommatehub.repository

import android.content.ContentResolver
import android.util.LruCache
import com.example.roommatehub.data.*
import com.example.roommatehub.utils.MAX_IMAGES
import com.example.roommatehub.utils.ImageCompressor
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageException
import com.google.firebase.storage.StorageMetadata
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.UUID
import kotlinx.coroutines.CancellationException
import android.util.Log

const val MAX_LISTING_IMAGE_BYTES = 5 * 1024 * 1024

data class ListingUpload(
    val image: ListingImageDraft.Local,
    val storagePath: String
)

data class ListingSaveAttempt(
    val ownerId: String,
    val listingId: String,
    val mutationId: String,
    val original: Listing?,
    val input: ListingInput,
    val imagePaths: List<String>,
    val uploads: List<ListingUpload>
)

sealed interface ListingSaveResult {
    data class Saved(
        val listing: Listing,
        val cleanupPending: List<String>
    ) : ListingSaveResult

    data class Failed(
        val message: String,
        val current: Listing?,
        val cleanupPending: List<String>
    ) : ListingSaveResult

    data class Unknown(
        val attempt: ListingSaveAttempt
    ) : ListingSaveResult
}

enum class ListingSavePhase {
    VALIDATING, COMPRESSING, UPLOADING, FINALIZING, RECOVERING
}

data class ListingSaveProgress(
    val phase: ListingSavePhase,
    val completedImages: Int,
    val totalImages: Int,
    val preparedImages: Int = 0
)

private data class PreparedListingUpload(
    val imageNumber: Int,
    val storagePath: String,
    val bytes: ByteArray
)

private class ListingImagePreparationException(
    val imageNumber: Int,
    cause: Exception
) : Exception("Não foi possível preparar a foto $imageNumber.", cause)

data class ListingFeedSnapshot(
    val listings: List<Listing>,
    val fromCache: Boolean
)

private data class Resolution(
    val committed: Boolean,
    val current: Listing?
)

class ListingRepository(
    private val resolver: ContentResolver,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firestore: FirebaseFirestore =
        FirebaseFirestore.getInstance(),
    private val storage: FirebaseStorage =
        FirebaseStorage.getInstance()
) {
    private val listings = firestore.collection("listings")

    // Per-repository, bounded in-memory cache. Published photo paths are immutable.
    private val feedImages = object : LruCache<String, ByteArray>(20 * 1024 * 1024) {
        override fun sizeOf(key: String, value: ByteArray): Int = value.size
    }
    private val feedImageSlots = Semaphore(3)

    private fun requireVerifiedViewer(viewerId: String) {
        val user = auth.currentUser
        require(user?.uid == viewerId && user.isEmailVerified) {
            "Sessão não disponível ou e-mail não verificado."
        }
    }

    /**
     * Tenants see ACTIVE only. Owners also see their DELETING records so
     * interrupted deletions can be resumed after reopening the app.
     */
    fun observePublishedListings(
        viewerId: String,
        ownOnly: Boolean
    ): Flow<ListingFeedSnapshot> = callbackFlow {
        requireVerifiedViewer(viewerId)

        val query: Query = if (ownOnly) {
            listings.whereEqualTo("ownerId", viewerId)
                .whereIn("status", listOf(ListingStatus.ACTIVE.name, ListingStatus.DELETING.name))
        } else {
            listings.whereEqualTo("status", ListingStatus.ACTIVE.name)
        }.orderBy("createdAt", Query.Direction.DESCENDING)

        val registration = query.addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
            if (error != null) {
                close(error)
            } else if (snapshot != null) {
                try {
                    requireVerifiedViewer(viewerId)
                    val results = snapshot.documents.map(Listing::fromDocument)
                    check(results.all {
                        if (ownOnly) {
                            it.ownerId == viewerId &&
                                    it.status in setOf(ListingStatus.ACTIVE, ListingStatus.DELETING)
                        } else {
                            it.status == ListingStatus.ACTIVE
                        }
                    })
                    trySend(ListingFeedSnapshot(results, snapshot.metadata.isFromCache))
                } catch (exception: Exception) {
                    close(exception)
                }
            }
        }
        awaitClose { registration.remove() }
    }

    /**
     * Read published images with the signed-in SDK, never through public download URLs.
     * Server-side Storage rules remain the authorization boundary.
     */
    suspend fun loadPublishedImage(
        viewerId: String,
        listing: Listing,
        storagePath: String
    ): ByteArray {
        requireVerifiedViewer(viewerId)
        require(listing.status == ListingStatus.ACTIVE)
        require(storagePath in listing.imagePaths)
        require(storagePath.startsWith("listing-images/${listing.ownerId}/${listing.id}/"))
        feedImages.get(storagePath)?.let { return it }

        return feedImageSlots.withPermit {
            requireVerifiedViewer(viewerId)
            feedImages.get(storagePath)?.let { return@withPermit it }
            val bytes = storage.reference.child(storagePath)
                .getBytes(MAX_LISTING_IMAGE_BYTES.toLong())
                .await()
            requireVerifiedViewer(viewerId)
            feedImages.put(storagePath, bytes)
            bytes
        }
    }

    private fun checkUid(ownerId: String) {
        require(auth.currentUser?.uid == ownerId) {
            "A sessão mudou. Entre novamente antes de salvar."
        }
    }

    private suspend fun requireOwner(ownerId: String) {
        checkUid(ownerId)

        val profile = firestore.collection("users")
            .document(ownerId)
            .get(Source.SERVER)
            .await()

        require(profile.getString("accountType") == "Owner") {
            "Não foi possível confirmar o perfil Owner."
        }
    }

    suspend fun load(ownerId: String, listingId: String): Listing {
        requireOwner(ownerId)

        val listing = Listing.fromDocument(
            listings.document(listingId)
                .get(Source.SERVER)
                .await()
        )

        require(listing.ownerId == ownerId) {
            "Este anúncio pertence a outro usuário."
        }
        require(listing.status == ListingStatus.ACTIVE) {
            "Este anúncio ainda não está disponível para edição."
        }

        return listing
    }

    /**
     * Hide the listing on the server before deleting its photos. The DELETING
     * document keeps the immutable paths until cleanup succeeds. All phases
     * are retryable; a stale confirmation cannot delete a newer ACTIVE revision.
     */
    suspend fun deleteListing(
        ownerId: String,
        listingId: String,
        expectedRevision: Long
    ): ListingDeletionResult = withContext(NonCancellable) {
        try {
            requireVerifiedViewer(ownerId)
            requireOwner(ownerId)
            val reference = listings.document(listingId)
            val mutationId = "delete:" + UUID.randomUUID()

            val marked = firestore.runTransaction { transaction ->
                checkUid(ownerId)
                val snapshot = transaction.get(reference)
                if (!snapshot.exists()) {
                    ListingDeletionStart.Absent
                } else {
                    val current = Listing.fromDocument(snapshot)
                    check(current.ownerId == ownerId)
                    when (current.status) {
                        ListingStatus.DELETING -> ListingDeletionStart.Marked(current.imagePaths)
                        ListingStatus.ACTIVE -> {
                            if (current.revision != expectedRevision) {
                                ListingDeletionStart.Changed
                            } else {
                                transaction.update(
                                    reference,
                                    mapOf(
                                        "status" to ListingStatus.DELETING.name,
                                        "revision" to current.revision + 1L,
                                        "lastMutationId" to mutationId,
                                        "updatedAt" to FieldValue.serverTimestamp()
                                    )
                                )
                                ListingDeletionStart.Marked(current.imagePaths)
                            }
                        }
                        ListingStatus.CREATING -> ListingDeletionStart.Changed
                    }
                }
            }.await()

            val result = when (marked) {
                ListingDeletionStart.Absent -> ListingDeletionResult.Deleted
                ListingDeletionStart.Changed -> ListingDeletionResult.Changed
                is ListingDeletionStart.Marked -> {
                    val prefix = "listing-images/$ownerId/$listingId/"
                    require(marked.paths.all { it.startsWith(prefix) })
                    marked.paths.forEach { feedImages.remove(it) }

                    finishListingDeletion(
                        paths = marked.paths,
                        removeImages = { paths -> cleanup(ownerId, paths) },
                        removeDocument = {
                            // A second device can finish the same deletion.
                            // Never delete an ACTIVE or different document here.
                            firestore.runTransaction { transaction ->
                                checkUid(ownerId)
                                val snapshot = transaction.get(reference)
                                if (snapshot.exists()) {
                                    val current = Listing.fromDocument(snapshot)
                                    check(current.ownerId == ownerId)
                                    check(current.status == ListingStatus.DELETING)
                                    check(current.imagePaths == marked.paths)
                                    transaction.delete(reference)
                                }
                                Unit
                            }.await()
                        }
                    )
                }
            }
            Log.d("ListingRepository", "Exclusão $listingId: $result")
            result
        } catch (exception: Exception) {
            Log.e("ListingRepository", "Não foi possível confirmar exclusão de $listingId", exception)
            // Do not guess whether the marking/final transaction committed.
            // The server-backed feed exposes DELETING for retry if it did.
            ListingDeletionResult.Unconfirmed
        }
    }

    fun newAttempt(
        ownerId: String,
        original: Listing?,
        input: ListingInput,
        images: List<ListingImageDraft>
    ): ListingSaveAttempt {
        checkUid(ownerId)
        require(images.size <= MAX_IMAGES)
        require(images.map { it.id }.distinct().size == images.size)
        require(original == null || original.ownerId == ownerId)

        val listingId = original?.id ?: listings.document().id
        val uploads = mutableListOf<ListingUpload>()

        val paths = images.map { image ->
            when (image) {
                is ListingImageDraft.Remote -> {
                    require(
                        original != null &&
                                image.storagePath in original.imagePaths
                    ) {
                        "Referência de imagem inválida."
                    }
                    image.storagePath
                }

                is ListingImageDraft.Local -> {
                    val expectedExtension = when (image.mimeType) {
                        "image/jpeg" -> "jpg"
                        "image/png" -> "png"
                        "image/webp" -> "webp"
                        else -> error("Formato de imagem não suportado.")
                    }

                    require(image.extension == expectedExtension)

                    val path = "listing-images/$ownerId/$listingId/" +
                            "${UUID.randomUUID()}.webp"

                    uploads += ListingUpload(image, path)
                    path
                }
            }
        }

        return ListingSaveAttempt(
            ownerId = ownerId,
            listingId = listingId,
            mutationId = UUID.randomUUID().toString(),
            original = original,
            input = input,
            imagePaths = paths,
            uploads = uploads
        )
    }

    suspend fun save(
        attempt: ListingSaveAttempt,
        onProgress: (ListingSaveProgress) -> Unit = {}
    ): ListingSaveResult = withContext(NonCancellable) {
        val totalImages = attempt.uploads.size
        var completedImages = 0
        var preparedImages = 0

        fun report(phase: ListingSavePhase) {
            onProgress(
                ListingSaveProgress(phase, completedImages, totalImages, preparedImages)
            )
        }

        report(ListingSavePhase.VALIDATING)
        try {
            requireOwner(attempt.ownerId)
        } catch (_: Exception) {
            return@withContext ListingSaveResult.Failed(
                message = "Não foi possível validar a sessão Owner. " +
                        "Confira a conexão e tente novamente.",
                current = attempt.original,
                cleanupPending = emptyList()
            )
        }

        try {
            val reference = listings.document(attempt.listingId)

            if (attempt.original == null) {
                firestore.runTransaction { transaction ->
                    checkUid(attempt.ownerId)
                    check(!transaction.get(reference).exists()) {
                        "O ID do anúncio já está em uso."
                    }

                    transaction.set(
                        reference,
                        attempt.input.toFields() + mapOf(
                            "ownerId" to attempt.ownerId,
                            "status" to ListingStatus.CREATING.name,
                            "imagePaths" to emptyList<String>(),
                            "revision" to 0L,
                            "lastMutationId" to attempt.mutationId,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    Unit
                }.await()
            }

            // Compress sequentially to bound decoded bitmap memory. Only the
            // compressed bytes (at most 500 kB each) are retained for uploads.
            val prepared = attempt.uploads.mapIndexed { index, upload ->
                checkUid(attempt.ownerId)
                report(ListingSavePhase.COMPRESSING)
                val image = prepareImage(index + 1, totalImages, upload)
                preparedImages++
                report(ListingSavePhase.COMPRESSING)
                image
            }

            if (prepared.isNotEmpty()) {
                report(ListingSavePhase.UPLOADING)
                uploadInBatches(
                    items = prepared,
                    maxParallel = MAX_PARALLEL_LISTING_UPLOADS,
                    onCompleted = { count ->
                        completedImages = count
                        report(ListingSavePhase.UPLOADING)
                    },
                    upload = { image -> uploadImage(attempt.ownerId, image) }
                )
            }

            // The original imagePaths list determines display order, not the
            // completion order. Do not commit until every upload has succeeded.
            report(ListingSavePhase.FINALIZING)
            Log.d(
                "ListingRepository",
                "Uploads concluídos. Finalizando anúncio no Firestore."
            )

            val saved = firestore.runTransaction { transaction ->
                checkUid(attempt.ownerId)

                val current = Listing.fromDocument(
                    transaction.get(reference)
                )

                check(current.ownerId == attempt.ownerId)

                if (attempt.original == null) {
                    check(
                        current.status == ListingStatus.CREATING &&
                                current.revision == 0L &&
                                current.lastMutationId == attempt.mutationId
                    )
                } else {
                    check(
                        current.status == ListingStatus.ACTIVE &&
                                current.revision == attempt.original.revision
                    ) {
                        "O anúncio foi alterado em outra edição."
                    }
                }

                val revision = current.revision + 1L

                transaction.update(
                    reference,
                    attempt.input.toFields() + mapOf(
                        "status" to ListingStatus.ACTIVE.name,
                        "imagePaths" to attempt.imagePaths,
                        "revision" to revision,
                        "lastMutationId" to attempt.mutationId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                current.copy(
                    status = ListingStatus.ACTIVE,
                    input = attempt.input,
                    imagePaths = attempt.imagePaths,
                    revision = revision,
                    lastMutationId = attempt.mutationId,
                    updatedAt = null
                )
            }.await()

            finishCommitted(attempt, saved)
        } catch (exception: Exception) {
            Log.e(
                "ListingRepository",
                "Falha ao salvar anúncio",
                exception
            )
            report(ListingSavePhase.RECOVERING)
            val result = reconcile(attempt)
            if (exception is ListingImagePreparationException &&
                result is ListingSaveResult.Failed
            ) {
                result.copy(
                    message = "Não foi possível processar a foto ${exception.imageNumber}. " +
                            "Confira o formato e o limite de 5 MiB do arquivo original. " +
                            "O rascunho foi mantido."
                )
            } else {
                result
            }
        }
    }

    suspend fun reconcile(
        attempt: ListingSaveAttempt
    ): ListingSaveResult = withContext(NonCancellable) {
        val resolution = try {
            requireOwner(attempt.ownerId)

            val reference = listings.document(attempt.listingId)

            firestore.runTransaction { transaction ->
                checkUid(attempt.ownerId)
                val snapshot = transaction.get(reference)

                if (!snapshot.exists()) {
                    Resolution(false, null)
                } else {
                    val current = Listing.fromDocument(snapshot)
                    check(current.ownerId == attempt.ownerId)

                    when {
                        current.status == ListingStatus.ACTIVE &&
                                current.lastMutationId == attempt.mutationId -> {
                            Resolution(true, current)
                        }

                        attempt.original == null &&
                                current.status == ListingStatus.CREATING &&
                                current.lastMutationId == attempt.mutationId -> {
                            transaction.delete(reference)
                            Resolution(false, null)
                        }

                        attempt.original != null &&
                                current.status == ListingStatus.ACTIVE &&
                                current.revision == attempt.original.revision -> {
                            // Invalida uma finalização tardia com a revisão antiga.
                            val revision = current.revision + 1L
                            val abortedId = "aborted:${attempt.mutationId}"

                            transaction.update(
                                reference,
                                mapOf(
                                    "revision" to revision,
                                    "lastMutationId" to abortedId,
                                    "updatedAt" to
                                            FieldValue.serverTimestamp()
                                )
                            )

                            Resolution(
                                false,
                                current.copy(
                                    revision = revision,
                                    lastMutationId = abortedId,
                                    updatedAt = null
                                )
                            )
                        }

                        else -> Resolution(false, current)
                    }
                }
            }.await()
        } catch (_: Exception) {
            return@withContext ListingSaveResult.Unknown(attempt)
        }

        if (resolution.committed) {
            finishCommitted(
                attempt,
                requireNotNull(resolution.current)
            )
        } else {
            val stillReferenced =
                resolution.current?.imagePaths.orEmpty().toSet()

            val pending = cleanup(
                attempt.ownerId,
                attempt.uploads.map { it.storagePath }
                    .filterNot { it in stillReferenced }
            )

            ListingSaveResult.Failed(
                message = "Não foi possível salvar o anúncio. " +
                        "O rascunho foi mantido.",
                current = resolution.current,
                cleanupPending = pending
            )
        }
    }

    private suspend fun finishCommitted(
        attempt: ListingSaveAttempt,
        listing: Listing
    ): ListingSaveResult.Saved {
        val removedPaths = attempt.original?.imagePaths.orEmpty()
            .filterNot { it in listing.imagePaths }

        return ListingSaveResult.Saved(
            listing = listing,
            cleanupPending = cleanup(attempt.ownerId, removedPaths)
        )
    }

    suspend fun cleanup(
        ownerId: String,
        paths: List<String>
    ): List<String> = withContext(NonCancellable) {
        val pending = mutableListOf<String>()

        for (path in paths.distinct()) {
            try {
                checkUid(ownerId)
                require(path.startsWith("listing-images/$ownerId/"))

                // As Storage Rules também impedem apagar um caminho
                // que ainda esteja referenciado pelo documento.
                storage.reference.child(path).delete().await()
            } catch (exception: Exception) {
                val absent = exception is StorageException &&
                        exception.errorCode ==
                        StorageException.ERROR_OBJECT_NOT_FOUND

                if (!absent) pending += path
            }
        }

        pending
    }

    suspend fun loadImage(
        ownerId: String,
        storagePath: String
    ): ByteArray {
        checkUid(ownerId)
        require(storagePath.startsWith("listing-images/$ownerId/"))

        return storage.reference.child(storagePath)
            .getBytes(MAX_LISTING_IMAGE_BYTES.toLong())
            .await()
    }

    private suspend fun prepareImage(
        imageNumber: Int,
        totalImages: Int,
        upload: ListingUpload
    ): PreparedListingUpload {
        Log.d("ListingRepository", "Lendo imagem $imageNumber/$totalImages")
        val bytes = try {
            val source = readLocalImage(upload.image)
            val started = android.os.SystemClock.elapsedRealtime()
            val compressed = withContext(Dispatchers.Default) {
                ImageCompressor.compress(source, upload.image.mimeType)
            }
            Log.d(
                "ListingRepository",
                "Imagem $imageNumber comprimida: ${source.size} -> " +
                        "${compressed.size} bytes em " +
                        "${android.os.SystemClock.elapsedRealtime() - started} ms"
            )
            compressed
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            throw ListingImagePreparationException(imageNumber, exception)
        }

        return PreparedListingUpload(imageNumber, upload.storagePath, bytes)
    }

    private suspend fun uploadImage(
        ownerId: String,
        image: PreparedListingUpload
    ) {
        checkUid(ownerId)
        Log.d(
            "ListingRepository",
            "Enviando imagem ${image.imageNumber}: " +
                    "${image.bytes.size} bytes, ${ImageCompressor.OUTPUT_MIME_TYPE}"
        )
        val metadata = StorageMetadata.Builder()
            .setContentType(ImageCompressor.OUTPUT_MIME_TYPE)
            .build()

        // uploadInBatches shields these waits from parent cancellation and
        // waits for every started task before the caller can reconcile.
        storage.reference.child(image.storagePath)
            .putBytes(image.bytes, metadata)
            .await()

        Log.d(
            "ListingRepository",
            "Imagem ${image.imageNumber} enviada com sucesso"
        )
    }

    private suspend fun readLocalImage(
        image: ListingImageDraft.Local
    ): ByteArray = withContext(Dispatchers.IO) {
        require(resolver.getType(image.uri) == image.mimeType) {
            "O tipo da imagem mudou ou não pôde ser identificado."
        }

        val input = requireNotNull(
            resolver.openInputStream(image.uri)
        ) {
            "Não foi possível abrir a imagem."
        }

        input.use { stream ->
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            var total = 0

            while (true) {
                val read = stream.read(buffer)
                if (read < 0) break

                total += read
                require(total <= MAX_LISTING_IMAGE_BYTES) {
                    "Cada imagem deve ter no máximo 5 MiB."
                }
                output.write(buffer, 0, read)
            }

            require(total > 0) { "A imagem está vazia." }
            output.toByteArray()
        }
    }
}