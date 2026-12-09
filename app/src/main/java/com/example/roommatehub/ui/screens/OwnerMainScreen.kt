package com.example.roommatehub.ui.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.Modifier
import androidx.navigation.NavController
import com.example.roommatehub.ui.components.RoomMateDestination
import com.example.roommatehub.ui.components.RoomMateMainNavigation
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

@Composable
fun OwnerMainScreen(
    navController: NavController,
    ownerId: String,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    var currSubScreen by remember { mutableStateOf(0) }
    var showAlertDialog by rememberSaveable { mutableStateOf(false) }
    val requestsVm: RequestsViewModel = viewModel(key = "owner-requests-$ownerId", factory = RequestsViewModel.factory(ownerId, true))
    val requestState by requestsVm.state.collectAsStateWithLifecycle()
    val requestNow = requestClock()
    val pendingCount = (requestState as? RequestsState.Ready)?.rows?.count { it.status == com.example.roommatehub.repository.InterestState.PENDING && it.serverDeadlineElapsed > requestNow }
    LaunchedEffect(ownerId, drawerState.isOpen) {
        if (drawerState.isOpen) requestsVm.refresh()
    }
    val destinations = listOf(
        RoomMateDestination("Meus anúncios", Icons.Filled.Home),
        RoomMateDestination("Confirmações", Icons.Filled.Assignment, pendingCount)
    )
    RoomMateMainNavigation(
        modifier = modifier,
        accountLabel = "Proprietário",
        destinations = destinations,
        selectedIndex = currSubScreen,
        drawerState = drawerState,
        onSelect = { currSubScreen = it },
        onProfile = {
            navController.navigate(Screens.OWNER_EDIT_PERSONAL_DATA_SCREEN) {
                launchSingleTop = true
            }
        },
        onSignOutRequest = { showAlertDialog = true }
    ) {
        when (currSubScreen) {
            0 -> ListingsFeedScreen(
                viewerId = ownerId,
                ownOnly = true,
                onCreate = {
                    navController.navigate(Screens.OWNER_CREATE_LISTING_SCREEN)
                },
                onEdit = { listingId ->
                    navController.navigate(Screens.ownerEditListingRoute(listingId))
                }
            )
            1 -> OwnerConfirmationScreen(requestsVm)
        }
    }
    if (showAlertDialog) {
        ConfirmationDialog(
            onDismiss = { showAlertDialog = false },
            onConfirm = {
                showAlertDialog = false
                onSignOut()
            }
        )
    }
}
