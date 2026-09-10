package com.example.roommatehub.ui.forms.tenant

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.input.VisualTransformation
import com.example.roommatehub.utils.components.PasswordVisibilityToggle
import com.example.roommatehub.utils.components.rememberPasswordVisibility
@Composable
private fun FormattedOutlinedTextField(
    label: String,
    value: String,
    isError: Boolean,
    errorMessage: String?,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var textFieldValue by remember(label) {
        mutableStateOf(
            TextFieldValue(
                text = value,
                selection = TextRange(value.length)
            )
        )
    }

    LaunchedEffect(value) {
        if (textFieldValue.text != value) {
            textFieldValue = TextFieldValue(
                text = value,
                selection = TextRange(value.length)
            )
        }
    }

    OutlinedTextField(
        value = textFieldValue,
        onValueChange = { receivedValue ->
            val formattedValue = formatFieldValue(label, receivedValue.text)
            val cursorPosition = formattedCursorPosition(
                receivedValue,
                formattedValue
            )

            textFieldValue = TextFieldValue(
                text = formattedValue,
                selection = TextRange(cursorPosition)
            )

            onValueChange(formattedValue)
        },
        label = { Text(label) },
        isError = isError,
        supportingText = {
            errorMessage?.let {
                Text(it, color = MaterialTheme.colorScheme.error)
            }
        },
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            errorContainerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Number
        ),
        modifier = modifier
    )
}

@Composable
fun CepInputField(
    label: String,
    value: String,
    isError: Boolean,
    errorMessage: String?,
    onValueChange: (String) -> Unit,
    onSearchClick: () -> Unit,
    isSearchingCep: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FormattedOutlinedTextField(
            label = label,
            value = value,
            isError = isError,
            errorMessage = errorMessage,
            onValueChange = onValueChange,
            modifier = Modifier.weight(1f)
        )

        Button(
            onClick = onSearchClick,
            enabled = !isSearchingCep,
            modifier = Modifier
                .alignByBaseline()
                .padding(top = 8.dp)
        ) {
            Text(
                if (isSearchingCep) {
                    "Buscando..."
                } else {
                    "Usar GPS"
                }
            )
        }
    }
}

internal fun LazyListScope.tenantPersonalDataForm(
    state: TenantFormState,
    onCepChanged: (String) -> Unit,
    onSearchCep: () -> Unit,
    isSearchingCep: Boolean,
    fieldLabels: List<String> = tenantPersonalDataLabels,
    readOnlyFields: Set<String> = emptySet()
) {
    item {
        Text(text = "Informações Pessoais")
    }

    items(fieldLabels.size) { position ->
        val label = fieldLabels[position]
        val value = state[label]

        val errorMessage = validateTenantField(
            label = label,
            value = value,
            password = state["Senha"]
        )

        if (label == "CEP") {
            CepInputField(
                label = label,
                value = value,
                isError = errorMessage != null,
                errorMessage = errorMessage,
                onValueChange = onCepChanged,
                onSearchClick = onSearchCep,
                isSearchingCep = isSearchingCep,
                modifier = Modifier.padding(vertical = 4.dp)
            )
        } else if (label in formattedFields) {
            FormattedOutlinedTextField(
                label = label,
                value = value,
                isError = errorMessage != null,
                errorMessage = errorMessage,
                onValueChange = { newValue ->
                    state[label] = newValue
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            )
        } else if (label in cepDependentFields) {
            OutlinedTextField(
                value = value,
                onValueChange = {},
                readOnly = true,
                label = { Text("$label (preenchido pelo CEP)") },
                isError = errorMessage != null,
                supportingText = {
                    errorMessage?.let {
                        Text(it, color = MaterialTheme.colorScheme.error)
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    errorContainerColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            )
        } else {
            val isPasswordField =
                label == "Senha" || label == "Confirmar senha"

            val passwordVisibility = if (isPasswordField) {
                rememberPasswordVisibility()
            } else {
                null
            }

            OutlinedTextField(
                value = value,
                onValueChange = { newValue ->
                    state[label] = newValue
                },
                readOnly = label in readOnlyFields,
                label = { Text(label) },
                isError = errorMessage != null,
                supportingText = {
                    errorMessage?.let {
                        Text(it, color = MaterialTheme.colorScheme.error)
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    errorContainerColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                visualTransformation =
                    passwordVisibility?.visualTransformation
                        ?: VisualTransformation.None,
                keyboardOptions = if (isPasswordField) {
                    KeyboardOptions(keyboardType = KeyboardType.Password)
                } else {
                    KeyboardOptions.Default
                },
                singleLine = isPasswordField,
                trailingIcon = if (passwordVisibility != null) {
                    {
                        PasswordVisibilityToggle(
                            state = passwordVisibility,
                            fieldLabel = label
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

    item {
        Text(text = "Preferências")
    }

    itemsIndexed(state.preferences) { index, preference ->
        val isSelectionInvalid =
            preference.selected.value !in preference.options

        Column(modifier = Modifier.fillMaxWidth()) {
            Box(modifier = Modifier.fillMaxWidth()) {
                TextButton(
                    onClick = {
                        preference.expanded.value = true
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = 1.dp,
                            color = if (isSelectionInvalid) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurface.copy(
                                    alpha = 0.5f
                                )
                            },
                            shape = MaterialTheme.shapes.small
                        )
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = preference.selected.value.ifEmpty {
                                preferenceLabels[index]
                            },
                            color = if (isSelectionInvalid) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )

                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription =
                                "Abrir opções de ${preferenceLabels[index]}"
                        )
                    }
                }

                DropdownMenu(
                    expanded = preference.expanded.value,
                    onDismissRequest = {
                        preference.expanded.value = false
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    preference.options.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option) },
                            onClick = {
                                preference.selected.value = option
                                preference.expanded.value = false
                            }
                        )
                    }
                }
            }

            if (isSelectionInvalid) {
                Text(
                    text = "Pelo menos uma opção deve ser selecionada",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(
                        start = 16.dp,
                        top = 4.dp
                    )
                )
            }
        }
    }

    item {
        Text(text = "Descrição Pessoal")
    }

    item {
        val descriptionError =
            validateDescription(state.description.value.trim())

        OutlinedTextField(
            value = state.description.value,
            onValueChange = { newDescription ->
                state.description.value = newDescription
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                errorContainerColor = MaterialTheme.colorScheme.surfaceVariant
            ),
            label = { Text("Descrição") },
            isError = descriptionError != null,
            supportingText = {
                descriptionError?.let {
                    Text(it, color = MaterialTheme.colorScheme.error)
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
        )
    }
}