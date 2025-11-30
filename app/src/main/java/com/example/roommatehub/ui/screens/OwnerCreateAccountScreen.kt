package com.example.roommatehub.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
fun OwnerCreateAccountScreen( navController: NavController, modifier: Modifier = Modifier) {

    var user by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxSize()
    )
    {
        Button(modifier = Modifier.padding(start = 15.dp, top = 50.dp), onClick = {navController.navigate(Screens.OWNER_FILL_PERSONAL_DATA_SCREEN)}) {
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
                onValueChange = { user = it },
                placeholder = { Text("Usuário") },

                )
            TextField(
                value = password,
                onValueChange = { password = it },
                placeholder = { Text(text = "Senha") },
                modifier = Modifier.padding(top = 10.dp)

            )
            Button(
                modifier = Modifier.padding(top = 10.dp),
                onClick = {showDialog = true},
            )
            {
                Text("Criar conta")
            }
        }

        if (showDialog) {
            AlertDialog(
                onDismissRequest = {
                    // Fecha o diálogo se o usuário clicar fora ou pressionar o botão Voltar
                    showDialog = false
                },
                title = {
                    Text(text = "Anúncio de Imóvel")
                },
                text = {
                    Text("Deseja anunciar um imóvel agora?")
                },
                confirmButton = {
                    Button(
                        onClick = {
                            // Ação para SIM
                            showDialog = false
                            navController.navigate(Screens.OWNER_FILL_PROPERTY_DATA_SCREEN)
                        }
                    ) {
                        Text("Sim")
                    }
                },
                dismissButton = {
                    Button(
                        onClick = {
                            // Ação para NÃO
                            showDialog = false
                            navController.navigate(Screens.OWNER_MAIN_SCREEN)
                        }
                    ) {
                        Text("Não")
                    }
                }
            )
        }
    }




}

@Preview(showBackground = true)
@Composable
fun OwnerCreateAccountScreenPreview() {
    RoomMateHubTheme {
        Surface {
            val navController = rememberNavController()
            OwnerCreateAccountScreen(navController = navController)
        }
    }
}
