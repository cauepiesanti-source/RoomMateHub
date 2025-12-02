package com.example.roommatehub.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.roommatehub.ui.theme.RoomMateHubTheme
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextField
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import com.example.roommatehub.utils.MAX_EMAIL_ADD_LENGTH
import com.example.roommatehub.utils.Screens

fun validateEmailAdd(email_add: String):Boolean {

    val regex = "[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}".toRegex()
    return regex.matches(email_add)
}

@Composable
fun RecoveryPasswordRequestScreen( navController: NavController, modifier: Modifier = Modifier) {
    var email by remember { mutableStateOf(value = "") }
    var failed by remember {mutableStateOf(false)}
    Column(
        modifier = modifier.fillMaxSize(),
    )
    {
        Button(modifier = Modifier.padding(start = 15.dp, top = 50.dp), onClick = {navController.navigate(Screens.LOGIN_SCREEN)}) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Voltar"
            )
        }

        Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center)
        {
            TextField(
                value = email,
                onValueChange = { newValue ->
                    if(newValue.length <= MAX_EMAIL_ADD_LENGTH)
                    {
                        email = newValue
                    }
                    failed = false
                },
                placeholder = { Text(text = "email") }

            )
            Text(
                text = if (!failed) "${email.length}/$MAX_EMAIL_ADD_LENGTH" else "Endereço de email inválido" ,
                style = MaterialTheme.typography.bodySmall,
                // Rever quando deve realmente ficar vermelho
                color = if((email.length == MAX_EMAIL_ADD_LENGTH) || failed) Color.Red else Color.Gray,
                fontWeight = if(email.length == MAX_EMAIL_ADD_LENGTH || failed) FontWeight.Bold else FontWeight.SemiBold,
                modifier = Modifier.align(Alignment.End).padding(end = 70.dp)
            )
            Button(
                modifier = Modifier
                    .padding(top = 10.dp),
                onClick = {
                    if(validateEmailAdd(email))
                    {
                        navController.navigate(Screens.RECOVERY_PASSWORD_RECEIVE_CODE_SCREEN)
                    }
                    else
                    {
                        failed = true
//                        counterMsg.value = "Endereço de email inválido"
                    }
                }
            )
            {
                Text("Receber código")
            }
        }

    }

}

@Preview(showBackground = true)
@Composable
fun RecoveryPasswordRequestScreenPreview() {
    RoomMateHubTheme {
        Surface {
            val navController = rememberNavController()
            RecoveryPasswordRequestScreen(navController = navController)
        }
    }
}