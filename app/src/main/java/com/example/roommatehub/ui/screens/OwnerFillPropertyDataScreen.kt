package com.example.roommatehub.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Button
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavController
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import com.example.roommatehub.utils.Screens
import com.example.roommatehub.utils.components.OwnerCreateListing
@Composable
fun OwnerFillPropertyDataScreen( navController: NavController, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize()
    )
    {
        Button(
            modifier = Modifier.padding(start = 15.dp, top = 30.dp),
            onClick = { navController.navigate(Screens.OWNER_CREATE_ACCOUNT_SCREEN) }) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Voltar"
            )
        }
        OwnerCreateListing(navController)
    }
}