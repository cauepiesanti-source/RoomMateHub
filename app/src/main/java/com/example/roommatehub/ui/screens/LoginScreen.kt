package com.example.roommatehub.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.roommatehub.ui.theme.RoomMateHubTheme
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import com.example.roommatehub.utils.Screens
import androidx.compose.ui.text.font.FontWeight
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import com.example.roommatehub.utils.components.PasswordVisibilityToggle
import com.example.roommatehub.utils.components.rememberPasswordVisibility
import com.example.roommatehub.utils.validateAccountEmail
import com.example.roommatehub.utils.MAX_EMAIL_ADD_LENGTH
private const val LOGIN_EMAIL_MAX_LENGTH = 100
private const val LOGIN_PASSWORD_MAX_LENGTH = 20

private fun acceptsLoginInput(
    value: String,
    maxLength: Int
): Boolean =
    value.length <= maxLength &&
            value.none { character ->
                character.isWhitespace() || character.isISOControl()
            }

@Composable
fun LoginScreen( navController: NavController, modifier: Modifier = Modifier) {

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
    val firestore = remember { FirebaseFirestore.getInstance() }

    Column(
        modifier = modifier.fillMaxSize()
    )
    {
        Button(modifier = Modifier.padding(start = 15.dp, top = 50.dp), onClick = {navController.navigate(Screens.ENTRY_SCREEN)}) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Voltar"
            )
        }

        Column(
            modifier = modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        )
        {
            TextField(
                value = user,
                onValueChange = { newValue ->
                    if (
                        acceptsLoginInput(
                            value = newValue,
                            maxLength = LOGIN_EMAIL_MAX_LENGTH
                        )
                    ) {
                        user = newValue
                    }

                    loginFailed = false
                    loginError = null
                },
                placeholder = { Text("Email") },
                enabled = !isSigningIn,
                singleLine = true,
                isError = emailErrorMessage != null,
                supportingText = {
                    emailErrorMessage?.let { error ->
                        Text(
                            text = error,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            )
            Text(
                text = "${user.length}/$LOGIN_EMAIL_MAX_LENGTH",
                style = MaterialTheme.typography.bodySmall,
                color = if(user.length == LOGIN_EMAIL_MAX_LENGTH) Color.Red else Color.Gray,
                fontWeight = if(user.length == LOGIN_EMAIL_MAX_LENGTH) FontWeight.Bold else FontWeight.SemiBold,
                modifier = Modifier.align(Alignment.End).padding(end = 70.dp)
            )
            TextField(
                value = password,
                onValueChange = { newValue ->
                    if (
                        acceptsLoginInput(
                            value = newValue,
                            maxLength = LOGIN_PASSWORD_MAX_LENGTH
                        )
                    ) {
                        password = newValue
                    }

                    loginFailed = false
                    loginError = null
                },
                placeholder = { Text(text = "Senha") },
                modifier = Modifier.padding(top = 10.dp),
                enabled = !isSigningIn,
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password
                ),
                visualTransformation = passwordVisibility.visualTransformation,
                trailingIcon = {
                    PasswordVisibilityToggle(
                        state = passwordVisibility,
                        enabled = !isSigningIn
                    )
                }
            )
            Text(
                text = loginError ?: if (!loginFailed) {
                    "${password.length}/$LOGIN_PASSWORD_MAX_LENGTH"
                } else {
                    "Usuário e/ou senha incorretos"
                },
                style = MaterialTheme.typography.bodySmall,
                color = if((password.length == LOGIN_PASSWORD_MAX_LENGTH) || loginFailed) Color.Red else Color.Gray,
                fontWeight = if(password.length == LOGIN_PASSWORD_MAX_LENGTH || loginFailed) FontWeight.Bold else FontWeight.SemiBold,
                modifier = Modifier.align(Alignment.End).padding(end = 70.dp)
            )
            TextButton(modifier = Modifier
                .padding(start = 170.dp)
                .size(width = 135.dp, height = 30.dp),
                onClick = { navController.navigate(Screens.RECOVERY_PASSWORD_REQUEST_SCREEN)},
                contentPadding = PaddingValues(start = 15.dp, top = 5.dp)
            )
            {
                Text(
                    modifier = Modifier.fillMaxSize(),
                    text = "Recuperar senha",
                )
            }
            Button(
                enabled = !isSigningIn,
                onClick = {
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
                                val userId = result.user?.uid

                                if (userId == null) {
                                    isSigningIn = false
                                    loginFailed = true
                                    loginError = "Não foi possível identificar a conta."
                                    auth.signOut()
                                } else {
                                    firestore.collection("users")
                                        .document(userId)
                                        .get()
                                        .addOnSuccessListener { document ->
                                            isSigningIn = false

                                            if (
                                                document.exists() &&
                                                document.getString("accountType") == "Tenant"
                                            ) {
                                                navController.navigate(
                                                    Screens.TENANT_MAIN_SCREEN
                                                ) {
                                                    popUpTo(Screens.LOGIN_SCREEN) {
                                                        inclusive = true
                                                    }
                                                    launchSingleTop = true
                                                }
                                            } else {
                                                loginFailed = true
                                                loginError =
                                                    "Não foi encontrado um perfil de inquilino para esta conta."
                                                auth.signOut()
                                            }
                                        }
                                        .addOnFailureListener {
                                            isSigningIn = false
                                            loginFailed = true
                                            loginError =
                                                "Não foi possível carregar o perfil. Tente novamente."
                                            auth.signOut()
                                        }
                                }
                            }
                            .addOnFailureListener {
                                isSigningIn = false
                                loginFailed = true
                                loginError =
                                    "Não foi possível entrar. Verifique os dados e a conexão."
                            }
                    }
                }
            ) {
                Text(if (isSigningIn) "Entrando..." else "Entrar")
            }
        }
    }


}

@Preview(showBackground = true)
@Composable
fun LoginScreenPreview() {
    RoomMateHubTheme {
        Surface {
            val navController = rememberNavController()
            LoginScreen(navController = navController)
        }
    }
}
