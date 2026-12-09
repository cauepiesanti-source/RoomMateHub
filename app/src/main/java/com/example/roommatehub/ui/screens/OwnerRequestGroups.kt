package com.example.roommatehub.ui.screens

import com.example.roommatehub.repository.InterestRow
import com.example.roommatehub.repository.InterestState
import java.util.Locale

internal enum class OwnerRequestsTab(val label: String, val emptyMessage: String) {
    PENDING("Pendentes", "Nenhuma solicitação pendente."),
    HISTORY("Histórico", "Nenhuma decisão vigente em anúncios ativos."),
    ARCHIVED("Arquivados", "Nenhum anúncio arquivado com histórico vigente.")
}

/** Each selector contains only listings with rows visible in the selected tab. */
internal fun ownerRequestGroups(
    rows: List<InterestRow>, tab: OwnerRequestsTab, now: Long
): Map<String, List<InterestRow>> =
    rows.filter { row ->
        row.serverDeadlineElapsed > now && when (tab) {
            OwnerRequestsTab.PENDING -> !row.listingDeleted && row.status == InterestState.PENDING
            OwnerRequestsTab.HISTORY -> !row.listingDeleted &&
                row.status in setOf(InterestState.APPROVED, InterestState.REJECTED)
            OwnerRequestsTab.ARCHIVED -> row.listingDeleted &&
                row.status in setOf(InterestState.APPROVED, InterestState.REJECTED, InterestState.CLOSED)
        }
    }.groupBy { it.listingId }.entries.sortedWith(
        compareByDescending<Map.Entry<String, List<InterestRow>>> {
            if (tab == OwnerRequestsTab.PENDING) it.value.size else 0
        }.thenBy { it.value.first().title.lowercase(Locale.ROOT) }
            .thenBy { it.key }
    ).associate { it.key to it.value }

internal fun ownerListingLabel(rows: List<InterestRow>, tab: OwnerRequestsTab, includeLocality: Boolean): String {
    val first = rows.first()
    val title = if (includeLocality && first.locality.isNotBlank()) "${first.title} · ${first.locality}" else first.title
    return if (tab == OwnerRequestsTab.PENDING) "$title (${rows.size})" else title
}
