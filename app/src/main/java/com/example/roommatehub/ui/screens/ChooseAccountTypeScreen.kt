package com.example.roommatehub.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import com.example.roommatehub.utils.Screens


@Composable
fun ChooseAccountTypeScreen( navController: NavController, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize()
    )
    {
        Button(modifier = Modifier.padding(start = 15.dp, top = 50.dp), onClick = {navController.navigate(Screens.ENTRY_SCREEN)}) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Voltar"
            )
        }

        Column(
            modifier = modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(
                10.dp,
                Alignment.CenterVertically
            ),
            horizontalAlignment = Alignment.CenterHorizontally
        )
        {
            Button(
                modifier = Modifier.fillMaxWidth(.6f)
                    .height(70.dp),
                onClick = {
                    navController.navigate(Screens.OWNER_FILL_PERSONAL_DATA_SCREEN)
                }
            )
            {
                Text("Quero anunciar um imóvel")
            }
            Button(
                modifier = Modifier.fillMaxWidth(.6f)
                    .height(70.dp),
                onClick = {
                    navController.navigate(Screens.TENANT_FILL_PERSONAL_DATA_SCREEN)
                }
            )
            {
                Text("Quero alugar um imóvel")
            }
        }
    }

}

@Preview(showBackground = true)
@Composable
fun ChooseAccountTypeScreenPreview() {
    RoomMateHubTheme {
        Surface {
            val navController = rememberNavController()
            ChooseAccountTypeScreen(navController = navController)
        }
    }
}
