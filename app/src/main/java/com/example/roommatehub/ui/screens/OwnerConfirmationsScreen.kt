package com.example.roommatehub.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
    var listingId by remember { mutableStateOf<String?>(null) }
    var menu by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf(true) }
    var confirm by remember { mutableStateOf<Pair<InterestRow, Boolean>?>(null) }
    val now = requestClock()
    val groups = (state as? RequestsState.Ready)?.rows.orEmpty()
        .filter { it.serverDeadlineElapsed > now }
        .groupBy { it.listingId }
        .entries.sortedWith(
            compareByDescending<Map.Entry<String, List<InterestRow>>> { entry ->
                entry.value.count { it.status == InterestState.PENDING }
            }.thenBy { it.value.first().title.lowercase(java.util.Locale.ROOT) }
                .thenBy { it.key }
        ).associate { it.key to it.value }
    val selected = listingId?.takeIf { groups.containsKey(it) } ?: groups.keys.firstOrNull()
    // Set the initial/default selection after loading, but preserve the user's
    // choice on subsequent refreshes while that listing remains available.
    LaunchedEffect(selected, busy, state) {
        if (!busy && state is RequestsState.Ready && listingId != selected) {
            listingId = selected
        }
    }
    val lifecycle = androidx.compose.ui.platform.LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(vm, lifecycle) {
        while (true) {
            kotlinx.coroutines.delay(60_000)
            if (lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED)) vm.refresh()
        }
    }
    confirm?.let { (row, approve) ->
        AlertDialog(onDismissRequest = { confirm = null },
            title = { Text(if (approve) "Aprovar solicitação?" else "Rejeitar solicitação?") },
            text = { Text(if (approve) "O Tenant poderá consultar seu contato atualizado por 24 horas. A decisão é definitiva."
                else "Este Tenant não poderá manifestar interesse neste anúncio novamente. A decisão é definitiva.") },
            confirmButton = { TextButton(enabled = !busy, onClick = { confirm = null; vm.act(row, approve) }) { Text("Confirmar") } },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text("Cancelar") } })
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = pending, onClick = { pending = true }, label = { Text("Pendentes") })
                FilterChip(selected = !pending, onClick = { pending = false }, label = { Text("Histórico") })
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
            RequestsState.Loading -> item { CircularProgressIndicator() }
            is RequestsState.Failed -> item { Text(current.message, color = MaterialTheme.colorScheme.error) }
            is RequestsState.Ready -> {
                item {
                    Box {
                        OutlinedButton(onClick = { menu = true }, enabled = groups.isNotEmpty()) {
                            Text(selected?.let { id ->
                                val rows = groups.getValue(id)
                                "${rows.first().title} (${rows.count { it.status == InterestState.PENDING }})"
                            } ?: "Nenhum anúncio com solicitações")
                        }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            groups.forEach { (id, rows) ->
                                DropdownMenuItem(
                                    text = { Text("${rows.first().title} · ${rows.first().locality} (${rows.count { it.status == InterestState.PENDING }})") },
                                    onClick = { listingId = id; menu = false }
                                )
                            }
                        }
                    }
                }
                val rows = selected?.let { groups[it] }.orEmpty().filter { (it.status == InterestState.PENDING) == pending }
                    .let { if (pending) it.sortedBy { row -> row.createdAt } else it.sortedByDescending { row -> row.closedAt ?: row.decidedAt } }
                if (rows.isEmpty()) item { Text(if (pending) "Nenhuma pendência para este anúncio." else "Nenhuma decisão no histórico.") }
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
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(p["name"]?.toString().orEmpty(), style = MaterialTheme.typography.titleLarge)
            if (row.listingDeleted) Text("Este anúncio não está mais disponível.")
            Text(requestStatus(row.status), style = MaterialTheme.typography.titleMedium)
            Text("Enviada: ${requestDate(row.createdAt)}")
            row.closedAt?.let { Text("Encerrada: ${requestDate(it)}") }
            row.decidedAt?.let { Text("Decisão: ${requestDate(it)}") }
            Text(p["profession"]?.toString().orEmpty())
            Text(listOfNotNull(p["city"], p["state"]).joinToString(" · "))
            if (expanded) {
                listOf("age" to "Idade", "education" to "Escolaridade", "nationality" to "Nacionalidade",
                    "sex" to "Sexo", "civilStatus" to "Estado civil", "children" to "Filhos",
                    "pets" to "Animais", "smoker" to "Fumante", "hasVehicle" to "Veículo",
                    "description" to "Descrição").forEach { (key, label) ->
                    p[key]?.toString()?.takeIf { it.isNotBlank() }?.let { Text("$label: $it") }
                }
            }
            TextButton(onClick = { expanded = !expanded }) { Text(if (expanded) "Mostrar menos" else "Mostrar mais") }
            if (!row.listingDeleted && row.status == InterestState.PENDING) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(enabled = !busy, onClick = { onDecision(false) },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)) { Text("Rejeitar") }
                    Button(enabled = !busy, onClick = { onDecision(true) }) { Text("Aprovar") }
                }
            }
        }
    }
}
