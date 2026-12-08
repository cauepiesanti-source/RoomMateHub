package com.example.roommatehub.ui.screens

import com.example.roommatehub.ui.theme.DarkModeToggle
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.roommatehub.ui.theme.RoomMateHubTheme
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.*
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import com.example.roommatehub.R
import kotlinx.coroutines.launch
import com.example.roommatehub.utils.Screens
import com.example.roommatehub.utils.components.OwnerListingsFeed
import com.example.roommatehub.utils.components.OwnerMyListingsFeed
import com.example.roommatehub.utils.ListingDataClass
import com.example.roommatehub.utils.components.DeleteListing

//---------TESTE----------//
private val images = listOf (
    Pair(com.example.roommatehub.R.drawable.imagem_ap, "imagem_1"),
    Pair(com.example.roommatehub.R.drawable.imagem_ap2, "imagem_2"),
    Pair(com.example.roommatehub.R.drawable.imagem_ap3, "imagem_3"),
    Pair(com.example.roommatehub.R.drawable.imagem_ap4, "imagem_4"),
    Pair(com.example.roommatehub.R.drawable.imagem_ap2, "imagem_5"),
    Pair(com.example.roommatehub.R.drawable.imagem_ap3, "imagem_6"),
    Pair(com.example.roommatehub.R.drawable.imagem_ap4, "imagem_7"),
    Pair(com.example.roommatehub.R.drawable.imagem_ap2, "imagem_8"),
    Pair(com.example.roommatehub.R.drawable.imagem_ap3, "imagem_9"),
    Pair(R.drawable.imagem_ap4, "imagem_10")
)
private val listingDataValues  = Pair(
    listOf(
        "Curitiba",
        "Centro",
        "135m²"
    ),
    listOf(
        "Cauê Piesanti dos Santos",
        "23",
        "Masculino"
    )
)
private val listing = ListingDataClass(images,listingDataValues)
//private val listingList = listOf(listing,listing,listing,listing,listing)

@Composable
fun ConfirmationDialog(
onDismiss: () -> Unit,
onConfirm: () -> Unit
)
{
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {Text("Sair da Conta")},
        text = {Text("Deseja realmente sair da conta?")},
        confirmButton = {
            Button(
                onClick = {
                    onConfirm()
                    onDismiss() // fecha o diálogo
                }
            )
            {
                Text("Sim")
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = {
                    onDismiss() // fecha o diálogo
                }
            )
            {
                Text("Não")
            }
        }
    )
}

typealias DeleteListing = (id: Int) -> Unit

@OptIn(ExperimentalMaterial3Api::class) // Anotação adicionada aqui!
@Composable
fun OwnerMainScreen(
    navController: NavController,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    // 1. Controle do estado do menu lateral (aberto/fechado)
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val options = listOf("Meus anúncios", "Anúncios", "Confirmações")
    val startSubScreen = 0
    val currSubScreen = remember {mutableStateOf(startSubScreen)}
    val showAlertDialog = remember {mutableStateOf(false)}
    val listingList = remember { mutableStateListOf<ListingDataClass>(listing,listing,listing,listing,listing)}

    val deleteListing: DeleteListing = { id ->
        listingList.removeAt(id)
    }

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
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                )
                {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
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
                                    currSubScreen.value = index
                                    scope.launch {
                                        drawerState.close()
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
                    Column(modifier = Modifier.fillMaxWidth()) {
                        DarkModeToggle()
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError
                            ),
                            onClick =
                                {
                                    showAlertDialog.value = true
                                    // Mostrar o alert: Deseja realmente sair da conta?
                                }
                        )
                        {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                            )
                            {
                                Text(modifier=Modifier,
                                    text="Sair da conta")
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Logout,
                                    contentDescription = "Sair da conta"
                                )
                            }
                        }
                    }
                }
            }
            if (showAlertDialog.value)
            {
                ConfirmationDialog(
                    onDismiss = {
                        showAlertDialog.value = false
                    },
                    onConfirm = {
                        showAlertDialog.value = false
                        onSignOut()
                    }
                )
            }
        }
    ) {
        // 2. Conteúdo principal da tela
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(text = options[currSubScreen.value]) },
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
                        IconButton(
                            onClick = {
                                navController.navigate(Screens.OWNER_EDIT_PERSONAL_DATA_SCREEN) {
                                    launchSingleTop = true
                                }
                            }
                        ) {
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
            )
            {
                when(currSubScreen.value){
                    0 -> {
                        OwnerMyListingsFeed(navController,listingList, deleteListing)
                    }
                    1 -> {
                        OwnerListingsFeed(listingList)
                    }
                    2 -> {
                        OwnerConfirmationScreen(navController)
                    }

                }
            }
        }
    }

}

@Preview(showBackground = true)
@Composable
fun OwnerMainScreenPreview() {
    RoomMateHubTheme {
        Surface {
            val navController = rememberNavController()
            OwnerMainScreen(
                navController = navController,
                onSignOut = {}
            )
        }
    }
}