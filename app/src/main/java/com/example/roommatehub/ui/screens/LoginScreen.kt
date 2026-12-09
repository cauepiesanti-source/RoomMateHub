package com.example.roommatehub.ui.screens

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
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
import com.example.roommatehub.utils.acceptsAuthInput
import com.example.roommatehub.utils.components.PasswordVisibilityState
import com.example.roommatehub.utils.components.PasswordVisibilityToggle
import com.example.roommatehub.utils.components.rememberPasswordVisibility
import com.example.roommatehub.utils.validateAccountEmail
import com.google.firebase.auth.FirebaseAuth

private const val LOGIN_EMAIL_MAX_LENGTH = 100
private const val LOGIN_PASSWORD_MAX_LENGTH = 20

@Composable
fun LoginScreen(
    navController: NavController,
    onAuthenticated: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var user by remember { mutableStateOf("") }
    val emailErrorMessage: String? =
        if (validateAccountEmail(user)) {
            null
        } else {
            "Informe um e-mail válido, com até $MAX_EMAIL_ADD_LENGTH caracteres."
        }
    var password by remember { mutableStateOf("") }
    val passwordVisibility = rememberPasswordVisibility()
    var loginFailed by remember { mutableStateOf(false) }

    var isSigningIn by remember { mutableStateOf(false) }
    var loginError by remember { mutableStateOf<String?>(null) }

    val auth = remember { FirebaseAuth.getInstance() }

    LoginContent(
        user = user,
        password = password,
        passwordVisibility = passwordVisibility,
        emailErrorMessage = emailErrorMessage,
        loginFailed = loginFailed,
        loginError = loginError,
        isSigningIn = isSigningIn,
        onUserChange = { newValue ->
            if (acceptsAuthInput(newValue, LOGIN_EMAIL_MAX_LENGTH)) user = newValue
            loginFailed = false
            loginError = null
        },
        onPasswordChange = { newValue ->
            if (acceptsAuthInput(newValue, LOGIN_PASSWORD_MAX_LENGTH)) password = newValue
            loginFailed = false
            loginError = null
        },
        onBack = {
            if (!navController.popBackStack(Screens.ENTRY_SCREEN, inclusive = false)) {
                navController.navigate(Screens.ENTRY_SCREEN) { launchSingleTop = true }
            }
        },
        onRecovery = {
            navController.navigate(Screens.RECOVERY_PASSWORD_REQUEST_SCREEN) { launchSingleTop = true }
        },
        onLogin = {
            if (user.isBlank() || password.isEmpty()) {
                loginFailed = true
                loginError = "Informe o e-mail e a senha."
            } else if (!validateAccountEmail(user)) {
                loginFailed = true
                loginError = "Informe um e-mail válido."
            } else {
                isSigningIn = true
                loginFailed = false
                loginError = null

                auth.signInWithEmailAndPassword(user, password)
                    .addOnSuccessListener { result ->
                        val uid = result.user?.uid

                        if (uid != null && auth.currentUser?.uid == uid) {
                            onAuthenticated(uid)
                        } else {
                            isSigningIn = false
                            loginFailed = true
                            loginError = "Não foi possível identificar a conta autenticada."
                        }
                    }
                    .addOnFailureListener {
                        isSigningIn = false
                        loginFailed = true
                        loginError =
                            "Não foi possível entrar. Verifique os dados e a conexão."
                    }
            }
        },
        modifier = modifier
    )
}

@Composable
internal fun LoginContent(
    user: String,
    password: String,
    passwordVisibility: PasswordVisibilityState,
    emailErrorMessage: String?,
    loginFailed: Boolean,
    loginError: String?,
    isSigningIn: Boolean,
    onUserChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onBack: () -> Unit,
    onRecovery: () -> Unit,
    onLogin: () -> Unit,
    modifier: Modifier = Modifier
) {
    RoomMatePublicLayout(modifier = modifier, onBack = onBack) {
        RoomMateScreenHeader(
            title = "Bem-vindo de volta!",
            description = "Entre na sua conta para continuar.",
            icon = Icons.Filled.Person,
            centered = true
        )
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(Dim.actionSpacing)
        ) {
            Column {
                RoomMateTextField(
                    value = user,
                    onValueChange = onUserChange,
                    label = "E-mail",
                    enabled = !isSigningIn,
                    isError = emailErrorMessage != null,
                    leadingIcon = Icons.Filled.Email,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    supportingText = if (emailErrorMessage != null) {
                        { Text(emailErrorMessage, color = MaterialTheme.colorScheme.error) }
                    } else null
                )
                RoomMateFieldNote(
                    text = "${user.length}/$LOGIN_EMAIL_MAX_LENGTH",
                    highlighted = user.length == LOGIN_EMAIL_MAX_LENGTH
                )
            }
            Column {
                RoomMateTextField(
                    value = password,
                    onValueChange = onPasswordChange,
                    label = "Senha",
                    enabled = !isSigningIn,
                    leadingIcon = Icons.Filled.Lock,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    visualTransformation = passwordVisibility.visualTransformation,
                    trailingIcon = {
                        PasswordVisibilityToggle(
                            state = passwordVisibility,
                            enabled = !isSigningIn
                        )
                    }
                )
                RoomMateFieldNote(
                    text = loginError ?: if (!loginFailed) {
                        "${password.length}/$LOGIN_PASSWORD_MAX_LENGTH"
                    } else {
                        "Usuário e/ou senha incorretos"
                    },
                    highlighted = password.length == LOGIN_PASSWORD_MAX_LENGTH || loginFailed
                )
                TextButton(onClick = onRecovery, modifier = Modifier.align(Alignment.End)) {
                    Text("Recuperar senha")
                }
            }
            RoomMatePrimaryButton(
                text = if (isSigningIn) "Entrando..." else "Entrar",
                onClick = onLogin,
                modifier = Modifier.fillMaxWidth(),
                enabled = !isSigningIn,
                loading = isSigningIn
            )
        }
    }
}

@Preview(name = "Claro", showBackground = true, widthDp = 393, heightDp = 851)
@Preview(name = "Escuro", showBackground = true, widthDp = 393, heightDp = 851,
    uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun LoginScreenPreview() {
    RoomMateHubTheme(dynamicColor = false) {
        LoginContent(
            user = "usuario@example.com", password = "",
            passwordVisibility = rememberPasswordVisibility(),
            emailErrorMessage = null, loginFailed = false, loginError = null,
            isSigningIn = false, onUserChange = {}, onPasswordChange = {},
            onBack = {}, onRecovery = {}, onLogin = {}
        )
    }
}
