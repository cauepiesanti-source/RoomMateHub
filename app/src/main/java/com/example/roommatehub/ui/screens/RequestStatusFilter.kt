package com.example.roommatehub.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.roommatehub.repository.InterestState

internal enum class RequestStatusFilter(val label: String, private val status: InterestState?) {
    ALL("Todos os estados", null),
    APPROVED("Aprovadas", InterestState.APPROVED),
    REJECTED("Rejeitadas", InterestState.REJECTED),
    CLOSED("Encerradas", InterestState.CLOSED);

    fun matches(value: InterestState): Boolean =
        value in setOf(InterestState.APPROVED, InterestState.REJECTED, InterestState.CLOSED) &&
            (status == null || status == value)
}

internal fun requestStatusOptions(includeClosed: Boolean): List<RequestStatusFilter> =
    RequestStatusFilter.entries.filter { includeClosed || it != RequestStatusFilter.CLOSED }

@Composable
internal fun RequestStatusDropdown(
    selected: RequestStatusFilter,
    includeClosed: Boolean,
    onChange: (RequestStatusFilter) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Status da solicitação", style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Box {
            OutlinedButton(onClick = { expanded = true }) {
                Text(selected.label)
                Spacer(Modifier.width(4.dp))
                Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                requestStatusOptions(includeClosed).forEach { option ->
                    DropdownMenuItem(text = { Text(option.label) }, onClick = {
                        expanded = false
                        onChange(option)
                    })
                }
            }
        }
    }
}
