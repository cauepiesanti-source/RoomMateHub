package com.example.roommatehub.utils.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.roommatehub.utils.BIRTH_DATE_LENGTH
import com.example.roommatehub.utils.CPF_LENGTH
import com.example.roommatehub.utils.MAX_LAST_NAME_LENGTH
import com.example.roommatehub.utils.MAX_NAME_LENGTH
import com.example.roommatehub.utils.MAX_USERNAME_LENGTH
import com.example.roommatehub.utils.opcoes_contato
import com.example.roommatehub.utils.opcoes_sexo
import com.example.roommatehub.utils.personalDataLabels



typealias Set_exp_cont = (Boolean) -> Unit
typealias Set_exp_sex = (Boolean) -> Unit
typealias Set_sel_cont = (String) -> Unit
typealias Set_sel_sex = (String) -> Unit
typealias Set_pers_data_val = (index: Int, value: String) -> Unit

fun formatCpf(cpf: String): String{
    // Formatar o cpf

    val recv_digits = cpf.filter {it.isDigit()}

    val builder = StringBuilder()

    recv_digits.forEachIndexed { index, char ->
        builder.append(char)

        if(index == 2 || index == 5)
        {
            if(recv_digits.length > index + 1)
            {
                builder.append('.')
            }
        }
        else if(index == 8)
        {
            if(recv_digits.length > index + 1)
            {
                builder.append('-')
            }
        }
    }

    return builder.toString()
}

fun formatBirthDate(bd: String): String{

    val recv_digits = bd.filter {it.isDigit()}

    val builder = StringBuilder()

    recv_digits.forEachIndexed { index, char ->
        builder.append(char)

        if(index == 1 || index == 3)
        {
            if(recv_digits.length > index + 1)
            {
                builder.append('/')
            }
        }
    }

    return builder.toString()
}

fun formatPhoneNum(pn: String): String{

    val recv_digits = pn.filter {it.isDigit()}

    val builder = StringBuilder()

    val digits_filtered = recv_digits.substring(0, Math.min(recv_digits.length, 11))

    for (i in digits_filtered.indices)
    {
        val char = digits_filtered[i]

        if(i == 0)
        {
            builder.append('(')
        }

        builder.append(char)

        when(i)
        {
            1 -> {
                if (digits_filtered.length > i + 1)
                {
                    builder.append(") ")
                }
                else
                {
                    builder.append(')')
                }
            }

            7 -> {
                if(digits_filtered.length == 11 && digits_filtered.length > i + 1)
                {
                    builder.append('-')
                }
            }

            6 -> {
                if(digits_filtered.length <= 10 && digits_filtered.length > i + 1)
                {
                    builder.append('-')
                }
            }
        }
    }

    return builder.toString()
}

fun formatNum(str: String): String{
    return str.filter{it.isDigit()}
}

