package com.example.roommatehub.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.roommatehub.ui.forms.owner.ownerPersonalDataForm
import com.example.roommatehub.utils.Screens
import com.example.roommatehub.utils.components.AccountCreationConfirmationDialog

@Composable
fun OwnerFillPersonalDataScreen(
    navController: NavController,
    modifier: Modifier = Modifier
) {
    val creation: OwnerCreateViewModel = viewModel()
    val focus = LocalFocusManager.current
    var showLeaveWarning by remember { mutableStateOf(false) }

    val leave: () -> Unit = {
        creation.leave()
        focus.clearFocus(force = true)

        if (!navController.popBackStack()) {
            navController.navigate(Screens.CHOOSE_ACCOUNT_TYPE_SCREEN) {
                popUpTo(Screens.OWNER_FILL_PERSONAL_DATA_SCREEN) {
                    inclusive = true
                }
                launchSingleTop = true
            }
        }
    }

    val requestLeave: () -> Unit = {
        if (!creation.busy) {
            if (creation.hasCreatedAccount && !creation.completed) {
                showLeaveWarning = true
            } else {
                leave()
            }
        }
    }

    BackHandler(onBack = requestLeave)

    LaunchedEffect(creation.completed) {
        if (creation.completed) {
            navController.navigate(Screens.LOGIN_SCREEN) {
                popUpTo(Screens.CHOOSE_ACCOUNT_TYPE_SCREEN) {
                    inclusive = true
                }
                launchSingleTop = true
            }
        }
    }

    Column(modifier.fillMaxSize()) {
        Button(
            onClick = requestLeave,
            enabled = !creation.busy,
            modifier = Modifier.padding(start = 15.dp, top = 30.dp)
        ) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Voltar"
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ownerPersonalDataForm(
                state = creation.form,
                enabled = !creation.busy && !creation.hasCreatedAccount
            )

            item {
                Button(
                    onClick = {
                        focus.clearFocus(force = true)
                        creation.clearForm()
                    },
                    enabled = !creation.busy && !creation.hasCreatedAccount,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Red
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Limpar")
                }
            }

            item {
                Button(
                    onClick = {
                        focus.clearFocus(force = true)
                        creation.requestCreation()
                    },
                    enabled = !creation.busy && !creation.completed,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        when {
                            creation.busy -> "Criando conta..."
                            creation.hasCreatedAccount -> "Tentar salvar perfil"
                            else -> "Criar Conta"
                        }
                    )
                }
            }
        }
    }

    if (creation.showConfirmation) {
        AccountCreationConfirmationDialog(
            email = creation.form["Email"],
            password = creation.form["Senha"],
            onDismiss = creation::dismissConfirmation,
            onConfirm = creation::createOrRetryProfile
        )
    }

    creation.message?.let { text ->
        AlertDialog(
            onDismissRequest = creation::clearMessage,
            title = { Text("Cadastro do proprietário") },
            text = { Text(text) },
            confirmButton = {
                Button(onClick = creation::clearMessage) {
                    Text("Entendi")
                }
            }
        )
    }

    if (showLeaveWarning) {
        AlertDialog(
            onDismissRequest = { showLeaveWarning = false },
            title = { Text("Sair com cadastro incompleto?") },
            text = {
                Text(
                    "A conta já existe no Authentication, mas o perfil " +
                            "não foi concluído. Prefira tentar salvar novamente. " +
                            "Sair encerra a sessão e perde esta tentativa local."
                )
            },
            confirmButton = {
                Button(onClick = {
                    showLeaveWarning = false
                    leave()
                }) {
                    Text("Sair")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showLeaveWarning = false }) {
                    Text("Continuar cadastro")
                }
            }
        )
    }
}