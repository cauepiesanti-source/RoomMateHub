@file:JvmName("OwnerEditPersonalDataScreenKt")

package com.example.roommatehub.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import com.example.roommatehub.utils.Screens
import com.example.roommatehub.utils.*
import com.example.roommatehub.utils.components.*



// Editar o construtor para receber uma rota e agir de acordo
@Composable
fun OwnerEditPersonalDataScreen(
    navController: NavController,
    modifier: Modifier = Modifier,
    biometricOption: @Composable () -> Unit = {}
) {

    var exp_cont by remember { mutableStateOf(false) }
//    var exp_sex by remember { mutableStateOf(false) }
    var sel_cont by remember { mutableStateOf("") }
//    var sel_sex by remember { mutableStateOf("") }


    // Lista de estados para cada campo
    val pers_data_val = remember { personalDataLabels.map { mutableStateOf("") } }

    //Implementação das funções

    val set_exp_cont: Set_exp_cont = { newExpCont ->
        exp_cont = newExpCont
    }
//    val set_exp_sex: Set_exp_sex = { newExpSex ->
//        exp_sex = newExpSex
//    }
    val set_sel_cont: Set_sel_cont = { newCont ->
        sel_cont = newCont
    }
//    val set_sel_sex: Set_sel_sex = { newSex ->
//        sel_sex = newSex
//    }
    val set_pers_data_val : Set_pers_data_val = { index, newValue ->
        pers_data_val[index].value = newValue
    }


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

            fillPersonalData(
                navController = navController,
                exp_cont = exp_cont,
//                exp_sex = exp_sex,
                sel_cont = sel_cont,
//                sel_sex = sel_sex,
                pers_data_val = pers_data_val,
                set_exp_cont = set_exp_cont,
//                set_exp_sex = set_exp_sex,
                set_sel_cont = set_sel_cont,
//                set_sel_sex = set_sel_sex,
                set_pers_data_val = set_pers_data_val
            )
            item(key = "biometric_preference") {
                biometricOption()
            }
            item {
                Button(
                    onClick = {

                        //Fazer lógica de salvamento e atualização dos dados
                        val status = true

                        if (status){
                            navController.navigate(Screens.OWNER_MAIN_SCREEN)
                        }
                        else
                        {
                            // Fazer algo para indicar que não deu certo
                        }

                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Confirmar Alterações")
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
