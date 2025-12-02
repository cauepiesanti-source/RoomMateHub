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
import com.example.roommatehub.utils.MAX_PASS_LENGTH
import com.example.roommatehub.utils.MAX_USERNAME_LENGTH

fun validateLogin(username: String, password: String): Boolean
{
    // Implementar validação no BD
    return true
}

@Composable
fun LoginScreen( navController: NavController, modifier: Modifier = Modifier) {

    var user by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var loginFailed by remember { mutableStateOf(false) }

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
                    if(newValue.length <= MAX_USERNAME_LENGTH)
                    {
                        user = newValue
                    }
                    loginFailed = false
                },
                placeholder = { Text("Usuário") }
            )
            Text(
                text = "${user.length}/$MAX_USERNAME_LENGTH",
                style = MaterialTheme.typography.bodySmall,
                color = if(user.length == MAX_USERNAME_LENGTH) Color.Red else Color.Gray,
                fontWeight = if(user.length == MAX_USERNAME_LENGTH) FontWeight.Bold else FontWeight.SemiBold,
                modifier = Modifier.align(Alignment.End).padding(end = 70.dp)
            )
            TextField(
                value = password,
                onValueChange = { newValue ->
                    if(newValue.length <= MAX_PASS_LENGTH)
                    {
                        password = newValue
                    }

                    loginFailed = false
                },
                placeholder = { Text(text = "Senha") },
                modifier = Modifier.padding(top = 10.dp)
            )
            Text(
                text = if (!loginFailed) "${password.length}/$MAX_PASS_LENGTH" else "Usuário e/ou senha incorretos",
                style = MaterialTheme.typography.bodySmall,
                color = if((password.length == MAX_PASS_LENGTH) || loginFailed) Color.Red else Color.Gray,
                fontWeight = if(password.length == MAX_PASS_LENGTH || loginFailed) FontWeight.Bold else FontWeight.SemiBold,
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
                onClick = {
                    if(validateLogin(user, password))
                    {
                        navController.navigate(Screens.OWNER_MAIN_SCREEN)
                    }
                    else
                    {
                        loginFailed = true
                    }
                }
            )
            {
                Text("Entrar")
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
