package com.example.roommatehub.utils.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.MutableState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.roommatehub.utils.opcoes_contato
import com.example.roommatehub.utils.opcoes_sexo
import com.example.roommatehub.utils.personalDataLabels



typealias Set_exp_cont = (Boolean) -> Unit
typealias Set_exp_sex = (Boolean) -> Unit
typealias Set_sel_cont = (String) -> Unit
typealias Set_sel_sex = (String) -> Unit
typealias Set_pers_data_val = (index: Int, value: String) -> Unit

fun LazyListScope.fillPersonalData(
    navController: NavController, //Colocar parâmetros opcionais de acesso ao BD
    exp_cont: Boolean,
    exp_sex: Boolean,
    sel_cont: String,
    sel_sex: String,
    pers_data_val: List<MutableState<String>>,
    set_exp_cont: Set_exp_cont,
    set_exp_sex: Set_exp_sex,
    set_sel_cont: Set_sel_cont,
    set_sel_sex: Set_sel_sex,
    set_pers_data_val: Set_pers_data_val

)
{

    /*
        Adicionar Text de contagem de caracteres em: Nome, Sobrenome e email
        Adicionar text vazio aos demais (inclusive nos dropmenus) para indicar possível falha na confirmação
        Passar por todos os "estados" de verificação (de cada campo) no botão de coonfirmação
        Limpar os "estados" de verificação após clicar em um dos botões (seguinte ou limpar)
        Usar o próprio pers_data_val[i].value.size para verificar o tamanho
        Usar expressões regulares para CPF, RG, Data de nascimento, email e Telefone?
        Ou formatar em tempo real (CPF,RG,Data de nascimento, telefone) e só verifica o tamanho?

     */

    item{
        Text(text = "Informações Pessoais")
    }
    items(personalDataLabels.size) { i ->
        val label = personalDataLabels[i]

        // 1. Renderiza o TextField para todos os rótulos, exceto "Email" e "Telefone"
        if (label != "Email" && label != "Telefone") { // Ajuste conforme a lista original, ou seja, todos antes de "Email"
            TextField(
                value = pers_data_val[i].value,
                onValueChange = { newValue ->
                    set_pers_data_val(i,newValue)
                },
                label = { Text(label) },
                modifier = Modifier
                    .fillMaxWidth()
//                            .padding(vertical = 4.dp)
            )
        }

        // 2. Insere o DropdownMenu logo após "Data de Nascimento"
        if (label == "Data de Nascimento") {
            Spacer(modifier = Modifier.height(12.dp))
            Box(modifier = Modifier
                .fillMaxWidth()
//                        .padding(vertical = 4.dp)
            ) {
                // TextButton que ocupa toda a largura
                TextButton(
                    onClick = { set_exp_sex(true) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                            shape = MaterialTheme.shapes.small
                        )
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (sel_sex.isEmpty()) "Sexo" else sel_sex,
                            color = if (sel_sex.isEmpty()) MaterialTheme.colorScheme.onSurface.copy(
                                alpha = 0.5f
                            )
                            else MaterialTheme.colorScheme.onSurface
                        )
                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = "Abrir opções"
                        )
                    }
                }

                // Dropdown Menu
                DropdownMenu(
                    expanded = exp_sex,
                    onDismissRequest = { set_exp_sex(false) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    opcoes_sexo.forEach { opcao ->
                        DropdownMenuItem(
                            text = { Text(opcao) },
                            onClick = {
                                set_sel_sex(opcao)
                                set_exp_sex(false)
                            }
                        )
                    }
                }
            }
        }

        // 3. Renderiza os TextFields restantes, "Email" e "Telefone"
        if (label == "Email" || label == "Telefone") {
            TextField(
                value = pers_data_val[i].value,
                onValueChange = { newValue -> set_pers_data_val(i,newValue) },
                label = { Text(label) },
                modifier = Modifier
                    .fillMaxWidth()
//                            .padding(vertical = 4.dp)
            )
        }
    }
    item{
        Box(modifier = Modifier.fillMaxWidth()) {
            // TextButton que ocupa toda a largura
            TextButton(
                onClick = { set_exp_cont(true) },
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                        shape = MaterialTheme.shapes.small
                    )
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (sel_cont.isEmpty()) "Como quer ser contatado?" else sel_cont,
                        color = if (sel_cont.isEmpty()) MaterialTheme.colorScheme.onSurface.copy(
                            alpha = 0.5f
                        )
                        else MaterialTheme.colorScheme.onSurface
                    )
                    Icon(
                        imageVector = Icons.Default.ArrowDropDown,
                        contentDescription = "Abrir opções"
                    )
                }
            }

            // Dropdown Menu
            DropdownMenu(
                expanded = exp_cont,
                onDismissRequest = { set_exp_cont(false) },
                modifier = Modifier.fillMaxWidth()
            ) {
                opcoes_contato.forEach { opcao ->
                    DropdownMenuItem(
                        text = { Text(opcao) },
                        onClick = {
                            set_sel_cont(opcao)
                            set_exp_cont(false)
                        }
                    )
                }
            }

        }
    }
    item{
        Button(
            onClick = {

                for (i in 0 until pers_data_val.size)
                {
                    set_pers_data_val(i, "")
                }
                set_exp_cont(false)
                set_exp_sex(false)
                set_sel_cont("")
                set_sel_sex("")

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
