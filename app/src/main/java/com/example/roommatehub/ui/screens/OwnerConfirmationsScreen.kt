package com.example.roommatehub.ui.screens

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Work

import com.example.roommatehub.ui.theme.RoomMateDimensions as Dim
import com.example.roommatehub.ui.components.*

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.roommatehub.repository.InterestRow
import com.example.roommatehub.repository.InterestState

@Composable
fun OwnerConfirmationScreen(vm: RequestsViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val selectedByTab = remember { mutableStateMapOf<OwnerRequestsTab, String>() }
    var menu by remember { mutableStateOf(false) }
    var tab by remember { mutableStateOf(OwnerRequestsTab.PENDING) }
    var historyFilter by remember { mutableStateOf(RequestStatusFilter.ALL) }
    var confirm by remember { mutableStateOf<Pair<InterestRow, Boolean>?>(null) }
    val now = requestClock()
    val groups = ownerRequestGroups((state as? RequestsState.Ready)?.rows.orEmpty(), tab, now)
    val selected = selectedByTab[tab]?.takeIf { groups.containsKey(it) } ?: groups.keys.firstOrNull()
    // Keep independent selections for the tabs; choose the most pending
    // listing initially, and only fall back if the selected listing disappears.
    LaunchedEffect(tab, selected, busy, state) {
        if (!busy && state is RequestsState.Ready) {
            if (selected == null) selectedByTab.remove(tab)
            else if (selectedByTab[tab] != selected) selectedByTab[tab] = selected
        }
    }
    RequestsAutoRefresh(vm)
    confirm?.let { (row, approve) ->
        AlertDialog(onDismissRequest = { confirm = null },
            title = { Text(if (approve) "Aprovar solicitação?" else "Rejeitar solicitação?") },
            text = { Text(if (approve) "O Tenant poderá consultar seu contato atualizado por 24 horas. A decisão é definitiva."
                else "Este Tenant não poderá manifestar interesse neste anúncio novamente. A decisão é definitiva.") },
            confirmButton = { TextButton(enabled = !busy, onClick = { confirm = null; vm.act(row, approve) }) { Text("Confirmar") } },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text("Cancelar") } })
    }
    RoomMateOperationalList {
        item {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OwnerRequestsTab.entries.forEach { option ->
                    FilterChip(selected = tab == option,
                        onClick = {
                            if (tab != option) {
                                menu = false
                                tab = option
                                historyFilter = RequestStatusFilter.ALL
                            }
                        },
                        label = { Text(option.label) })
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text("Últimos 7 dias", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                RequestsRefreshButton(enabled = !busy, onClick = vm::refresh)
            }
            message?.let { Text(it) }
        }
        when(val current = state) {
            RequestsState.Loading -> item { RoomMateLoadingState() }
            is RequestsState.Failed -> item { RoomMateEmptyState(current.message, isError = true) }
            is RequestsState.Ready -> {
                item {
                    Box(Modifier.fillMaxWidth()) {
                        RoomMateFilterSelector(
                            label = "Edifício",
                            value = selected?.let { id ->
                                val rows = groups.getValue(id)
                                ownerListingLabel(rows, tab, includeLocality = false)
                            } ?: tab.emptyMessage,
                            onClick = { menu = true }, enabled = groups.isNotEmpty()
                        )
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            groups.forEach { (id, rows) ->
                                DropdownMenuItem(
                                    text = { Text(ownerListingLabel(rows, tab, includeLocality = true)) },
                                    onClick = { selectedByTab[tab] = id; menu = false }
                                )
                            }
                        }
                    }
                }
                if (tab != OwnerRequestsTab.PENDING && selected != null) {
                    item {
                        RequestStatusDropdown(historyFilter,
                            includeClosed = tab == OwnerRequestsTab.ARCHIVED,
                            onChange = { historyFilter = it })
                    }
                }
                // Filter only the selected listing's rows, not the selector:
                // changing status must never switch the listing unexpectedly.
                val rows = selected?.let { groups[it] }.orEmpty()
                    .let { if (tab == OwnerRequestsTab.PENDING) it.sortedBy { row -> row.createdAt }
                        else it.filter { row -> historyFilter.matches(row.status) }
                            .sortedByDescending { row -> row.closedAt ?: row.decidedAt ?: row.createdAt } }
                if (rows.isEmpty()) item {
                    RoomMateEmptyState(if (selected != null && tab != OwnerRequestsTab.PENDING &&
                        historyFilter != RequestStatusFilter.ALL)
                        "Nenhuma solicitação com este status para este anúncio."
                    else tab.emptyMessage)
                }
                items(rows, key = { it.requestId + it.generationId }) { row ->
                    OwnerInterestCard(row, busy, onDecision = { confirm = row to it })
                }
            }
        }
    }
}

@Composable
private fun OwnerInterestCard(row: InterestRow, busy: Boolean, onDecision: (Boolean) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val p = row.tenant.orEmpty()
    RoomMateOperationalCard {
        RoomMateCardBody {
            RoomMateCardTitle(p["name"]?.toString().orEmpty())
            if (row.listingDeleted) RoomMateMeta("Este anúncio não está mais disponível.")
            RoomMateInterestStatus(row.status, requestStatus(row.status))
            RoomMateMeta(p["profession"]?.toString().orEmpty(), Icons.Filled.Work)
            RoomMateMeta(listOfNotNull(p["city"], p["state"]).joinToString(" · "), Icons.Filled.LocationOn)
            HorizontalDivider()
            RoomMateMeta("Enviada: ${requestDate(row.createdAt)}")
            row.closedAt?.let { RoomMateMeta("Encerrada: ${requestDate(it)}") }
            row.decidedAt?.let { RoomMateMeta("Decisão: ${requestDate(it)}") }
            if (expanded) {
                listOf("age" to "Idade", "education" to "Escolaridade", "nationality" to "Nacionalidade",
                    "sex" to "Sexo", "civilStatus" to "Estado civil", "children" to "Filhos",
                    "pets" to "Animais", "smoker" to "Fumante", "hasVehicle" to "Veículo",
                    "description" to "Descrição").forEach { (key, label) ->
                    p[key]?.toString()?.takeIf { it.isNotBlank() }?.let { Text("$label: $it") }
                }
            }
            RoomMateExpandButton(expanded, onClick = { expanded = !expanded })
            if (!row.listingDeleted && row.status == InterestState.PENDING) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Dim.smallSpacing)) {
                    OutlinedButton(
                        enabled = !busy, onClick = { onDecision(false) },
                        modifier = Modifier.weight(1f).heightIn(min = Dim.compactActionHeight),
                        shape = RoundedCornerShape(Dim.buttonRadius),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) { Text("Rejeitar") }
                    RoomMatePrimaryButton("Aprovar", enabled = !busy, onClick = { onDecision(true) },
                        modifier = Modifier.weight(1f), minHeight = Dim.compactActionHeight)
                }
            }
        }
    }
}
