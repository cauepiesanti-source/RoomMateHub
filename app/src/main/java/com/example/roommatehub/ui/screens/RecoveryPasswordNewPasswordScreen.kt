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
                onValueChange = { newPassword = it },
                placeholder = { Text("Digite a nova senha") },

                )
            TextField(
                value = newPasswordConfirmed,
                onValueChange = { newPasswordConfirmed = it },
                placeholder = { Text(text = "Confirme a nova senha") },
                modifier = Modifier.padding(top = 10.dp)

            )
            Button(modifier = Modifier.padding(top = 20.dp),onClick = {navController.navigate(Screens.LOGIN_SCREEN)})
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
