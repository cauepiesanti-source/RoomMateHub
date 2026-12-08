package com.example.roommatehub.repository

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal const val MAX_PARALLEL_LISTING_UPLOADS = 3

/**
 * Upload a bounded batch, wait for every started task to settle, then either
 * proceed to the next batch or throw the first failure (in input order).
 *
 * The upload callback must suspend until its underlying transfer reaches a
 * terminal state. In particular, cancellation of an await() alone must not
 * be mistaken for cancellation of a Firebase Storage upload.
 *
 * NonCancellable mirrors the repository's existing save/reconcile contract:
 * a cancelled caller cannot abandon in-flight transfers and race cleanup.
 */
internal suspend fun <T> uploadInBatches(
    items: List<T>,
    maxParallel: Int = MAX_PARALLEL_LISTING_UPLOADS,
    onCompleted: (Int) -> Unit = {},
    upload: suspend (T) -> Unit
) {
    require(maxParallel > 0)
    withContext(NonCancellable) {
        val progressLock = Mutex()
        var completed = 0

        for (batch in items.chunked(maxParallel)) {
            val results = supervisorScope {
                batch.map { item ->
                    async {
                        // Return failures as values so awaitAll does not fail
                        // fast and cancel siblings still awaiting SDK tasks.
                        runCatching {
                            upload(item)
                            progressLock.withLock {
                                completed++
                                onCompleted(completed)
                            }
                        }
                    }
                }.awaitAll()
            }

            // All tasks in this batch have settled; no later batch is
            // launched if any failed. Only now may the caller reconcile.
            results.firstOrNull { it.isFailure }?.getOrThrow()
        }
    }
}
