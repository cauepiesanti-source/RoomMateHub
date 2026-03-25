package com.example.roommatehub.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.NavController
import androidx.compose.material3.Button
import androidx.compose.material3.Text

@Composable
fun GetCEPScreen( navController: NavController, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ){
        Row(
            modifier=modifier.fillMaxWidth()
        )
        {
            Button(
                onClick = {}
            )
            {
                Text("Buscar CEP")
            }
        }
        //=======FAZER UMA COLUNA COM VÁRIAS LINHAS USANDO LOOP====//
        //CADA LINHA SERÁ UM CAMPO DO ENDEREÇO (Estado, Cidade, Bairro, Rua, Número)
        Column(
            modifier = modifier.fillMaxSize()
        )
        {
            Row(
                modifier = modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            )
            {
                
            }
        }
    }


}