fun LazyListScope.fillPersonalData(
    navController: NavController, //Colocar parâmetros opcionais de acesso ao BD
    exp_cont: Boolean,
//    exp_sex: Boolean,
    sel_cont: String,
//    sel_sex: String,
    pers_data_val: List<MutableState<String>>,
    set_exp_cont: Set_exp_cont,
//    set_exp_sex: Set_exp_sex,
    set_sel_cont: Set_sel_cont,
//    set_sel_sex: Set_sel_sex,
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

        CPF xxx.xxx.xxx-16
        RG  pelo menos 1 ponto
        Data de nascimento: xx/xx/xxxx
        Email: expressão regular
        Telefone (DDD) + 9 (opcional) xxxx-xxxx

     */

    item{
        Text(text = "Informações Pessoais")
    }
    items(personalDataLabels.size) { i ->
        val label = personalDataLabels[i]

        // 1. Renderiza o TextField para todos os rótulos, exceto "Email" e "Telefone"

        // Fazer um WHEN para os campos CPF, RG e Data de Nascimento
        // Fazer contagem dos caracteres de Nome e Sobrenome
        if (label != "Email" && label != "Telefone") { // Ajuste conforme a lista original, ou seja, todos antes de "Email"
            TextField(

                // Para CPF, DATA DE NASC --> mostrar a formatação
                value = pers_data_val[i].value,
//                    when(label)
//                    {
//                        "CPF" -> formatCpf(pers_data_val[i].value)
//                        "Data de Nascimento" -> formatBirthDate(pers_data_val[i].value)
//                        // Nome e Sobrenome
//                        else -> pers_data_val[i].value
//                    },
                onValueChange = { newValue ->
//                    pers_data_val[i].value = newValue
//                    set_pers_data_val(i,pers_data_val[i].value)
                        set_pers_data_val(i, newValue)
//                    newValue ->


//                    when(label)
                },
//                    {
//                        "Nome" -> if(newValue.length <= MAX_NAME_LENGTH)
//                        {
//                            pers_data_val[i].value = newValue
//                            set_pers_data_val(i,pers_data_val[i].value)
//                        }
//                        "Sobrenome" -> if(newValue.length <= MAX_LAST_NAME_LENGTH)
//                        {
//                            pers_data_val[i].value = newValue
//                            set_pers_data_val(i,pers_data_val[i].value)
//                        }
//                        "CPF" -> if(newValue.length <= CPF_LENGTH)
//                        {
//                            pers_data_val[i].value = formatNum(newValue)
//                            set_pers_data_val(i,pers_data_val[i].value)
//
//                            // Terminar a formatação dos campos numéricos
//                            //new_cursor_pos = formatCpf( pers_data_val[i].value).length
//
//                        }
//                        "Data de Nascimento" -> if(newValue.length <= BIRTH_DATE_LENGTH)
//                        {
//                            pers_data_val[i].value = formatNum(newValue)
//                            set_pers_data_val(i,pers_data_val[i].value)
//                        }
//
//                    }
//
//                },
                label = { Text(label) },
                modifier = Modifier
                    .fillMaxWidth()
//                            .padding(vertical = 4.dp)
            )

//            Row(
//                modifier = Modifier.fillMaxWidth(),
//                horizontalArrangement = Arrangement.End
//            )
//            {
//                when(label)
//                {
//
//                    "Nome" -> Text(
//                        text = "${pers_data_val[i].value.length}/$MAX_NAME_LENGTH",
//                        style = MaterialTheme.typography.bodySmall,
//                        color = if(pers_data_val[i].value.length == MAX_NAME_LENGTH) Color.Red else Color.Gray,
//                        fontWeight = if(pers_data_val[i].value.length == MAX_NAME_LENGTH) FontWeight.Bold else FontWeight.SemiBold,
//                        modifier = Modifier.padding(end = 70.dp)
//                    )
//                    "Sobrenome" -> Text(
//                        text = "${pers_data_val[i].value.length}/$MAX_LAST_NAME_LENGTH",
//                        style = MaterialTheme.typography.bodySmall,
//                        color = if(pers_data_val[i].value.length == MAX_LAST_NAME_LENGTH) Color.Red else Color.Gray,
//                        fontWeight = if(pers_data_val[i].value.length == MAX_LAST_NAME_LENGTH) FontWeight.Bold else FontWeight.SemiBold,
//                        modifier = Modifier.padding(end = 70.dp)
//                    )
//
//                }
//            }


        }

        // 2. Insere o DropdownMenu logo após "Data de Nascimento"
//        if (label == "Data de Nascimento") {
//            Spacer(modifier = Modifier.height(12.dp))
//            Box(modifier = Modifier
//                .fillMaxWidth()
////                        .padding(vertical = 4.dp)
//            ) {
//                // TextButton que ocupa toda a largura
//                TextButton(
//                    onClick = { set_exp_sex(true) },
//                    modifier = Modifier
//                        .fillMaxWidth()
//                        .border(
//                            width = 1.dp,
//                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
//                            shape = MaterialTheme.shapes.small
//                        )
//                ) {
//                    Row(
//                        modifier = Modifier.fillMaxWidth(),
//                        horizontalArrangement = Arrangement.SpaceBetween
//                    ) {
//                        Text(
//                            text = if (sel_sex.isEmpty()) "Sexo" else sel_sex,
//                            color = if (sel_sex.isEmpty()) MaterialTheme.colorScheme.onSurface.copy(
//                                alpha = 0.5f
//                            )
//                            else MaterialTheme.colorScheme.onSurface
//                        )
//                        Icon(
//                            imageVector = Icons.Default.ArrowDropDown,
//                            contentDescription = "Abrir opções"
//                        )
//                    }
//                }
//
//                // Dropdown Menu
//                DropdownMenu(
//                    expanded = exp_sex,
//                    onDismissRequest = { set_exp_sex(false) },
//                    modifier = Modifier.fillMaxWidth()
//                ) {
//                    opcoes_sexo.forEach { opcao ->
//                        DropdownMenuItem(
//                            text = { Text(opcao) },
//                            onClick = {
//                                set_sel_sex(opcao)
//                                set_exp_sex(false)
//                            }
//                        )
//                    }
//                }
//            }
//        }

        // 3. Renderiza os TextFields restantes, "Email" e "Telefone"


        // Fazer conferência do email e validação do telefone
        // Fazer contagem dos caracteres de email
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
//                set_exp_sex(false)
                set_sel_cont("")
//                set_sel_sex("")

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
