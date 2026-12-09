package com.example.roommatehub.ui.screens

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.roommatehub.ui.components.RoomMateFieldNote
import com.example.roommatehub.ui.components.RoomMatePrimaryButton
import com.example.roommatehub.ui.components.RoomMatePublicLayout
import com.example.roommatehub.ui.components.RoomMateScreenHeader
import com.example.roommatehub.ui.components.RoomMateTextField
import com.example.roommatehub.ui.theme.RoomMateDimensions as Dim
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
internal fun RecoveryPasswordRequestContent(
    email: String,
    state: PasswordResetState,
    onEmailChange: (String) -> Unit,
    onSend: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sending = state == PasswordResetState.Sending
    val error = state as? PasswordResetState.Error
    val invalidEmail = (email.isNotEmpty() && !validateAccountEmail(email)) ||
        error?.inputError == true
    val counterHighlighted = email.length == MAX_EMAIL_ADD_LENGTH || invalidEmail

    RoomMatePublicLayout(modifier = modifier, onBack = onBack) {
        if (state == PasswordResetState.Success) {
            RoomMateScreenHeader(
                title = "Solicitação enviada",
                description = "Se houver uma conta associada a este endereço, você receberá um email com as instruções para redefinir sua senha.",
                icon = Icons.Filled.CheckCircle,
                centered = true
            )
            RoomMatePrimaryButton(
                text = "Voltar ao login",
                onClick = onBack,
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            RoomMateScreenHeader(
                title = "Recuperar senha",
                description = "Informe o e-mail da sua conta para receber as instruções de recuperação.",
                icon = Icons.Filled.LockReset,
                centered = true
            )
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(Dim.actionSpacing)
            ) {
                Column {
                    RoomMateTextField(
                        value = email,
                        onValueChange = onEmailChange,
                        label = "E-mail",
                        enabled = !sending,
                        isError = invalidEmail,
                        leadingIcon = Icons.Filled.Email,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                    )
                    RoomMateFieldNote(
                        text = if (invalidEmail) "Endereço de email inválido"
                            else "${email.length}/$MAX_EMAIL_ADD_LENGTH",
                        highlighted = counterHighlighted
                    )
                }
                if (error != null && !error.inputError) {
                    Text(
                        text = error.message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                RoomMatePrimaryButton(
                    text = if (sending) "Enviando..." else "Enviar instruções",
                    onClick = onSend,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !sending,
                    loading = sending
                )
            }
        }
    }
}

@Preview(name = "Claro", showBackground = true, widthDp = 393, heightDp = 851)
@Preview(name = "Escuro", showBackground = true, widthDp = 393, heightDp = 851,
    uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun RecoveryPasswordRequestScreenPreview() {
    RoomMateHubTheme(dynamicColor = false) {
        RecoveryPasswordRequestContent(
            email = "", state = PasswordResetState.Idle,
            onEmailChange = {}, onSend = {}, onBack = {}
        )
    }
}

@Preview(name = "Solicitação enviada", showBackground = true, widthDp = 393, heightDp = 851)
@Composable
private fun RecoveryPasswordSuccessPreview() {
    RoomMateHubTheme(dynamicColor = false) {
        RecoveryPasswordRequestContent(
            email = "usuario@example.com", state = PasswordResetState.Success,
            onEmailChange = {}, onSend = {}, onBack = {}
        )
    }
}
