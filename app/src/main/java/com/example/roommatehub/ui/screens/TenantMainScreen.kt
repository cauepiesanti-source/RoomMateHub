package com.example.roommatehub.ui.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.navigation.NavController
import com.example.roommatehub.ui.components.RoomMateDestination
import com.example.roommatehub.ui.components.RoomMateMainNavigation
import com.example.roommatehub.utils.Screens

@Composable
fun TenantMainScreen(
    navController: NavController,
    viewerId: String,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    var currSubScreen by remember { mutableStateOf(0) }
    var showAlertDialog by rememberSaveable { mutableStateOf(false) }
    val destinations = listOf(
        RoomMateDestination("Anúncios", Icons.Filled.Search),
        RoomMateDestination("Solicitações", Icons.Filled.Assignment)
    )
    RoomMateMainNavigation(
        modifier = modifier,
        accountLabel = "Locatário",
        destinations = destinations,
        selectedIndex = currSubScreen,
        drawerState = drawerState,
        onSelect = { currSubScreen = it },
        onProfile = {
            navController.navigate(Screens.TENANT_EDIT_PERSONAL_DATA_SCREEN) {
                launchSingleTop = true
            }
        },
        onSignOutRequest = { showAlertDialog = true }
    ) {
        when (currSubScreen) {
            0 -> ListingsFeedScreen(viewerId = viewerId, ownOnly = false)
            1 -> TenantRequestsScreen(viewerId)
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
