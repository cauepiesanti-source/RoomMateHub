package com.example.roommatehub.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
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
import com.example.roommatehub.utils.Screens


@Composable
fun EntryScreen( navController: NavController, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    )
    {
        Text(
            text = "RoomMateHub",
            modifier = Modifier.padding(top = 50.dp)
        )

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
                modifier = Modifier.fillMaxWidth(.5f)
                    .height(70.dp),
                onClick = {navController.navigate(Screens.LOGIN_SCREEN)}) {
                Text("Entrar")
            }
            Button(
                modifier = Modifier.fillMaxWidth(.5f)
                    .height(70.dp)
                ,
                onClick = {navController.navigate(Screens.CHOOSE_ACCOUNT_TYPE_SCREEN)}) {
                Text("Cadastrar")
            }
        }
    }

}

@Preview(showBackground = true)
@Composable
fun EntryScreenPreview() {
    RoomMateHubTheme {
        Surface {
            val navController = rememberNavController()
            EntryScreen(navController = navController)
        }
    }
}
