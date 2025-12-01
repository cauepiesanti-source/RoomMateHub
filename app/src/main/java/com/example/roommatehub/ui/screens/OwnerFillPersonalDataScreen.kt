@file:JvmName("OwnerFillPersonalDataScreenKt")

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
import androidx.compose.foundation.lazy.LazyListScope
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
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Fill
import com.example.roommatehub.utils.*
import com.example.roommatehub.utils.components.*

@Composable
// Editar o construtor para receber uma rota e agir de acordo
fun OwnerFillPersonalDataScreen( navController: NavController, modifier: Modifier = Modifier) {
    var exp_cont by remember { mutableStateOf(false) }
    var exp_sex by remember { mutableStateOf(false) }
    var sel_cont by remember { mutableStateOf("") }
    var sel_sex by remember { mutableStateOf("") }
    val pers_data_val = remember { personalDataLabels.map { mutableStateOf("") } }

    val set_exp_cont: Set_exp_cont = { newExpCont ->
        exp_cont = newExpCont
    }
    val set_exp_sex: Set_exp_sex = { newExpSex ->
        exp_sex = newExpSex
    }
    val set_sel_cont: Set_sel_cont = { newCont ->
        sel_cont = newCont
    }
    val set_sel_sex: Set_sel_sex = { newSex ->
        sel_sex = newSex
    }
    val set_pers_data_val : Set_pers_data_val = { index, newValue ->
        pers_data_val[index].value = newValue
    }

    Column(
        modifier = modifier.fillMaxSize()
    )
    {
        Button(modifier = Modifier.padding(start = 15.dp, top = 30.dp), onClick = {navController.navigate(Screens.CHOOSE_ACCOUNT_TYPE_SCREEN)}) {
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
        )
        {
           fillPersonalData(
               navController = navController,
               exp_cont = exp_cont,
               exp_sex = exp_sex,
               sel_cont = sel_cont,
               sel_sex = sel_sex,
               pers_data_val = pers_data_val,
               set_exp_cont = set_exp_cont,
               set_exp_sex = set_exp_sex,
               set_sel_cont = set_sel_cont,
               set_sel_sex = set_sel_sex,
               set_pers_data_val = set_pers_data_val
           )
            item {
                Button(
                    onClick = { navController.navigate(Screens.OWNER_CREATE_ACCOUNT_SCREEN) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Seguinte")
                }
            }


        }
    }
}

@Preview(showBackground = true)
@Composable
fun OwnerFillPersonalDataScreenPreview() {
    RoomMateHubTheme {
        Surface {
            val navController = rememberNavController()
            OwnerFillPersonalDataScreen(navController = navController)
        }
    }
}
