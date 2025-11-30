package com.example.roommatehub.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import com.example.roommatehub.utils.Screens

@Composable
fun OwnerPreViewListingScreen( navController: NavController, modifier: Modifier = Modifier) {

    Column(
        modifier = modifier.fillMaxSize()
    )
    {
        Button(modifier = Modifier.padding(start = 15.dp, top = 50.dp), onClick = {navController.navigate(Screens.OWNER_FILL_PROPERTY_DATA_SCREEN)}) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Voltar"
            )
        }

        LazyColumn(
            modifier = modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Top,
            horizontalAlignment = Alignment.CenterHorizontally
        )
        {
            item{
                Text("Pré-visualização do anúncio")
            }

            item{
                Box(
                    modifier = Modifier
                        .padding(top = 30.dp)
                        .width(350.dp)
                        .height(400.dp)
                        .background(Color.Gray)
                )
            }

            item{
                Text(modifier = Modifier.padding(top = 30.dp), textAlign = TextAlign.Center, text = "Gostaria de criar um anúncio para o imóvel registrado?")
            }

            item{
                Row(
                    modifier = Modifier.padding(top = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(
                        space = 10.dp,
                        alignment = Alignment.CenterHorizontally
                    )

                )
                {
                    Button(modifier = Modifier.padding(top = 30.dp), onClick = {navController.navigate(Screens.OWNER_MAIN_SCREEN)})
                    {
                        Text("Sim")
                    }
                    Button(modifier = Modifier.padding(top = 30.dp), onClick = {navController.navigate(Screens.OWNER_MAIN_SCREEN)})
                    {
                        Text("Não")
                    }
                }
            }
        }
    }


}

@Preview(showBackground = true)
@Composable
fun OwnerPreViewListingScreenPreview() {
    RoomMateHubTheme {
        Surface {
            val navController = rememberNavController()
            OwnerPreViewListingScreen(navController = navController)
        }
    }
}
