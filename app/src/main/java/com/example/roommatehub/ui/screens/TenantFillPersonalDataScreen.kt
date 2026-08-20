package com.example.roommatehub.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import com.example.roommatehub.utils.Screens
import com.example.roommatehub.utils.components.Set_exp_sex
import com.example.roommatehub.utils.components.Set_pers_data_val
import com.example.roommatehub.utils.components.Set_sel_sex
import com.example.roommatehub.utils.components.AccountCreationConfirmationDialog


private val personalDataLabels = listOf(
    "Nome",
    "Sobrenome",
    "CPF",
    "RG",
    "Data de Nascimento",
    "Telefone",
    "Nacionalidade",
    "Profisssão",
    "Formação",
    "CEP",
    "Estado",
    "Cidade",
    "Email",
    "Nome de usuário",
    "Senha",
    "Confirmar senha"
)

private val preferenceLabels = listOf(
    "Sexo", "Estado civil", "Filho(s)?",
    "Pet(s)?", "Fumante", "Possui veículo?"
)

data class DropdownData(
    val id: String, // Identificador único para o dropdown
    val label: String,
    val options: List<String>,
    var selectedOption: String = "", // Opcional: valor inicial pode ser "" ou a primeira opção
    var isExpanded: Boolean = false
)

@Composable
fun CepInputField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    onSearchClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp) // Espaço entre o campo e o botão
    ) {
        // Campo de Texto (ocupa a maior parte da largura)
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                errorContainerColor = MaterialTheme.colorScheme.surfaceVariant
            ),
            modifier = Modifier.weight(1f) // Ocupa todo o espaço restante
        )

        // Botão
        Button(
            onClick = onSearchClick,
            // O botão deve ter uma largura fixa ou baseada em conteúdo,
            // mas precisa caber na linha.
            modifier = Modifier
                .alignByBaseline() // Alinha o botão com o campo de texto
                .padding(top = 8.dp) // Ajuste para melhor alinhamento visual
        ) {
            Text("Buscar")
        }
    }
}

typealias Set_exp_civil_state = (Boolean) -> Unit
typealias Set_exp_children = (Boolean) -> Unit
typealias Set_exp_pets = (Boolean) -> Unit
typealias Set_exp_smoker = (Boolean) -> Unit
typealias Set_exp_vehicle = (Boolean) -> Unit

typealias Set_sel_civil_state = (String) -> Unit
typealias Set_sel_children = (String) -> Unit
typealias Set_sel_pets = (String) -> Unit
typealias Set_sel_smoker = (String) -> Unit
typealias Set_sel_vehicle = (String) -> Unit

typealias Set_description = (String) -> Unit

data class Sel_exp_opt(
    val sel: MutableState<String>,
    val exp: MutableState<Boolean>,
    val opt: List<String>
)

