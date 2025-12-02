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
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.example.roommatehub.utils.MAX_RECEIVE_CODE_LENGTH
import com.example.roommatehub.utils.Screens

fun validateCode(code: String):Boolean
{
    //Implementar lógica de validação BD
    return true
}

@Composable
fun RecoveryPasswordReceiveCodeScreen( navController: NavController, modifier: Modifier = Modifier) {
    var recoveryCode by remember { mutableStateOf(value = "") }
    var failed by remember { mutableStateOf(false) }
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
                onValueChange = { newValue ->
                    if(newValue.all{it.isDigit()} && newValue.length <= MAX_RECEIVE_CODE_LENGTH)
                    {
                        recoveryCode = newValue
                    }
                    failed = false
                },
                placeholder = { Text(text = "Código recebido") },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                )

            )
            Text(
                text = if (!failed) "${recoveryCode.length}/$MAX_RECEIVE_CODE_LENGTH" else "Código inválido",
                style = MaterialTheme.typography.bodySmall,
                color = if((recoveryCode.length == MAX_RECEIVE_CODE_LENGTH) || failed) Color.Red else Color.Gray,
                fontWeight = if(recoveryCode.length == MAX_RECEIVE_CODE_LENGTH || failed) FontWeight.Bold else FontWeight.SemiBold,
                modifier = Modifier.align(Alignment.End).padding(end = 70.dp)
            )
            Button(
                modifier = Modifier
                    .padding(top = 5.dp),
                onClick = {

                    if(validateCode(recoveryCode))
                    {
                        navController.navigate(Screens.RECOVERY_PASSWORD_NEW_PASSWORD_SCREEN)
                    }
                    else
                    {
                        failed = true
                    }
                    
                }
            )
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