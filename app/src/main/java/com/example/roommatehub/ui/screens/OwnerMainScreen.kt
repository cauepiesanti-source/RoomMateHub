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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Modifier
import androidx.navigation.NavController
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.*
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import kotlinx.coroutines.launch
import com.example.roommatehub.utils.Screens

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
    ownerId: String,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    // 1. Controle do estado do menu lateral (aberto/fechado)
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val options = listOf("Meus anúncios", "Confirmações")
    val startSubScreen = 0
    val currSubScreen = remember {mutableStateOf(startSubScreen)}
    val showAlertDialog = remember {mutableStateOf(false)}
    val requestsVm: RequestsViewModel = viewModel(key = "owner-requests-$ownerId", factory = RequestsViewModel.factory(ownerId, true))
    val requestState by requestsVm.state.collectAsStateWithLifecycle()
    val requestNow = requestClock()
    val pendingCount = (requestState as? RequestsState.Ready)?.rows?.count { it.status == com.example.roommatehub.repository.InterestState.PENDING && it.serverDeadlineElapsed > requestNow }
    LaunchedEffect(ownerId, drawerState.isOpen, currSubScreen.value) {
        if (drawerState.isOpen || currSubScreen.value == 1) requestsVm.refresh()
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
                                Text(if (index == 1 && pendingCount != null) "$optionText ($pendingCount)" else optionText)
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
                        ListingsFeedScreen(
                            viewerId = ownerId,
                            ownOnly = true,
                            onCreate = {
                                navController.navigate(Screens.OWNER_CREATE_LISTING_SCREEN)
                            },
                            onEdit = { listingId ->
                                navController.navigate(Screens.ownerEditListingRoute(listingId))
                            }
                        )
                    }
                    1 -> {
                        OwnerConfirmationScreen(requestsVm)
                    }

                }
            }
        }
    }

}
