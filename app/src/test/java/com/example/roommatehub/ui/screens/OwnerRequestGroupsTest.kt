package com.example.roommatehub.ui.screens

import com.example.roommatehub.repository.InterestRow
import com.example.roommatehub.repository.InterestState
import org.junit.Assert.*
import org.junit.Test

class OwnerRequestGroupsTest {
    private fun row(id: String, listing: String, status: InterestState, deleted: Boolean = false,
                    deadline: Long = 200L, title: String = listing) = InterestRow(
        requestId = id, generationId = id, listingId = listing, title = title,
        locality = "Curitiba", status = status, createdAt = 1L, decidedAt = null,
        expiresAt = 999L, contactExpiresAt = null, tenant = null,
        serverDeadlineElapsed = deadline, contactDeadlineElapsed = null,
        listingDeleted = deleted, closedAt = if (status == InterestState.CLOSED) 2L else null
    )

    @Test fun separatesTabsAndExcludesExpiredRows() {
        val rows = listOf(
            row("1", "active", InterestState.PENDING),
            row("2", "active", InterestState.APPROVED),
            row("3", "historyOnly", InterestState.REJECTED),
            row("4", "archived", InterestState.CLOSED, true),
            row("5", "archived", InterestState.APPROVED, true),
            row("6", "archived", InterestState.REJECTED, true),
            row("7", "expired", InterestState.PENDING, deadline = 100L)
        )
        val pending = ownerRequestGroups(rows, OwnerRequestsTab.PENDING, 100L)
        assertEquals(listOf("active"), pending.keys.toList())
        assertEquals(listOf("1"), pending.getValue("active").map { it.requestId })
        val history = ownerRequestGroups(rows, OwnerRequestsTab.HISTORY, 100L)
        assertEquals(setOf("active", "historyOnly"), history.keys)
        assertEquals(listOf("2"), history.getValue("active").map { it.requestId })
        val archived = ownerRequestGroups(rows, OwnerRequestsTab.ARCHIVED, 100L)
        assertEquals(listOf("archived"), archived.keys.toList())
        assertEquals(listOf("4", "5", "6"), archived.getValue("archived").map { it.requestId })
    }

    @Test fun sortsPendingByCountThenTitleAndHidesUnnecessaryCounters() {
        val rows = listOf(
            row("1", "z", InterestState.PENDING, title = "Zulu"),
            row("2", "b", InterestState.PENDING, title = "Beta"),
            row("3", "z", InterestState.PENDING, title = "Zulu"),
            row("4", "a", InterestState.PENDING, title = "Alfa"),
            row("5", "a", InterestState.APPROVED, title = "Alfa")
        )
        val pending = ownerRequestGroups(rows, OwnerRequestsTab.PENDING, 100L)
        assertEquals(listOf("z", "a", "b"), pending.keys.toList())
        assertEquals("Zulu (2)", ownerListingLabel(pending.getValue("z"), OwnerRequestsTab.PENDING, false))
        val history = ownerRequestGroups(rows, OwnerRequestsTab.HISTORY, 100L)
        assertEquals("Alfa · Curitiba", ownerListingLabel(history.getValue("a"), OwnerRequestsTab.HISTORY, true))
    }
}
