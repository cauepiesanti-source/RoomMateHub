package com.example.roommatehub.ui.screens
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import com.example.roommatehub.utils.MAX_PASS_LENGTH
import com.example.roommatehub.utils.MAX_RECEIVE_CODE_LENGTH
import com.example.roommatehub.utils.Screens

@Composable
fun RecoveryPasswordNewPasswordScreen( navController: NavController, modifier: Modifier = Modifier) {

    var newPassword by remember { mutableStateOf("") }
    var newPasswordConfirmed by remember { mutableStateOf("") }

    Column(
        modifier = modifier.fillMaxSize()
    )
    {
        Button(modifier = Modifier.padding(start = 15.dp, top = 50.dp), onClick = {navController.navigate(Screens.RECOVERY_PASSWORD_RECEIVE_CODE_SCREEN)}) {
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
                value = newPassword,
                onValueChange = { newValue ->
                    if(newValue.length <= MAX_PASS_LENGTH)
                    {
                        newPassword = newValue
                    }
                },
                placeholder = { Text("Digite a nova senha") },

            )
            Text(
                text = "${newPassword.length}/$MAX_PASS_LENGTH",
                style = MaterialTheme.typography.bodySmall,
                color = if(newPassword.length == MAX_PASS_LENGTH) Color.Red else Color.Gray,
                fontWeight = if(newPassword.length == MAX_PASS_LENGTH) FontWeight.Bold else FontWeight.SemiBold,
                modifier = Modifier.align(Alignment.End).padding(end = 70.dp)
            )
            TextField(
                value = newPasswordConfirmed,
                onValueChange = { newValue ->
                    if(newValue.length <= MAX_PASS_LENGTH)
                    {
                        newPasswordConfirmed = newValue
                    }
                },
                placeholder = { Text(text = "Confirme a nova senha") },
                modifier = Modifier.padding(top = 10.dp)

            )
            Text(
                text = if((newPassword != newPasswordConfirmed) && (newPasswordConfirmed.length >= newPassword.length)) "Senhas não coincidem" else "${newPasswordConfirmed.length}/$MAX_PASS_LENGTH",
                style = MaterialTheme.typography.bodySmall,
                color = if((newPassword != newPasswordConfirmed) && (newPasswordConfirmed.length >= newPassword.length)) Color.Red else Color.Gray,
                fontWeight = if(newPasswordConfirmed.length == MAX_PASS_LENGTH) FontWeight.Bold else FontWeight.SemiBold,
                modifier = Modifier.align(Alignment.End).padding(end = 70.dp)
            )
            Button(
                modifier = Modifier
                    .padding(top = 20.dp),
                onClick = {
                    if(newPassword == newPasswordConfirmed)
                    {
                        navController.navigate(Screens.LOGIN_SCREEN)
                    }
                }
            )
            {
                Text("Confirmar Alteração")
            }
        }
    }


}

@Preview(showBackground = true)
@Composable
fun RecoveryPasswordNewPasswordScreenPreview() {
    RoomMateHubTheme {
        Surface {
            val navController = rememberNavController()
            RecoveryPasswordNewPasswordScreen(navController = navController)
        }
    }
}
