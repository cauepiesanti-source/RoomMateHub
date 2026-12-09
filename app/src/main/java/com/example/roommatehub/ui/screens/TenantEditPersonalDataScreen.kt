package com.example.roommatehub.ui.screens

import com.example.roommatehub.ui.components.RoomMateFormLayout
import com.example.roommatehub.ui.components.RoomMateFormList
import com.example.roommatehub.ui.components.RoomMateScreenHeader
import com.example.roommatehub.ui.components.RoomMatePrimaryButton
import com.example.roommatehub.ui.components.RoomMateSecondaryButton
import com.example.roommatehub.ui.components.RoomMateFormSection
import androidx.compose.material.icons.filled.Lock

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.roommatehub.ui.forms.tenant.rememberTenantAddressController
import com.example.roommatehub.ui.forms.tenant.tenantEditPersonalDataLabels
import com.example.roommatehub.ui.forms.tenant.tenantPersonalDataForm
import com.example.roommatehub.utils.Screens
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.roommatehub.ui.biometric.BiometricGateViewModel
import com.example.roommatehub.ui.biometric.BiometricPreferenceField
@Composable
fun TenantEditPersonalDataScreen(
    navController: NavController,
    userId: String,
    email: String,
    biometricViewModel: BiometricGateViewModel,
    modifier: Modifier = Modifier
) {
    val editViewModel: TenantEditViewModel = viewModel()

    LaunchedEffect(userId, email, biometricViewModel) {
        editViewModel.initialize(
            uid = userId,
            accountEmail = email,
            biometricViewModel = biometricViewModel
        )
    }

    TenantEditPersonalDataContent(
        navController = navController,
        edit = editViewModel,
        biometrics = biometricViewModel,
        modifier = modifier
    )
}

@Composable
private fun TenantEditPersonalDataContent(
    navController: NavController,
    edit: TenantEditViewModel,
    biometrics: BiometricGateViewModel,
    modifier: Modifier
) {
    val form = edit.form
    val address = rememberTenantAddressController(form)
    val focusManager = LocalFocusManager.current

    var showDiscardDialog by rememberSaveable {
        mutableStateOf(false)
    }

    val leaveScreen: () -> Unit = {
        address.invalidate()
        focusManager.clearFocus(force = true)

        if (!navController.popBackStack()) {
            navController.navigate(Screens.TENANT_MAIN_SCREEN) {
                launchSingleTop = true
            }
        }
    }

    val requestLeaveScreen: () -> Unit = {
        if (!edit.isSaving) {
            if (edit.hasUnsavedChanges) {
                showDiscardDialog = true
            } else {
                leaveScreen()
            }
        }
    }

    LaunchedEffect(edit.saveCompleted) {
        if (edit.saveCompleted) {
            edit.consumeSaveCompleted()
            leaveScreen()
        }
    }

    BackHandler {
        requestLeaveScreen()
    }

    val biometricState = biometrics.state

    val biometricBusy =
        biometricState.loading ||
                biometricState.saving ||
                biometrics.pendingRequest != null ||
                biometrics.editInProgress

    RoomMateFormLayout(modifier = modifier, onBack = requestLeaveScreen, backEnabled = !edit.isSaving) {

        when {
            edit.isLoading -> {
                Text(
                    text = "Carregando dados...",
                    modifier = Modifier.padding(16.dp)
                )
            }

            edit.loadError != null -> {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(edit.loadError.orEmpty())

                    Button(onClick = edit::loadProfile) {
                        Text("Tentar novamente")
                    }
                }
            }

            edit.originalProfile != null -> {
                RoomMateFormList {
                    item(key = "form_header") {
                        RoomMateScreenHeader("Dados pessoais", "Atualize seu perfil de locatário.")
                    }
                    tenantPersonalDataForm(
                        state = form,
                        onCepChanged = address::onCepChanged,
                        onSearchCep = address::searchCep,
                        isSearchingCep = address.isSearchingCep,
                        fieldLabels = tenantEditPersonalDataLabels,
                        readOnlyFields = setOf("Email")
                    )

                    item(key = "security_title") {
                        RoomMateFormSection("Segurança", Icons.Filled.Lock)
                    }

                    item(key = "biometric_preference") {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BiometricPreferenceField(
                                checked = edit.biometricDraft,
                                enabled =
                                    edit.originalBiometric != null &&
                                            !edit.isSaving &&
                                            !biometricBusy,
                                onCheckedChange = edit::updateBiometricDraft
                            )

                            if (edit.originalBiometric == null) {
                                Text(
                                    "A preferência biométrica ainda " +
                                            "não foi carregada."
                                )

                                OutlinedButton(
                                    enabled = !biometricBusy && !edit.isSaving,
                                    onClick = biometrics::readPreference
                                ) {
                                    Text("Verificar preferência biométrica")
                                }
                            }

                            if (edit.hasBiometricChanges) {
                                Text(
                                    "Alteração pendente. Use " +
                                            "“Confirmar alterações” para salvar."
                                )
                            }

                            if (biometricState.loading) {
                                Text("Carregando preferência...")
                            }

                            biometricState.message?.let {
                                Text(it)
                            }
                        }
                    }

                    item {
                        RoomMateSecondaryButton(
                            text = "Desfazer alterações",
                            onClick = {
                                focusManager.clearFocus(force = true)
                                address.invalidate()
                                edit.undoChanges()
                            },
                            enabled = !edit.isSaving,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    item {
                        RoomMatePrimaryButton(
                            text = "Confirmar alterações",
                            onClick = {
                                focusManager.clearFocus(force = true)
                                address.invalidate()
                                edit.requestSave()
                            },
                            enabled =
                                !edit.isSaving &&
                                        !address.isSearchingCep &&
                                        !biometricBusy &&
                                        edit.originalBiometric != null,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }

    if (showDiscardDialog) {
        DiscardTenantChangesDialog(
            onDismiss = {
                showDiscardDialog = false
            },
            onConfirm = {
                showDiscardDialog = false
                leaveScreen()
            }
        )
    }

    if (edit.showDisableConfirmation) {
        AlertDialog(
            onDismissRequest = edit::cancelDisableConfirmation,
            title = {
                Text("Desabilitar biometria?")
            },
            text = {
                Text(
                    "Ao confirmar as alterações, o RoomMateHub deixará " +
                            "de exigir biometria para esta conta neste aparelho."
                )
            },
            confirmButton = {
                Button(
                    onClick = edit::confirmDisableAndSave
                ) {
                    Text("Confirmar alterações")
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = edit::cancelDisableConfirmation
                ) {
                    Text("Cancelar")
                }
            }
        )
    }

    if (edit.isSaving) {
        AlertDialog(
            onDismissRequest = {},
            title = {
                Text("Confirmando alterações")
            },
            text = {
                Text(edit.savingMessage.orEmpty())
            },
            confirmButton = {}
        )
    }

    edit.message?.let { currentMessage ->
        TenantEditMessageDialog(
            title = "Edição do perfil",
            message = currentMessage,
            onDismiss = edit::clearMessage
        )
    }

    address.errorMessage?.let { currentMessage ->
        TenantEditMessageDialog(
            title = "Não foi possível buscar o CEP",
            message = currentMessage,
            onDismiss = { address.errorMessage = null }
        )
    }
}

@Composable
private fun TenantEditMessageDialog(
    title: String,
    message: String,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("Entendi")
            }
        }
    )
}

@Composable
private fun DiscardTenantChangesDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Descartar alterações?")
        },
        text = {
            Text("As alterações não confirmadas serão perdidas.")
        },
        confirmButton = {
            Button(onClick = onConfirm) {
                Text("Descartar")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}