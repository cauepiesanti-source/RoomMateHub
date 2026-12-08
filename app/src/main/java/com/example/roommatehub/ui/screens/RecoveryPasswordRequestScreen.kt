package com.example.roommatehub.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.roommatehub.ui.theme.RoomMateHubTheme
import com.example.roommatehub.utils.MAX_EMAIL_ADD_LENGTH
import com.example.roommatehub.utils.Screens
import com.example.roommatehub.utils.validateAccountEmail

@Composable
fun RecoveryPasswordRequestScreen(
    navController: NavController,
    modifier: Modifier = Modifier
) {
    val recoveryViewModel: RecoveryPasswordViewModel = viewModel()

    val returnToLogin: () -> Unit = {
        val returnedToExistingLogin = navController.popBackStack(
            route = Screens.LOGIN_SCREEN,
            inclusive = false
        )

        if (!returnedToExistingLogin) {
            navController.navigate(Screens.LOGIN_SCREEN) {
                popUpTo(Screens.RECOVERY_PASSWORD_REQUEST_SCREEN) {
                    inclusive = true
                }
                launchSingleTop = true
            }
        }
    }

    BackHandler(onBack = returnToLogin)

    RecoveryPasswordRequestContent(
        email = recoveryViewModel.email,
        state = recoveryViewModel.state,
        onEmailChange = recoveryViewModel::updateEmail,
        onSend = recoveryViewModel::sendResetEmail,
        onBack = returnToLogin,
        modifier = modifier
    )
}

@Composable
private fun RecoveryPasswordRequestContent(
    email: String,
    state: PasswordResetState,
    onEmailChange: (String) -> Unit,
    onSend: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sending = state == PasswordResetState.Sending
    val error = state as? PasswordResetState.Error

    val invalidEmail =
        (email.isNotEmpty() && !validateAccountEmail(email)) ||
                error?.inputError == true

    val counterHighlighted =
        email.length == MAX_EMAIL_ADD_LENGTH || invalidEmail

    Column(
        modifier = modifier.fillMaxSize()
    ) {
        Button(
            modifier = Modifier.padding(
                start = 15.dp,
                top = 50.dp
            ),
            onClick = onBack
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Voltar"
            )
        }

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (state == PasswordResetState.Success) {
                Text(
                    text = "Solicitação enviada",
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center
                )

                Text(
                    text =
                        "Se houver uma conta associada a este " +
                                "endereço, você receberá um email com " +
                                "as instruções para redefinir sua senha.",
                    modifier = Modifier.padding(
                        horizontal = 24.dp,
                        vertical = 16.dp
                    ),
                    textAlign = TextAlign.Center
                )

                Button(
                    onClick = onBack,
                    modifier = Modifier.padding(top = 10.dp)
                ) {
                    Text("Voltar ao login")
                }
            } else {
                TextField(
                    value = email,
                    onValueChange = onEmailChange,
                    placeholder = { Text("email") },
                    enabled = !sending,
                    singleLine = true,
                    isError = invalidEmail,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email
                    )
                )

                Text(
                    text = if (invalidEmail) {
                        "Endereço de email inválido"
                    } else {
                        "${email.length}/$MAX_EMAIL_ADD_LENGTH"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (counterHighlighted) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    fontWeight = if (counterHighlighted) {
                        FontWeight.Bold
                    } else {
                        FontWeight.SemiBold
                    },
                    modifier = Modifier
                        .align(Alignment.End)
                        .padding(end = 70.dp)
                )

                if (error != null && !error.inputError) {
                    Text(
                        text = error.message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(
                            horizontal = 24.dp,
                            vertical = 8.dp
                        )
                    )
                }

                Button(
                    modifier = Modifier.padding(top = 10.dp),
                    enabled = !sending,
                    onClick = onSend
                ) {
                    Text(
                        if (sending) {
                            "Enviando..."
                        } else {
                            "Enviar instruções"
                        }
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun RecoveryPasswordRequestScreenPreview() {
    RoomMateHubTheme {
        Surface {
            RecoveryPasswordRequestContent(
                email = "",
                state = PasswordResetState.Idle,
                onEmailChange = {},
                onSend = {},
                onBack = {}
            )
        }
    }
}