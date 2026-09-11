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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.roommatehub.ui.session.SessionState
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Switch
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
fun BiometricEnableOffer(
    viewModel: BiometricGateViewModel
) {
    if (!viewModel.offerVisible) {
        return
    }

    val state = viewModel.state
    val busy =
        state.loading ||
                state.saving ||
                viewModel.pendingRequest != null ||
                viewModel.editInProgress

    AlertDialog(
        onDismissRequest = viewModel::dismissEnableOffer,
        title = {
            Text("Deseja ativar o login por biometria?")
        },
        text = {
            Text(
                "Use a biometria deste aparelho para acessar sua conta. " +
                        "O Android solicitará uma confirmação para ativar."
            )
        },
        confirmButton = {
            Button(
                enabled = !busy,
                onClick = viewModel::acceptEnableOffer
            ) {
                Text("Sim")
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = viewModel::dismissEnableOffer
            ) {
                Text("Não")
            }
        }
    )
}

@Composable
fun BiometricPreferenceField(
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Usar biometria para entrar",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge
            )

            Switch(
                checked = checked,
                enabled = enabled,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.semantics {
                    contentDescription = "Usar biometria para entrar"
                }
            )
        }

        Text(
            text = "Use a biometria deste aparelho para acessar sua conta.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}