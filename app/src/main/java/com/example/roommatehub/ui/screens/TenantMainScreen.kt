package com.example.roommatehub.ui.screens
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.*
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import com.example.roommatehub.utils.Screens

@OptIn(ExperimentalMaterial3Api::class) // Anotação adicionada aqui!
@Composable
fun TenantMainScreen( navController: NavController, modifier: Modifier = Modifier) {
    // 1. Controle do estado do menu lateral (aberto/fechado)
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val options = listOf("Anúncios", "Solicitações")
    var titleText by remember { mutableStateOf(options[0]) }


    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            // 3. Conteúdo do menu lateral
            ModalDrawerSheet(
                modifier = Modifier
                    .fillMaxWidth(0.7f) // Ocupa 70% da largura da tela
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Menu",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(bottom = 20.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    options.forEachIndexed{ index, optionText ->
                        Button(

                            onClick = {
                                titleText = optionText
                                scope.launch {
                                    drawerState.close()
                                }
                                when(index) {
                                    0 -> {

                                    }
                                    1 -> {

                                    }

                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        {
                            Text(optionText)
                        }
                        if (index < options.lastIndex){
                            Spacer(modifier = Modifier.height(8.dp))
                        }


                    }
                }
            }
        }
    ) {
        // 2. Conteúdo principal da tela
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(text = titleText) },
                    navigationIcon = {
                        IconButton(onClick = {
                            scope.launch {
                                drawerState.apply {
                                    if (isClosed) open() else close()
                                }
                            }
                        }) {
                            Icon(
                                imageVector = Icons.Default.Menu,
                                contentDescription = "Abrir menu"
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = {
                            // Ação ao clicar no ícone
                            println("Ícone de Usuário Clicado!")
                        }) {
                            Icon(
                                imageVector = Icons.Default.AccountCircle,
                                contentDescription = "Perfil do Usuário"
                            )
                        }
                    }




                )


            }
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                Text("Conteúdo da tela atual")
            }
        }
    }

}

@Preview(showBackground = true)
@Composable
fun TenantMainScreenPreview() {
    RoomMateHubTheme {
        Surface {
            val navController = rememberNavController()
            TenantMainScreen(navController = navController)
        }
    }
}