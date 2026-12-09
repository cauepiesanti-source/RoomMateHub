package com.example.roommatehub.ui.screens

import com.example.roommatehub.repository.InterestState
import org.junit.Assert.*
import org.junit.Test

class RequestStatusFilterTest {
    @Test fun allIncludesOnlyHistoricalStates() {
        assertEquals(setOf(InterestState.APPROVED, InterestState.REJECTED, InterestState.CLOSED),
            InterestState.entries.filter { RequestStatusFilter.ALL.matches(it) }.toSet())
    }

    @Test fun individualFiltersMatchOnlyTheirState() {
        for ((filter, status) in listOf(
            RequestStatusFilter.APPROVED to InterestState.APPROVED,
            RequestStatusFilter.REJECTED to InterestState.REJECTED,
            RequestStatusFilter.CLOSED to InterestState.CLOSED
        )) {
            assertEquals(listOf(status), InterestState.entries.filter { filter.matches(it) })
        }
    }

    @Test fun closedOptionIsOnlyOfferedInRelevantTabs() {
        assertEquals(listOf(RequestStatusFilter.ALL, RequestStatusFilter.APPROVED, RequestStatusFilter.REJECTED),
            requestStatusOptions(false))
        assertEquals(RequestStatusFilter.entries.toList(), requestStatusOptions(true))
    }
}
