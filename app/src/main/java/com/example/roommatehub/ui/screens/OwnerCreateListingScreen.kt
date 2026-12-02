package com.example.roommatehub.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavController
import com.example.roommatehub.utils.Screens

@Composable
fun OwnerCreateListingScreen(
    navController: NavController,
    ownerId: String,
    modifier: Modifier = Modifier
) {
    ListingEditorScreen(
        ownerId = ownerId,
        listingId = null,
        modifier = modifier,
        onBack = {
            navController.popBackStack()
        },
        onEditCreated = { listingId ->
            navController.navigate(
                Screens.ownerEditListingRoute(listingId)
            ) {
                popUpTo(Screens.OWNER_CREATE_LISTING_SCREEN) {
                    inclusive = true
                }
                launchSingleTop = true
            }
        }
    )
}