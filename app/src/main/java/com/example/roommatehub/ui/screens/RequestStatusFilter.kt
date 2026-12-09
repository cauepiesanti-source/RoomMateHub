package com.example.roommatehub.ui.screens

import com.example.roommatehub.ui.components.*

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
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
    Column(Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth()) {
            RoomMateFilterSelector(
                label = "Status da solicitação", value = selected.label,
                onClick = { expanded = true }
            )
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