fun LazyListScope.TenantFillPersonalData(
    sel_exp_list: List<Sel_exp_opt>,
    pers_data_val: List<MutableState<String>>,
    description: MutableState<String>,
    set_exp_sex: Set_exp_sex,
    set_exp_civil_state: Set_exp_civil_state,
    set_exp_children: Set_exp_children,
    set_exp_pets: Set_exp_pets,
    set_exp_smoker: Set_exp_smoker,
    set_exp_vehicle: Set_exp_vehicle,
    set_sel_sex: Set_sel_sex,
    set_sel_civil_state: Set_sel_civil_state,
    set_sel_children: Set_sel_children,
    set_sel_pets: Set_sel_pets,
    set_sel_smoker: Set_sel_smoker,
    set_sel_vehicle: Set_sel_vehicle,
    set_pers_data_val: Set_pers_data_val,
    set_description: Set_description


    )
{
    val passwordIndex = personalDataLabels.indexOf("Senha")
    val confirmPasswordIndex = personalDataLabels.indexOf("Confirmar senha")

    val passwordsDoNotMatch =
        pers_data_val[confirmPasswordIndex].value.isNotEmpty() &&
                pers_data_val[passwordIndex].value != pers_data_val[confirmPasswordIndex].value

    item{
        Text(text = "Informações Pessoais")
    }
    items(personalDataLabels.size) { i ->
        if(personalDataLabels[i] == "CEP") {
            // Renderiza o componente CEP especial
            CepInputField(
                label = personalDataLabels[i],
                value = pers_data_val[i].value,
                onValueChange = { newValue ->

                   set_pers_data_val(i, newValue)
                },
                onSearchClick = {
                    // TODO: Chamar a função de buscar CEP, por exemplo:
                    // searchCep(context, valueState.value)
                    // Ou, se for buscar via GPS, você chamaria a função que fizemos antes:
                    // getCurrentLocationAndAddress(context, onSuccess = {...}, onFailure = {...})

                    // Exemplo de ação ao clicar:
                    println("Buscar CEP clicado para o CEP: ${pers_data_val[i].value}")

                    // Se o CEP for preenchido com o endereço
                    set_pers_data_val(i, "99999-999")
//                    personalDataValues[i].value = "99999-999" // Exemplo
                },
                modifier = Modifier.padding(vertical = 4.dp)
            )

        }
        else {
            if (personalDataLabels[i] == "Confirmar senha") {
                OutlinedTextField(
                    value = pers_data_val[i].value,
                    onValueChange = { newValue ->
                        set_pers_data_val(i, newValue)
                    },
                    label = { Text("Confirmar senha") },
                    isError = passwordsDoNotMatch,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        errorContainerColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                    supportingText = {
                        if (passwordsDoNotMatch) {
                            Text(
                                text = "Senhas não coincidem",
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                )
            } else {
                OutlinedTextField(
                    value = pers_data_val[i].value,
                    onValueChange = { newValue ->
                        set_pers_data_val(i, newValue)
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        errorContainerColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                    label = { Text(personalDataLabels[i]) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                )
            }
        }
    }
    item{
        Text(text = "Preferências")
    }

    // Renderiza os Dropdowns dinamicamente
    itemsIndexed(sel_exp_list) { index, item ->
        Box(modifier = Modifier.fillMaxWidth()) {
            TextButton(
                onClick = {
                    when (index) {
                        0 -> set_exp_sex(true)
                        1 -> set_exp_civil_state(true)
                        2 -> set_exp_children(true)
                        3 -> set_exp_pets(true)
                        4 -> set_exp_smoker(true)
                        5 -> set_exp_vehicle(true)
                    }
                },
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
                        text = item.sel.value.ifEmpty { preferenceLabels[index] },
                        color = if (item.sel.value.isEmpty()) {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                    Icon(
                        imageVector = Icons.Default.ArrowDropDown,
                        contentDescription = "Abrir opções de ${preferenceLabels[index]}"
                    )
                }
            }

            DropdownMenu(
                expanded = item.exp.value,
                onDismissRequest = {
                    when (index) {
                        0 -> set_exp_sex(false)
                        1 -> set_exp_civil_state(false)
                        2 -> set_exp_children(false)
                        3 -> set_exp_pets(false)
                        4 -> set_exp_smoker(false)
                        5 -> set_exp_vehicle(false)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                item.opt.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option) },
                        onClick = {
                            when (index) {
                                0 -> { set_sel_sex(option); set_exp_sex(false) }
                                1 -> { set_sel_civil_state(option); set_exp_civil_state(false) }
                                2 -> { set_sel_children(option); set_exp_children(false) }
                                3 -> { set_sel_pets(option); set_exp_pets(false) }
                                4 -> { set_sel_smoker(option); set_exp_smoker(false) }
                                5 -> { set_sel_vehicle(option); set_exp_vehicle(false) }
                            }
                        }
                    )
                }
            }
        }
    }

    item{
        Text(text = "Descrição Pessoal")
    }
    item{
        OutlinedTextField(
            value = description.value,
            onValueChange = { newDescription ->
                set_description(newDescription)
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                errorContainerColor = MaterialTheme.colorScheme.surfaceVariant
            ),
            label = { Text("Descrição") },
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
        )
    }
}


@Composable
fun TenantFillPersonalDataScreen( navController: NavController, modifier: Modifier = Modifier) {

    val dropdownItemsState = remember {
        mutableStateListOf(
            DropdownData(id = "sex", label = "Sexo", options = listOf("Masculino", "Feminino", "Outro")),
            DropdownData(id = "civil state", label = "Estado Civil", options = listOf("Solteiro (a)", "Casado (a)", "Divorciado (a)", "Viúvo (a)")),
            DropdownData(id = "child", label = "Filho(s)?", options = listOf("Não", "1", "2", "Mais de 2")),
            DropdownData(id = "pets", label = "Pet(s)?", options = listOf("Não", "1", "2", "Mais de 2")),
            DropdownData(id = "smoker", label = "Fumante", options = listOf("Não", "Sim")),
            DropdownData(id = "vehicle", label = "Possui Veículo?", options = listOf("Não", "Sim")),
            // Adicione mais DropdownData conforme necessário
        )
    }

    //Campos selecionáveis: Sexo, Vagas de garagem, Número de quartos, Número de banheiros,
    //Idade do prédio

    // Lista de estados para cada campo
    val personalDataValues = remember { personalDataLabels.map { mutableStateOf("") } }
    val descricao = remember { mutableStateOf("") }
    var showCreateAccountDialog by remember { mutableStateOf(false) }
    var showPasswordMismatchDialog by remember { mutableStateOf(false) }

    val passwordIndex = personalDataLabels.indexOf("Senha")
    val confirmPasswordIndex = personalDataLabels.indexOf("Confirmar senha")

    val passwordsDoNotMatch =
        personalDataValues[passwordIndex].value !=
                personalDataValues[confirmPasswordIndex].value

    val sel_exp_list : List<Sel_exp_opt> = listOf(
        Sel_exp_opt(
            sel = remember { mutableStateOf("") },
            exp = remember {mutableStateOf(false)},
            opt = listOf("Masculino", "Feminino", "Outro")
        ),
        Sel_exp_opt(
            sel = remember { mutableStateOf("") },
            exp = remember {mutableStateOf(false)},
            opt = listOf("Solteiro (a)", "Casado (a)", "Divorciado (a)", "Viúvo (a)")
        ),
        Sel_exp_opt(
            sel = remember { mutableStateOf("") },
            exp = remember {mutableStateOf(false)},
            opt = listOf("Não", "1", "2", "Mais de 2")
        ),
        Sel_exp_opt(
            sel = remember { mutableStateOf("") },
            exp = remember {mutableStateOf(false)},
            opt = listOf("Não", "1", "2", "Mais de 2")
        ),
        Sel_exp_opt(
            sel = remember { mutableStateOf("") },
            exp = remember {mutableStateOf(false)},
            opt =  listOf("Não", "Sim")
        ),
        Sel_exp_opt(
            sel = remember { mutableStateOf("") },
            exp = remember {mutableStateOf(false)},
            opt =  listOf("Não", "Sim")
        )
    )

    val clearForm = {
        personalDataValues.forEach { it.value = "" }

        sel_exp_list.forEach { preference ->
            preference.sel.value = ""
            preference.exp.value = false
        }

        descricao.value = ""
    }

    val set_exp_sex: Set_exp_sex = { state ->
        sel_exp_list[0].exp.value = state
    }
    val set_exp_civil_state: Set_exp_civil_state= { state ->
        sel_exp_list[1].exp.value = state
    }
    val set_exp_children: Set_exp_children= { state ->
        sel_exp_list[2].exp.value = state
    }
    val set_exp_pets: Set_exp_pets= { state ->
        sel_exp_list[3].exp.value = state
    }
    val set_exp_smoker: Set_exp_smoker= { state ->
        sel_exp_list[4].exp.value = state
    }
    val set_exp_vehicle: Set_exp_vehicle= { state ->
        sel_exp_list[5].exp.value = state
    }
    val set_sel_sex: Set_sel_sex = { newValue ->
        sel_exp_list[0].sel.value = newValue
    }
    val set_sel_civil_state: Set_sel_civil_state = { newValue ->
        sel_exp_list[1].sel.value = newValue
    }
    val set_sel_children: Set_sel_children = { newValue ->
        sel_exp_list[2].sel.value = newValue
    }
    val set_sel_pets: Set_sel_pets = { newValue ->
        sel_exp_list[3].sel.value = newValue
    }
    val set_sel_smoker: Set_sel_smoker = { newValue ->
        sel_exp_list[4].sel.value = newValue
    }
    val set_sel_vehicle: Set_sel_vehicle = { newValue ->
        sel_exp_list[5].sel.value = newValue
    }
    val set_pers_data_val: Set_pers_data_val = { index, newValue ->
        personalDataValues[index].value = newValue
    }
    val set_description: Set_description = { newDesc ->
        descricao.value = newDesc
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
        ) {
            TenantFillPersonalData(

                sel_exp_list = sel_exp_list,
                pers_data_val = personalDataValues,
                description = descricao,
                set_exp_sex = set_exp_sex,
                set_exp_civil_state = set_exp_civil_state,
                set_exp_children = set_exp_children,
                set_exp_pets = set_exp_pets,
                set_exp_smoker = set_exp_smoker,
                set_exp_vehicle = set_exp_vehicle,
                set_sel_sex = set_sel_sex,
                set_sel_civil_state = set_sel_civil_state,
                set_sel_children = set_sel_children,
                set_sel_pets = set_sel_pets,
                set_sel_smoker = set_sel_smoker,
                set_sel_vehicle = set_sel_vehicle,
                set_pers_data_val = set_pers_data_val,
                set_description = set_description
            )

            item {
                Button(
                    onClick = clearForm,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Red

                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Limpar")
                }
            }

            item {
                Button(
                    onClick = {
                        if (passwordsDoNotMatch) {
                            showPasswordMismatchDialog = true
                        } else {
                            showCreateAccountDialog = true
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Criar Conta")
                }
            }

        }

        if (showCreateAccountDialog) {
            AccountCreationConfirmationDialog(
                email = personalDataValues[personalDataLabels.indexOf("Email")].value,
                password = personalDataValues[personalDataLabels.indexOf("Senha")].value,
                onDismiss = {
                    showCreateAccountDialog = false
                },
                onConfirm = {
                    showCreateAccountDialog = false
                    navController.navigate(Screens.LOGIN_SCREEN)
                }
            )
        }

        if (showPasswordMismatchDialog) {
            AlertDialog(
                onDismissRequest = {
                    showPasswordMismatchDialog = false
                },
                title = {
                    Text("Não foi possível criar a conta")
                },
                text = {
                    Text("Senhas não coincidem")
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showPasswordMismatchDialog = false
                        }
                    ) {
                        Text("Entendi")
                    }
                }
            )
        }

    }
}

@Composable
fun ReusableDropdownMenu(
    dropdownData: DropdownData,
    onOptionSelected: (selected: String) -> Unit,
    onExpandedChange: (isExpanded: Boolean) -> Unit // Callback para atualizar o estado de expansão
) {
    Box(modifier = Modifier.fillMaxWidth()) {
        TextButton(
            onClick = { onExpandedChange(!dropdownData.isExpanded) }, // Inverte o estado atual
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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (dropdownData.selectedOption.isEmpty()) dropdownData.label else dropdownData.selectedOption,
                    color = if (dropdownData.selectedOption.isEmpty()) MaterialTheme.colorScheme.onSurface.copy(
                        alpha = 0.5f
                    )
                    else MaterialTheme.colorScheme.onSurface
                )
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = "Abrir opções de ${dropdownData.label}"
                )
            }
        }

        DropdownMenu(
            expanded = dropdownData.isExpanded,
            onDismissRequest = { onExpandedChange(false) },
            modifier = Modifier.fillMaxWidth()
        ) {
            dropdownData.options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onOptionSelected(option)
                        onExpandedChange(false) // Fecha o menu após a seleção
                    }
                )
            }
        }
    }
}


@Preview(showBackground = true)
@Composable
fun TenantFillPersonalDataScreenPreview() {
    RoomMateHubTheme {
        Surface {
            val navController = rememberNavController()
            TenantFillPersonalDataScreen(navController = navController)
        }
    }
}
