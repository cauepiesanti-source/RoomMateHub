package com.example.roommatehub.ui.screens

import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.font.FontWeight

import com.example.roommatehub.ui.theme.RoomMateDimensions as Dim
import com.example.roommatehub.ui.components.*

import android.os.SystemClock
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.roommatehub.repository.InterestRow
import com.example.roommatehub.repository.InterestState
import com.example.roommatehub.repository.OwnerContact
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal fun requestDate(value: Long): String =
    SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("pt", "BR")).format(Date(value))

internal fun requestStatus(status: InterestState): String = when(status) {
    InterestState.PENDING -> "Pendente"
    InterestState.APPROVED -> "Aprovada"
    InterestState.REJECTED -> "Rejeitada"
    else -> status.label
}

@Composable
internal fun requestClock(): Long {
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(Unit) {
        while (true) { now = SystemClock.elapsedRealtime(); delay(1000) }
    }
    return now
}

@Composable
internal fun RequestsRefreshButton(enabled: Boolean, onClick: () -> Unit) {
    TextButton(enabled = enabled, onClick = onClick) {
        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(4.dp))
        Text("Atualizar")
    }
}

/** Refresh on entry/resume and once per minute in the foreground only. */
@Composable
internal fun RequestsAutoRefresh(vm: RequestsViewModel) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(vm, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                vm.refresh()
                delay(60_000)
            }
        }
    }
}

@Composable
fun TenantRequestsScreen(uid: String) {
    val vm: RequestsViewModel = viewModel(key = "tenant-requests-$uid", factory = RequestsViewModel.factory(uid, false))
    val state by vm.state.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    var pending by remember { mutableStateOf(true) }
    var historyFilter by remember { mutableStateOf(RequestStatusFilter.ALL) }
    var confirm by remember { mutableStateOf<InterestRow?>(null) }
    val now = requestClock()
    RequestsAutoRefresh(vm)
    confirm?.let { row ->
        AlertDialog(onDismissRequest = { confirm = null },
            title = { Text("Cancelar solicitação?") },
            text = { Text("Você poderá manifestar interesse novamente se o anúncio estiver ativo.") },
            confirmButton = { TextButton(enabled = !busy, onClick = { confirm = null; vm.act(row) }) { Text("Cancelar solicitação") } },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text("Voltar") } })
    }
    RoomMateOperationalList {
        item {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(Dim.smallSpacing)) {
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
        if (!pending) {
            item {
                RequestStatusDropdown(historyFilter, includeClosed = true,
                    onChange = { historyFilter = it })
            }
        }
        when(val current = state) {
            RequestsState.Loading -> item { RoomMateLoadingState() }
            is RequestsState.Failed -> item { RoomMateEmptyState(current.message, isError = true) }
            is RequestsState.Ready -> {
                val rows = current.rows.filter {
                    it.serverDeadlineElapsed > now && if (pending) {
                        !it.listingDeleted && it.status == InterestState.PENDING
                    } else {
                        it.status in setOf(InterestState.APPROVED, InterestState.REJECTED, InterestState.CLOSED) &&
                            historyFilter.matches(it.status)
                    }
                }.sortedByDescending { it.closedAt ?: it.decidedAt ?: it.createdAt }
                if (rows.isEmpty()) item {
                    RoomMateEmptyState(when {
                        pending -> "Nenhuma solicitação pendente."
                        historyFilter != RequestStatusFilter.ALL -> "Nenhuma solicitação com este status nos últimos 7 dias."
                        else -> "Nenhuma decisão nos últimos 7 dias."
                    })
                }
                items(rows, key = { it.requestId + it.generationId }) { row ->
                    RoomMateOperationalCard {
                        RoomMateCardBody {
                            RoomMateCardTitle(row.title)
                            RoomMateMeta(row.locality, Icons.Filled.LocationOn)
                            if (row.listingDeleted) RoomMateMeta("Este anúncio não está mais disponível.")
                            RoomMateInterestStatus(row.status, requestStatus(row.status))
                            HorizontalDivider()
                            RoomMateMeta("Enviada: ${requestDate(row.createdAt)}")
                            row.closedAt?.let { RoomMateMeta("Encerrada: ${requestDate(it)}") }
                            row.decidedAt?.let { RoomMateMeta("Decisão: ${requestDate(it)}") }
                            RoomMateMeta("Disponível até: ${requestDate(row.expiresAt)}")
                            if (!row.listingDeleted && row.status == InterestState.PENDING) {
                                RoomMateSecondaryButton("Cancelar solicitação", enabled = !busy,
                                    onClick = { confirm = row }, modifier = Modifier.fillMaxWidth(),
                                    minHeight = Dim.compactActionHeight)
                            }
                            if (!row.listingDeleted && row.status == InterestState.APPROVED) ContactPanel(row, now, vm)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ContactPanel(row: InterestRow, now: Long, vm: RequestsViewModel) {
    var contact by remember(row.generationId) { mutableStateOf<OwnerContact?>(null) }
    var loading by remember(row.generationId) { mutableStateOf(false) }
    var requested by remember(row.generationId) { mutableIntStateOf(0) }
    var message by remember(row.generationId) { mutableStateOf<String?>(null) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var started by remember(lifecycle) { mutableStateOf(lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                started = false
                contact = null
                requested = 0
            } else if (event == Lifecycle.Event.ON_START) started = true
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer); contact = null }
    }
    val deadline = minOf(row.contactDeadlineElapsed ?: 0, contact?.deadlineElapsed ?: Long.MAX_VALUE)
    LaunchedEffect(requested, started, row.generationId) {
        if (!started || requested == 0) { loading = false; return@LaunchedEffect }
        contact = null
        message = null
        while (started && SystemClock.elapsedRealtime() < (row.contactDeadlineElapsed ?: 0)) {
            loading = true
            try {
                val result = vm.contact(row)
                if (!started || requested == 0 || result.deadlineElapsed <= SystemClock.elapsedRealtime()) {
                    contact = null
                    break
                }
                contact = result
                message = null
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) {
                contact = null
                message = "Contato indisponível. Atualize a solicitação."
                break
            } finally { loading = false }
            delay(30_000)
        }
    }
    val seconds = ((deadline - now).coerceAtLeast(0) / 1000)
    LaunchedEffect(seconds == 0L) { if (seconds == 0L) { contact = null; requested = 0 } }
    if (seconds == 0L) {
        RoomMateMeta("Prazo de acesso ao contato encerrado.", Icons.Filled.Schedule)
    } else {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(Dim.fieldRadius),
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ) {
            Column(Modifier.padding(Dim.itemSpacing), verticalArrangement = Arrangement.spacedBy(Dim.smallSpacing)) {
                Text("Contato disponível por", style = MaterialTheme.typography.labelLarge)
                Text("%02dh %02dm %02ds".format(Locale("pt", "BR"), seconds/3600, seconds/60%60, seconds%60),
                    style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                if (started) contact?.let { Text("${it.method}: ${it.value}") }
            }
        }
        message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        RoomMateSecondaryButton(
            text = when {
                contact != null -> "Ocultar contato"
                loading -> "Consultando..."
                else -> "Ver contato"
            },
            enabled = started && (contact != null || !loading),
            onClick = {
                if (contact != null) {
                    requested = 0
                    contact = null
                    message = null
                } else {
                    requested++
                }
            },
            modifier = Modifier.fillMaxWidth(), minHeight = Dim.compactActionHeight
        )
    }
}
