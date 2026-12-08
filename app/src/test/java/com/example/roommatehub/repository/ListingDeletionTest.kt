package com.example.roommatehub.repository

import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class ListingDeletionTest {
    @Test
    fun removesPhotosBeforeDocument() = runBlocking {
        val paths = listOf("one.webp", "two.webp")
        val calls = mutableListOf<String>()
        val result = finishListingDeletion(
            paths,
            removeImages = {
                assertEquals(paths, it)
                calls += "photos"
                emptyList()
            },
            removeDocument = { calls += "document" }
        )
        assertSame(ListingDeletionResult.Deleted, result)
        assertEquals(listOf("photos", "document"), calls)
    }

    @Test
    fun failureRetainsDocumentAndRetryCanFinish() = runBlocking {
        val paths = listOf("one.webp", "two.webp")
        var documentRemoved = false
        val remaining = paths.toMutableSet()
        val first = finishListingDeletion(
            paths,
            removeImages = {
                remaining.remove(it.first())
                remaining.toList()
            },
            removeDocument = { documentRemoved = true }
        )
        assertSame(ListingDeletionResult.Pending, first)
        assertFalse(documentRemoved)
        assertEquals(setOf("two.webp"), remaining)

        val retry = finishListingDeletion(
            paths,
            removeImages = {
                assertEquals(paths, it)
                it.forEach { path -> remaining.remove(path) }
                remaining.toList()
            },
            removeDocument = { documentRemoved = true }
        )
        assertSame(ListingDeletionResult.Deleted, retry)
        assertTrue(documentRemoved)
        assertTrue(remaining.isEmpty())
    }

    @Test
    fun photoFreeListingCanBeDeleted() = runBlocking {
        var deleted = false
        val result = finishListingDeletion(
            emptyList(),
            removeImages = { assertTrue(it.isEmpty()); emptyList() },
            removeDocument = { deleted = true }
        )
        assertTrue(deleted)
        assertSame(ListingDeletionResult.Deleted, result)
    }

    @Test
    fun finalDocumentFailureIsNotReportedAsSuccess() = runBlocking {
        val expected = IllegalStateException("connection lost")
        val result = runCatching {
            finishListingDeletion(
                listOf("one.webp"),
                removeImages = { emptyList() },
                removeDocument = { throw expected }
            )
        }
        assertSame(expected, result.exceptionOrNull())
    }
}
