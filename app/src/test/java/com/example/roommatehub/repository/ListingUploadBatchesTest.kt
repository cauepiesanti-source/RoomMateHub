package com.example.roommatehub.repository

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.*
import org.junit.Test

class ListingUploadBatchesTest {
    @Test(timeout = 5000)
    fun uploadsAtMostThreeAndReportsEverySuccess() = runBlocking {
        val progress = mutableListOf<Int>()
        val started = mutableListOf<Int>()
        val finished = mutableListOf<Int>()
        var active = 0
        var maxActive = 0
        val firstBatchStarted = CompletableDeferred<Unit>()

        uploadInBatches((1..8).toList(), onCompleted = { progress += it }) { item ->
            started += item
            active++
            maxActive = maxOf(maxActive, active)
            if (item <= 3) {
                if (active == 3) firstBatchStarted.complete(Unit)
                withTimeout(1000) { firstBatchStarted.await() }
            }
            try {
                delay(if (item == 1) 40L else 10L)
                finished += item
            } finally {
                active--
            }
        }

        assertEquals(3, maxActive)
        assertEquals((1..8).toList(), started.sorted())
        assertEquals((1..8).toList(), finished.sorted())
        assertEquals((1..8).toList(), progress)
        assertEquals(0, active)
    }

    @Test(timeout = 5000)
    fun failureWaitsForSiblingsAndPreventsLaterBatches() = runBlocking {
        val started = mutableListOf<Int>()
        val settled = mutableListOf<Int>()
        val progress = mutableListOf<Int>()
        val expected = IllegalStateException("upload failed")

        val result = runCatching {
            uploadInBatches((1..8).toList(), onCompleted = { progress += it }) { item ->
                started += item
                try {
                    if (item == 2) throw expected
                    delay(30)
                } finally {
                    settled += item
                }
            }
        }

        // Coroutine stack-trace recovery can wrap the original failure.
        assertTrue(generateSequence(result.exceptionOrNull()) { it.cause }.any { it === expected })
        assertEquals(listOf(1, 2, 3), started.sorted())
        assertEquals(listOf(1, 2, 3), settled.sorted())
        assertEquals(listOf(1, 2), progress)
    }

    @Test(timeout = 5000)
    fun cancelledTransferIsFailureAndOtherTransfersSettle() = runBlocking {
        val settled = mutableListOf<Int>()
        val result = runCatching {
            uploadInBatches((1..5).toList()) { item ->
                try {
                    if (item == 1) throw CancellationException("SDK task cancelled")
                    delay(20)
                } finally {
                    settled += item
                }
            }
        }

        assertTrue(result.exceptionOrNull() is CancellationException)
        assertEquals(listOf(1, 2, 3), settled.sorted())
    }

    @Test(timeout = 5000)
    fun parentCancellationDoesNotAbandonActiveUploads() = runBlocking {
        val started = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        val settled = mutableListOf<Int>()
        var active = 0
        val job = launch {
            uploadInBatches(listOf(1, 2, 3)) { item ->
                active++
                if (active == 3) started.complete(Unit)
                withTimeout(1000) { release.await() }
                settled += item
            }
        }

        withTimeout(1000) { started.await() }
        job.cancel()
        release.complete(Unit)
        withTimeout(1000) { job.join() }

        assertEquals(listOf(1, 2, 3), settled.sorted())
    }

    @Test(timeout = 5000)
    fun emptyAndSingleImageAreSupported() = runBlocking {
        val progress = mutableListOf<Int>()
        val uploaded = mutableListOf<Int>()
        uploadInBatches(emptyList<Int>(), onCompleted = { progress += it }) {
            uploaded += it
        }
        assertTrue(uploaded.isEmpty())
        assertTrue(progress.isEmpty())

        uploadInBatches(listOf(9), onCompleted = { progress += it }) {
            uploaded += it
        }
        assertEquals(listOf(9), uploaded)
        assertEquals(listOf(1), progress)
    }
}
