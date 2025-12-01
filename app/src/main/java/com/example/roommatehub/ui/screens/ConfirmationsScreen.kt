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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.roommatehub.utils.QTD_FILEDS_HIDDEN
import com.example.roommatehub.utils.components.InfoItem

// Finalizar Modularização e parametrização do card de confirmação --> Usar Unit?
@Composable
fun ConfirmationCard(

)
{
//    Card(
//        modifier = Modifier
//            .fillMaxWidth()
//            .padding(16.dp),
//        // Em M3, você usa 'shape' para o formato (se for diferente do tema padrão)
//        shape = RoundedCornerShape(12.dp), // M3 tipicamente usa bordas um pouco maiores
//        // A elevação agora é definida via 'CardDefaults'
//        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
//    ) {
//        // 2. A Column organiza os itens verticalmente.
//        Column(
//            modifier = Modifier.padding(16.dp),
//            horizontalAlignment = Alignment.CenterHorizontally
//        ) {
//            // 3. Um Título para o anúncio
//            Text(
//                text = new_listingData[activeBtnIdx].first,
//                // Substituindo 'h6' (M2) por 'titleLarge' ou 'headlineSmall' (M3)
//                style = MaterialTheme.typography.titleLarge,
//                fontWeight = FontWeight.Bold,
//                modifier = Modifier.padding(bottom = 8.dp)
//            )
//            // 4. Separador visual (Usando Material 3 Divider)
//            HorizontalDivider(
//                modifier = Modifier.padding(vertical = 4.dp),
//                // Cor do divisor pode ser definida se necessário
//                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
//            )
//
//            // 5. Itens de Informação (Usando seu InfoItem corrigido)
//            if (showingAllInfo == 0)
//            {
//                new_listingData[activeBtnIdx].second.take(QTD_FILEDS_HIDDEN).forEach{ item ->
//                    InfoItem(
//                        label = item.first,
//                        value = item.second
//                    )
//                }
//            }
//            else
//            {
//                new_listingData[activeBtnIdx].second.forEach{ item ->
//                    InfoItem(
//                        label = item.first,
//                        value = item.second
//                    )
//                }
//            }
//            Button(
//                modifier = Modifier.width(160.dp)
//                    .wrapContentWidth(Alignment.CenterHorizontally)
//                    .height(50.dp),
//
//                onClick =
//                    {
//                        showingAllInfo = if(showingAllInfo == 0) 1 else 0
//                    }
//            )
//            {
//                Row(
//                    modifier = Modifier.fillMaxSize(),
//                    verticalAlignment = Alignment.CenterVertically,
//                    horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)
//                )
//                {
//                    if (showingAllInfo == 0) // "+" Mostrar tudo
//                    {
//                        Text(modifier=Modifier,
//                            text="Mostrar mais")
//                        Icon(
//                            imageVector = Icons.Filled.ArrowDownward,
//                            contentDescription = "Mostrar mais"
//                        )
//                    }
//                    else // "-" Ocultar
//                    {
//                        Text(modifier=Modifier,
//                            text="Ocultar")
//                        Icon(
//                            imageVector = Icons.Filled.ArrowUpward,
//                            contentDescription = "Ocultar"
//                        )
//                    }
//                }
//
//
//            }
//        }
//    }
}

@Composable
fun ConfirmationScreen(

)
{
    LazyColumn(

    )
    {
//        items()
//        {
//
//        }

    }
}