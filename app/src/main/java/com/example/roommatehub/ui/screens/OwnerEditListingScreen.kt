package com.example.roommatehub.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavController

@Composable
fun OwnerEditListingScreen(
    navController: NavController,
    ownerId: String,
    listingId: String,
    modifier: Modifier = Modifier
) {
    ListingEditorScreen(
        ownerId = ownerId,
        listingId = listingId,
        modifier = modifier,
        onBack = {
            navController.popBackStack()
        },
        onEditCreated = {}
    )
}