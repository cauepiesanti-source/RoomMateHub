package com.example.roommatehub.ui.forms.owner

import com.example.roommatehub.ui.theme.RoomMateDimensions as Dim
import com.example.roommatehub.ui.components.RoomMateFormSection
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.ContactPhone

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.roommatehub.utils.opcoes_contato
import com.example.roommatehub.utils.components.PasswordVisibilityToggle
import com.example.roommatehub.utils.components.rememberPasswordVisibility

internal fun LazyListScope.ownerPersonalDataForm(
    state: OwnerFormState,
    enabled: Boolean = true,
    fieldLabels: List<String> = ownerPersonalDataLabels,
    readOnlyFields: Set<String> = emptySet()
) {
    item(key = "personal_title") {
        RoomMateFormSection("Informações pessoais", Icons.Filled.Person)
    }

    fieldLabels.forEach { label ->
        if (label == "Email") {
            item(key = "owner_access_title") {
                RoomMateFormSection("Dados de acesso", Icons.Filled.Lock)
            }
        }
        item(key = label) {
            val error = state.fieldError(label)
            val isPassword = label in ownerPasswordFields

            val visibility = if (isPassword) {
                rememberPasswordVisibility()
            } else {
                null
            }

            OutlinedTextField(
                value = state.fieldValue(label),
                onValueChange = {
                    if (enabled && label !in readOnlyFields) {
                        state.update(label, it)
                    }
                },
                enabled = enabled,
                readOnly = label in readOnlyFields,
                label = { Text(label) },
                isError = error != null,
                supportingText = {
                    when {
                        error != null -> Text(
                            error,
                            color = MaterialTheme.colorScheme.error
                        )

                        label == "Email" && label in readOnlyFields ->
                            Text("Email da conta autenticada.")
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    errorContainerColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                shape = RoundedCornerShape(Dim.fieldRadius),
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = when {
                        isPassword -> KeyboardType.Password
                        label == "Email" -> KeyboardType.Email
                        label == "Telefone" -> KeyboardType.Phone
                        label in ownerFormattedFields -> KeyboardType.Number
                        else -> KeyboardType.Text
                    }
                ),
                visualTransformation =
                    visibility?.visualTransformation ?: VisualTransformation.None,
                trailingIcon = if (visibility != null) {
                    {
                        PasswordVisibilityToggle(
                            state = visibility,
                            fieldLabel = label,
                            enabled = enabled
                        )
                    }
                } else {
                    null
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            )
        }
    }

    item(key = "contact_title") {
        RoomMateFormSection("Contato", Icons.Filled.ContactPhone)
    }

    item(key = "contact_method") {
        val error = validateOwnerContact(state.contactMethod)

        Column(Modifier.fillMaxWidth()) {
            Box(Modifier.fillMaxWidth()) {
                TextButton(
                    enabled = enabled,
                    shape = RoundedCornerShape(Dim.fieldRadius),
                    onClick = { state.contactExpanded = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = 1.dp,
                            color = if (error != null) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurface.copy(
                                    alpha = 0.5f
                                )
                            },
                            shape = RoundedCornerShape(Dim.fieldRadius)
                        )
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            state.contactMethod.ifEmpty {
                                "Como quer ser contatado?"
                            }
                        )
                        Icon(
                            Icons.Default.ArrowDropDown,
                            contentDescription = "Abrir opções de contato"
                        )
                    }
                }

                DropdownMenu(
                    expanded = state.contactExpanded && enabled,
                    onDismissRequest = { state.contactExpanded = false }
                ) {
                    opcoes_contato.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option) },
                            onClick = {
                                state.contactMethod = option
                                state.contactExpanded = false
                            }
                        )
                    }
                }
            }

            error?.let {
                Text(
                    text = it,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(start = 16.dp, top = 4.dp)
                )
            }
        }
    }
}