package com.example.roommatehub.ui.biometric

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.roommatehub.ui.session.SessionState

@Composable
fun BiometricGate(
    session: SessionState.Authenticated,
    viewModel: BiometricGateViewModel,
    onUsePassword: () -> Unit,
    content: @Composable () -> Unit
) {
    val state = viewModel.state

    val belongsToSession =
        state.sessionKey == session.navigationKey

    if (belongsToSession && state.unlocked) {
        content()
        return
    }

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(
                16.dp,
                Alignment.CenterVertically
            ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val loading = !belongsToSession || state.loading
            val authenticating = viewModel.pendingRequest != null

            Text(
                text = "RoomMateHub",
                style = MaterialTheme.typography.headlineSmall
            )

            if (loading) {
                CircularProgressIndicator()
                Text("Verificando proteção local...")
            } else {
                Text("Aplicativo bloqueado")

                state.message?.let {
                    Text(it)
                }

                if (authenticating) {
                    Text("Conclua a autenticação no Android.")
                }

                Button(
                    enabled = !authenticating,
                    onClick = {
                        if (state.preferenceKnown) {
                            viewModel.requestUnlock()
                        } else {
                            viewModel.readPreference()
                        }
                    }
                ) {
                    Text("Tentar novamente")
                }

                OutlinedButton(onClick = onUsePassword) {
                    Text("Entrar com senha")
                }
            }
        }
    }
}

@Composable
fun BiometricMenuOption(
    viewModel: BiometricGateViewModel
) {
    val state = viewModel.state

    // Somente a visibilidade da confirmação é salva, nunca o desbloqueio.
    var showDisableConfirmation by rememberSaveable {
        mutableStateOf(false)
    }

    val busy =
        state.loading ||
                state.saving ||
                viewModel.pendingRequest != null

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (!state.preferenceKnown) {
            OutlinedButton(
                modifier = Modifier.fillMaxWidth(),
                enabled = !busy,
                onClick = viewModel::readPreference
            ) {
                Text("Verificar preferência biométrica")
            }
        } else {
            Button(
                modifier = Modifier.fillMaxWidth(),
                enabled = !busy,
                onClick = {
                    if (state.enabled) {
                        showDisableConfirmation = true
                    } else {
                        viewModel.requestEnable()
                    }
                }
            ) {
                Text(
                    if (state.enabled) {
                        "Desabilitar biometria"
                    } else {
                        "Usar biometria para entrar"
                    }
                )
            }
        }

        if (state.saving) {
            Text("Salvando preferência...")
        }

        state.message?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }

    if (showDisableConfirmation) {
        AlertDialog(
            onDismissRequest = {
                showDisableConfirmation = false
            },
            title = {
                Text("Desabilitar biometria?")
            },
            text = {
                Text(
                    "O RoomMateHub deixará de exigir biometria " +
                            "para esta conta neste aparelho."
                )
            },
            confirmButton = {
                Button(
                    enabled = !busy,
                    onClick = {
                        showDisableConfirmation = false
                        viewModel.disableConfirmed()
                    }
                ) {
                    Text("Desabilitar")
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        showDisableConfirmation = false
                    }
                ) {
                    Text("Cancelar")
                }
            }
        )
    }
}