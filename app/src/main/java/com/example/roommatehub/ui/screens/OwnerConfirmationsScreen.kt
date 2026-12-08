package com.example.roommatehub.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.roommatehub.utils.QTD_FILEDS_HIDDEN
import com.example.roommatehub.utils.components.InfoItem
import com.example.roommatehub.utils.personalDataLabels

data class PersLabelVal(
    val label: String,
    val value: String
)
data class CardState(
    val showing_all_info: MutableState<Boolean>,
    val persLabelVal: List<PersLabelVal>, // Passar tantos os labels quanto os valores
    val myListingId: Int
)

private val personalDataValues = listOf(
    "Cauê Piesanti dos Santos",
    "23",
    "Masculino"
)
// Lista de pares chave;valor para os dados pessoais
private val persLabelValList = List(personalDataValues.size) { i ->
        PersLabelVal(
            personalDataLabels[i],
            personalDataValues[i]
        )
}
typealias Set_showing_info = (Int, Boolean) -> Unit
typealias Remove_confirm_card = (Int, Boolean) -> Unit

// Implementar abas (botões) de: PENDENTES | HISTÓRICO
// Tirar as informações da propriedade e deixar somente as infos pessoais  no campo SOBRE
// Implementar botões de Aceitar e rejeitar

@Composable
fun ConfirmationCard(
    cardId: Int,
    persLabelValues: List<PersLabelVal>, // Passar tantos os labels quanto os valores
    showingAllInfo: Boolean,
    myListingId: Int,
    set_showing_info: Set_showing_info,
    remove_confirm_card: Remove_confirm_card
)
{

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        // Em M3, você usa 'shape' para o formato (se for diferente do tema padrão)
        shape = RoundedCornerShape(12.dp), // M3 tipicamente usa bordas um pouco maiores
        // A elevação agora é definida via 'CardDefaults'
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        // 2. A Column organiza os itens verticalmente.
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(

            )
            {
                // 3. Um Título para o anúncio
                Text(
                    // Colocar: (Ref: Nome do prédio)
                    text = "Anúncio #$myListingId",
                    // Substituindo 'h6' (M2) por 'titleLarge' ou 'headlineSmall' (M3)
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
            // 4. Separador visual (Usando Material 3 Divider)
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 4.dp),
                // Cor do divisor pode ser definida se necessário
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
            )

            // 5. Itens de Informação (Usando seu InfoItem corrigido)
            if (!showingAllInfo)
            {
                persLabelValues.take(QTD_FILEDS_HIDDEN).forEach{ item ->
                    InfoItem(
                        label = item.label,
                        value = item.value
                    )
                }
            }
            else
            {
                persLabelValues.forEach{ item ->
                    InfoItem(
                        label = item.label,
                        value = item.value
                    )
                }
            }
            Button(
                modifier = Modifier
                    .width(160.dp)
                    .wrapContentWidth(Alignment.CenterHorizontally)
                    .height(50.dp),

                onClick =
                    {
//                        showingAllInfo = if(!showingAllInfo) true else false
                        set_showing_info(cardId, !showingAllInfo)
                    }
            )
            {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)
                )
                {
                    if (!showingAllInfo) // "+" Mostrar tudo
                    {
                        Text(modifier=Modifier,
                            text="Mostrar mais")
                        Icon(
                            imageVector = Icons.Filled.ArrowDownward,
                            contentDescription = "Mostrar mais"
                        )
                    }
                    else // "-" Ocultar
                    {
                        Text(modifier=Modifier,
                            text="Ocultar")
                        Icon(
                            imageVector = Icons.Filled.ArrowUpward,
                            contentDescription = "Ocultar"
                        )
                    }
                }

            }
            if(showingAllInfo)
            {
                Row(
                    modifier = Modifier.fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                )
                {
                    Button(
                        modifier = Modifier
                            .width(160.dp)
                            .wrapContentWidth(Alignment.CenterHorizontally)
                            .height(50.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF008000),
                            contentColor = Color.White
                        ),

                        onClick =
                            {
                                remove_confirm_card(cardId, true)
                            }
                    )
                    {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)
                        )
                        {
                            Text(
                                modifier = Modifier,
                                text = "Permitir"
                            )
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "Confirmar"
                            )
                        }
                    }
                    Button(
                        modifier = Modifier
                            .width(160.dp)
                            .wrapContentWidth(Alignment.CenterHorizontally)
                            .height(50.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        ),

                        onClick =
                            {
                                remove_confirm_card(cardId, false)
                            }
                    )
                    {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)
                        )
                        {
                            Text(
                                modifier = Modifier,
                                text = "Recusar"
                            )
                            Icon(
                                imageVector = Icons.Filled.Cancel,
                                contentDescription = "Recusar"
                            )
                        }
                    }
                }

            }
        }
    }
}

@Composable
fun OwnerConfirmationScreen(
    navController: NavController
)
{
    val num_confirms = 5

    val cardStateList = remember{
        mutableStateListOf<CardState>().apply{
            repeat(num_confirms)
            {
                add(
                    CardState(
                        mutableStateOf(false),
                        persLabelValList,
                        1
                    )
                )
            }
        }
    }

    //Função
    val set_showing_info: Set_showing_info = { index, value ->
        cardStateList[index].showing_all_info.value = value
    }
    val remove_confirm_card: Remove_confirm_card = { cardId, accepted ->
        if(accepted)
        {
            //Fazer lógica de enviar o contato para o Tenant
        }
        cardStateList.removeAt(cardId)
    }

    LazyColumn(

    )
    {

        items(cardStateList.size) { i ->
            ConfirmationCard(i,cardStateList[i].persLabelVal, cardStateList[i].showing_all_info.value, cardStateList[i].myListingId, set_showing_info, remove_confirm_card)
        }

    }
}