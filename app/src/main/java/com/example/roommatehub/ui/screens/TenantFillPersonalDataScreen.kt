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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.roommatehub.utils.Screens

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
        TextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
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

    val personalDataLabels = listOf(
        "Nome",
        "Sobrenome",
        "CPF",
        "RG",
        "Dada de Nascimento",
        "Nacionalidade",
        "Profisssão",
        "Formação",
        "CEP",
        "Estado",
        "Cidade",
        "Email",
        "Contato",
    )

    //Campos selecionáveis: Sexo, Vagas de garagem, Número de quartos, Número de banheiros,
    //Idade do prédio

    // Lista de estados para cada campo
    val personalDataValues = remember { personalDataLabels.map { mutableStateOf("") } }
    var descricao by remember { mutableStateOf("") }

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
            item{
                Text(text = "Informações Pessoais")
            }
            items(personalDataLabels.size) { i ->
                if(personalDataLabels[i] == "CEP") {
                    // Renderiza o componente CEP especial
                    CepInputField(
                        label = personalDataLabels[i],
                        value = personalDataValues[i].value,
                        onValueChange = { personalDataValues[i].value = it },
                        onSearchClick = {
                            // TODO: Chamar a função de buscar CEP, por exemplo:
                            // searchCep(context, valueState.value)
                            // Ou, se for buscar via GPS, você chamaria a função que fizemos antes:
                            // getCurrentLocationAndAddress(context, onSuccess = {...}, onFailure = {...})

                            // Exemplo de ação ao clicar:
                            println("Buscar CEP clicado para o CEP: ${personalDataValues[i].value}")

                            // Se o CEP for preenchido com o endereço
                            personalDataValues[i].value = "99999-999" // Exemplo
                        },
                        modifier = Modifier.padding(vertical = 4.dp)
                    )

                }
                else {
                // Renderiza os outros campos normalmente
                    TextField(
                        value = personalDataValues[i].value,
                        onValueChange = { personalDataValues[i].value = it },
                        label = { Text(personalDataLabels[i]) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    )

                }
            }
            item{
                Text(text = "Preferências")
            }

            // Renderiza os Dropdowns dinamicamente
            items(dropdownItemsState.size) { index ->
                val currentDropdownData = dropdownItemsState[index]
                ReusableDropdownMenu(
                    dropdownData = currentDropdownData,
                    onOptionSelected = { selectedOption ->
                        // Atualiza o item específico na lista
                        dropdownItemsState[index] = currentDropdownData.copy(selectedOption = selectedOption)
                    },
                    onExpandedChange = { isExpanded ->
                        // Primeiro, fecha todos os outros dropdowns se um novo for aberto
                        if (isExpanded) {
                            for (i in dropdownItemsState.indices) {
                                if (i != index) {
                                    dropdownItemsState[i] = dropdownItemsState[i].copy(isExpanded = false)
                                }
                            }
                        }
                        // Atualiza o estado de expansão do dropdown atual
                        dropdownItemsState[index] = currentDropdownData.copy(isExpanded = isExpanded)
                    }
                )
            }

            item{
                Text(text = "Descrição Pessoal")
            }
            item{
                TextField(
                    value = descricao,
                    onValueChange = {descricao = it  },
                    label = { Text("Descrição") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                )
            }

            item {
                Button(
                    onClick = { navController.navigate(Screens.TENANT_CREATE_ACCOUNT_SCREEN) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Seguinte")
                }
            }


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
