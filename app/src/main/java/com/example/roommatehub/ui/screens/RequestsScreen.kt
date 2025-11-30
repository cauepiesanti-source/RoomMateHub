package com.example.roommatehub.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavController
import com.example.roommatehub.R
import com.example.roommatehub.utils.ListingDataClass


private val images = listOf (
    Pair(com.example.roommatehub.R.drawable.imagem_ap, "imagem_1"),
    Pair(com.example.roommatehub.R.drawable.imagem_ap2, "imagem_2"),
    Pair(com.example.roommatehub.R.drawable.imagem_ap3, "imagem_3"),
    Pair(com.example.roommatehub.R.drawable.imagem_ap4, "imagem_4"),
    Pair(com.example.roommatehub.R.drawable.imagem_ap2, "imagem_5"),
    Pair(com.example.roommatehub.R.drawable.imagem_ap3, "imagem_6"),
    Pair(com.example.roommatehub.R.drawable.imagem_ap4, "imagem_7"),
    Pair(com.example.roommatehub.R.drawable.imagem_ap2, "imagem_8"),
    Pair(com.example.roommatehub.R.drawable.imagem_ap3, "imagem_9"),
    Pair(R.drawable.imagem_ap4, "imagem_10")
)
private val listingDataValues  = Pair(
    listOf(
        "Curitiba",
        "Centro",
        "135m²"
    ),
    listOf(
        "Cauê Piesanti dos Santos",
        "23",
        "Masculino"
    )
)
private val listing = ListingDataClass(images,listingDataValues)
private val listingList = listOf(listing,listing,listing,listing,listing)

@Composable
fun RequestsScreen(
    navController: NavController, modifier: Modifier = Modifier
)
{
//    var showingAllInfo by remember{mutableStateOf(0) }
//    Column(
//
//    )
//    {
//        Card(
//            modifier = Modifier
//                .fillMaxWidth()
//                .padding(16.dp),
//            // Em M3, você usa 'shape' para o formato (se for diferente do tema padrão)
//            shape = RoundedCornerShape(12.dp), // M3 tipicamente usa bordas um pouco maiores
//            // A elevação agora é definida via 'CardDefaults'
//            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
//        ) {
//            // 2. A Column organiza os itens verticalmente.
//            Column(
//                modifier = Modifier.padding(16.dp),
//                horizontalAlignment = Alignment.CenterHorizontally
//            ) {
//                // 3. Um Título para o anúncio
//                Text(
//                    text = new_listingData[activeBtnIdx].first,
//                    // Substituindo 'h6' (M2) por 'titleLarge' ou 'headlineSmall' (M3)
//                    style = MaterialTheme.typography.titleLarge,
//                    fontWeight = FontWeight.Bold,
//                    modifier = Modifier.padding(bottom = 8.dp)
//                )
//                // 4. Separador visual (Usando Material 3 Divider)
//                HorizontalDivider(
//                    modifier = Modifier.padding(vertical = 4.dp),
//                    // Cor do divisor pode ser definida se necessário
//                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
//                )
//
//                // 5. Itens de Informação (Usando seu InfoItem corrigido)
//                if (showingAllInfo == 0)
//                {
//                    new_listingData[activeBtnIdx].second.take(QTD_FILEDS_HIDDEN).forEach{ item ->
//                        InfoItem(
//                            label = item.first,
//                            value = item.second
//                        )
//                    }
//                }
//                else
//                {
//                    new_listingData[activeBtnIdx].second.forEach{ item ->
//                        InfoItem(
//                            label = item.first,
//                            value = item.second
//                        )
//                    }
//                }
//                Button(
//                    modifier = Modifier.width(160.dp)
//                        .wrapContentWidth(Alignment.CenterHorizontally)
//                        .height(50.dp),
//
//                    onClick =
//                        {
//                            showingAllInfo = if(showingAllInfo == 0) 1 else 0
//                        }
//                )
//                {
//                    Row(
//                        modifier = Modifier.fillMaxSize(),
//                        verticalAlignment = Alignment.CenterVertically,
//                        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
//                    )
//                    {
//                        if (showingAllInfo == 0) // "+" Mostrar tudo
//                        {
//                            Text(modifier=Modifier,
//                                text="Mostrar mais")
//                            Icon(
//                                imageVector = Icons.Filled.ArrowDownward,
//                                contentDescription = "Mostrar mais"
//                            )
//                        }
//                        else // "-" Ocultar
//                        {
//                            Text(modifier=Modifier,
//                                text="Ocultar")
//                            Icon(
//                                imageVector = Icons.Filled.ArrowUpward,
//                                contentDescription = "Ocultar"
//                            )
//                        }
//                    }
//
//
//                }
//            }
//        }
//    }
}