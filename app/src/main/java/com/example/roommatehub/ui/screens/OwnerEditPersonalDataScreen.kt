package com.example.roommatehub.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.roommatehub.ui.biometric.BiometricGateViewModel
import com.example.roommatehub.ui.biometric.BiometricPreferenceField
import com.example.roommatehub.ui.forms.owner.ownerPersonalDataForm
import com.example.roommatehub.utils.Screens
import com.example.roommatehub.ui.forms.owner.ownerEditPersonalDataLabels
@Composable
fun OwnerEditPersonalDataScreen(
    navController: NavController,
    userId: String,
    email: String,
    biometricViewModel: BiometricGateViewModel,
    modifier: Modifier = Modifier
) {
    val edit: OwnerEditViewModel = viewModel(key = "owner-edit:$userId")
    val focus = LocalFocusManager.current
    val biometricState = biometricViewModel.state

    var showDiscard by rememberSaveable {
        mutableStateOf(false)
    }

    LaunchedEffect(
        userId,
        email,
        biometricState.sessionKey
    ) {
        edit.initialize(userId, email, biometricViewModel)
    }

    val leave: () -> Unit = {
        focus.clearFocus(force = true)
        if (!navController.popBackStack()) {
            navController.navigate(Screens.OWNER_MAIN_SCREEN) {
                popUpTo(Screens.OWNER_EDIT_PERSONAL_DATA_SCREEN) {
                    inclusive = true
                }
                launchSingleTop = true
            }
        }
    }

    val requestLeave: () -> Unit = {
        if (!edit.isSaving) {
            if (edit.hasUnsavedChanges) {
                showDiscard = true
            } else {
                leave()
            }
        }
    }

    BackHandler(onBack = requestLeave)

    LaunchedEffect(edit.saveCompleted) {
        if (edit.saveCompleted) {
            edit.consumeSaveCompleted()
            leave()
        }
    }

    val biometricBusy =
        biometricState.loading ||
                biometricState.saving ||
                biometricViewModel.pendingRequest != null ||
                biometricViewModel.editInProgress ||
                biometricViewModel.offerVisible

    Column(modifier.fillMaxSize()) {
        Button(
            onClick = requestLeave,
            enabled = !edit.isSaving,
            modifier = Modifier.padding(start = 15.dp, top = 30.dp)
        ) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Voltar"
            )
        }

        when {
            edit.isLoading -> {
                Text(
                    "Carregando dados...",
                    modifier = Modifier.padding(16.dp)
                )
            }

            edit.loadError != null -> {
                Column(Modifier.padding(16.dp)) {
                    Text(edit.loadError.orEmpty())
                    Button(onClick = edit::loadProfile) {
                        Text("Tentar novamente")
                    }
                }
            }

            edit.originalProfile != null -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    ownerPersonalDataForm(
                        state = edit.form,
                        enabled = !edit.isSaving,
                        fieldLabels = ownerEditPersonalDataLabels,
                        readOnlyFields = setOf("Email")
                    )
                    item(key = "security_title") {
                        Text("Segurança")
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
                                    onClick = biometricViewModel::readPreference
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

                            biometricState.message?.let { Text(it) }
                        }
                    }

                    item {
                        Button(
                            onClick = {
                                focus.clearFocus(force = true)
                                edit.undoChanges()
                            },
                            enabled = !edit.isSaving,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.Red
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Desfazer alterações")
                        }
                    }

                    item {
                        Button(
                            onClick = {
                                focus.clearFocus(force = true)
                                edit.requestSave()
                            },
                            enabled =
                                !edit.isSaving &&
                                        !biometricBusy &&
                                        edit.originalBiometric != null,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Confirmar alterações")
                        }
                    }
                }
            }
        }
    }

    if (showDiscard) {
        AlertDialog(
            onDismissRequest = { showDiscard = false },
            title = { Text("Descartar alterações?") },
            text = {
                Text("As alterações não confirmadas serão perdidas.")
            },
            confirmButton = {
                Button(onClick = {
                    showDiscard = false
                    leave()
                }) {
                    Text("Descartar")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showDiscard = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    if (edit.showDisableConfirmation) {
        AlertDialog(
            onDismissRequest = edit::cancelDisableConfirmation,
            title = { Text("Desabilitar biometria?") },
            text = {
                Text(
                    "Ao confirmar as alterações, o RoomMateHub deixará " +
                            "de exigir biometria para esta conta neste aparelho."
                )
            },
            confirmButton = {
                Button(onClick = edit::confirmDisableAndSave) {
                    Text("Confirmar alterações")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = edit::cancelDisableConfirmation) {
                    Text("Cancelar")
                }
            }
        )
    }

    if (edit.isSaving) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Confirmando alterações") },
            text = { Text(edit.savingMessage.orEmpty()) },
            confirmButton = {}
        )
    }

    edit.message?.let { message ->
        AlertDialog(
            onDismissRequest = edit::clearMessage,
            title = { Text("Edição do perfil") },
            text = { Text(message) },
            confirmButton = {
                Button(onClick = edit::clearMessage) {
                    Text("Entendi")
                }
            }
        )
    }
}