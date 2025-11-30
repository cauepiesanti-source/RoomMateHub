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
import androidx.compose.material3.TextField
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.roommatehub.utils.Screens

@Composable
fun RecoveryPasswordReceiveCodeScreen( navController: NavController, modifier: Modifier = Modifier) {
    var recoveryCode by remember { mutableStateOf(value = "") }
    Column(
        modifier = modifier.fillMaxSize(),
    )
    {
        Button(modifier = Modifier.padding(start = 15.dp, top = 50.dp), onClick = {navController.navigate(Screens.RECOVERY_PASSWORD_REQUEST_SCREEN)}) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Voltar"
            )
        }

        Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center)
        {
            TextField(
                value = recoveryCode,
                onValueChange = { recoveryCode = it },
                placeholder = { Text(text = "Código recebido") }

            )
            Button(modifier = Modifier.padding(top = 20.dp), onClick = {navController.navigate(Screens.RECOVERY_PASSWORD_NEW_PASSWORD_SCREEN)})
            {
                Text("Confirmar")
            }
        }

    }

}

@Preview(showBackground = true)
@Composable
fun RecoveryPasswordReceiveCodeScreenPreview() {
    RoomMateHubTheme {
        Surface {
            val navController = rememberNavController()
            RecoveryPasswordReceiveCodeScreen(navController = navController)
        }
    }
}