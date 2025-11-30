@file:JvmName("OwnerEditPersonalDataScreenKt")

package com.example.roommatehub.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import com.example.roommatehub.utils.Screens
import com.example.roommatehub.


@Composable

// Editar o construtor para receber uma rota e agir de acordo
fun OwnerEditPersonalDataScreen( navController: NavController, modifier: Modifier = Modifier) {

    var expanded_contato by remember { mutableStateOf(false) }
    var expanded_sexo by remember { mutableStateOf(false) }
    val opcoes_contato = listOf("Email", "Telefone", "WhatsApp")
    val opcoes_sexo = listOf("Masculino", "Feminino", "Outro")
    var selecionado_contato by remember { mutableStateOf("") }
    var selecionado_sexo by remember { mutableStateOf("") }

    val personalDataLabels = listOf(
        "Nome",
        "Sobrenome",
        "CPF",
        "RG",
        "Data de Nascimento",
        "Email",
        "Telefone"
    )

    val propertyDataLabels = listOf(
        "Nome do Edifício",
        "CEP",
        "Estado",
        "Cidade",
        "Bairro",
        "Rua",
        "Número",
        "Complemento",
        "Metragem",
        "Valor do aluguel",
        "Valor do condomínio",
        "Valor do IPTU",
        "Idade do imóvel",
        "Vagas de garagem",
        "Número de quartos",
        "Número de banheiros"
    )

    //Campos selecionáveis: Sexo, Vagas de garagem, Número de quartos, Número de banheiros,
    //Idade do prédio

    // Lista de estados para cada campo
    val personalDataValues = remember { personalDataLabels.map { mutableStateOf("") } }
    val propertyDataValues = remember { propertyDataLabels.map { mutableStateOf("") } }
    var descricao by remember { mutableStateOf("") }


    Column(
        modifier = modifier.fillMaxSize()
    )
    {
        Button(modifier = Modifier.padding(start = 15.dp, top = 30.dp), onClick = {navController.navigate(Screens.OWNER_MAIN_SCREEN)}) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Voltar"
            )
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),// espaçamento entre itens
            horizontalAlignment = Alignment.CenterHorizontally
        ) {




            item {
                Button(
                    onClick = {
                        //Fazer lógica de salvamento e atualização dos dados

                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Confirmar Alterações")
                }
                Button(
                    onClick = {
                        //Fazer lógica para limpar todos os campos
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Red

                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Limpar")
                }
            }


        }
    }
}

@Preview(showBackground = true)
@Composable
fun OwnerEditPersonalDataScreenPreview() {
    RoomMateHubTheme {
        Surface {
            val navController = rememberNavController()
            OwnerEditPersonalDataScreen(navController = navController)
        }
    }
}
