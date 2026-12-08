package com.example.roommatehub.repository

internal sealed interface ListingDeletionStart {
    object Absent : ListingDeletionStart
    object Changed : ListingDeletionStart
    data class Marked(val paths: List<String>) : ListingDeletionStart
}

sealed interface ListingDeletionResult {
    object Deleted : ListingDeletionResult
    object Changed : ListingDeletionResult
    object Pending : ListingDeletionResult
    object Unconfirmed : ListingDeletionResult
}

/**
 * Called only after the server confirms DELETING. Keep the document (and all
 * photo references) until every removal succeeds or the object is absent.
 * A retry can safely attempt already removed objects again.
 */
internal suspend fun finishListingDeletion(
    paths: List<String>,
    removeImages: suspend (List<String>) -> List<String>,
    removeDocument: suspend () -> Unit
): ListingDeletionResult {
    if (removeImages(paths).isNotEmpty()) return ListingDeletionResult.Pending
    removeDocument()
    return ListingDeletionResult.Deleted
}
