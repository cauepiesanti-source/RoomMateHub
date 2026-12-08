package com.example.roommatehub.utils.components

import androidx.compose.foundation.background
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.roommatehub.ui.theme.RoomMateHubTheme
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.font.FontWeight
import coil.compose.AsyncImage
import androidx.compose.ui.platform.LocalContext
import coil.request.ImageRequest
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.*
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyColumn
import kotlin.math.min
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.IconButton
import androidx.compose.ui.Alignment
import androidx.compose.ui.zIndex

import com.example.roommatehub.utils.MAX_IMAGES
import com.example.roommatehub.utils.QTD_FILEDS_HIDDEN
import com.example.roommatehub.utils.ImageModel
import com.example.roommatehub.utils.buttonItems
import com.example.roommatehub.utils.listingData
import com.example.roommatehub.utils.ListingDataClass
import com.example.roommatehub.utils.Screens
import androidx.compose.foundation.lazy.itemsIndexed

@Composable
fun InfoItem(
    label: String,
    value: String
) {
    // Row para colocar o Rótulo e o Valor lado a lado
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween, // Espaçamento para empurrar valor para a direita
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Rótulo: Um texto que descreve o campo.
        Text(
            text = "$label:",
            // Material 3 usa 'titleMedium' ou 'bodyLarge' como substitutos comuns para 'subtitle1'
            style = MaterialTheme.typography.titleMedium,
            // Material 3 usa 'colorScheme' em vez de 'colors'
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f) // Cor mais suave (cinza escuro)
        )
        // Valor: A informação real.
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold, // Texto em negrito leve (Precisa da importação de ui.text.font)
            color = MaterialTheme.colorScheme.onSurface // Cor principal
        )
    }
}

@Composable
fun getGallery(
    images: List<Pair<Int,String>>
): List<ImageModel>
{
    return images.map{ (resId, description) ->
        ImageModel(
            drawableResId = resId,
            description = description
        )
    }
}

@Composable
fun ShowImage(
    model: ImageModel,
    modifier: Modifier = Modifier
)
{
    val imageSource = model.drawableResId

    AsyncImage(
        model = ImageRequest.Builder(LocalContext.current)
            .data(imageSource)
            .crossfade(true)
            .build(),
        error = rememberVectorPainter(Icons.Filled.BrokenImage),
        contentDescription = model.description,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .fillMaxSize()
    )
}

@Composable
fun PagerIndicator(
    isSelected: Boolean,
    modifier: Modifier = Modifier
)
{
    val color by animateColorAsState(
        targetValue = if(isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(durationMillis = 300),
        label = "DotColorAnimation"
    )
    val size by animateDpAsState(
        targetValue = if(isSelected) 10.dp else 8.dp,
        animationSpec = tween(300),
        label = "DotSizeAnimation"
    )
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(color)
    )
}

@Composable
fun Listing ( images: List<Pair<Int,String>>, listingDataValues: Pair<List<String>,List<String>>,modifier: Modifier = Modifier) {
    var activeBtnIdx by remember{mutableStateOf(0)}
    var showingAllInfo by remember{mutableStateOf(0)}
    val imagesList = getGallery(images)
    val new_listingData = listOf(
        Pair(
            listingData[0].first,
            listOf(
                Pair(
                    listingData[0].second[0],
                    listingDataValues.first[0]
                ),
                Pair(
                    listingData[0].second[1],
                    listingDataValues.first[1]
                ),
                Pair(
                    listingData[0].second[2],
                    listingDataValues.first[2]
                )
            )
        ),
        Pair(
            listingData[1].first,
            listOf(
                Pair(
                    listingData[1].second[0],
                    listingDataValues.second[0]
                ),
                Pair(
                    listingData[1].second[1],
                    listingDataValues.second[1]
                ),
                Pair(
                    listingData[1].second[2],
                    listingDataValues.second[2]
                )
            )
        )
    )

    val pageCount = min(imagesList.size, MAX_IMAGES)
    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = {pageCount}
    )
    Column(
        modifier = Modifier.fillMaxWidth()
    )
    {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(350.dp)
                .padding(top = 40.dp)
        )
        {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxWidth()
            )
            {pageIndex ->

                ShowImage(imagesList[pageIndex],Modifier.fillMaxWidth())
            }
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.Center
            )
            {
                repeat(pageCount)
                { iteration ->
                    PagerIndicator(
                        isSelected = pagerState.currentPage == iteration,
                        modifier = Modifier.padding(horizontal = 4.dp)

                    )
                }
            }


        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        )
        {
            buttonItems.forEachIndexed {  index, item ->
                val isActive = index == activeBtnIdx
                val currColor = if (isActive) MaterialTheme.colorScheme.onPrimary
                else MaterialTheme.colorScheme.onSecondaryContainer
                Button(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    onClick = {

                        if(index != activeBtnIdx)
                        {
                            activeBtnIdx = index

                        }
                    },
                    shape = RectangleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isActive) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = currColor
                    )
                )
                {
                    Icon(
                        modifier = Modifier.fillMaxSize(),
                        imageVector = item.icon,
                        contentDescription = item.contentDescription
                    )
                }
            }
        }
        //TESTANDO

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
                // 3. Um Título para o anúncio
                Text(
                    text = new_listingData[activeBtnIdx].first,
                    // Substituindo 'h6' (M2) por 'titleLarge' ou 'headlineSmall' (M3)
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                // 4. Separador visual (Usando Material 3 Divider)
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 4.dp),
                    // Cor do divisor pode ser definida se necessário
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
                )

                // 5. Itens de Informação (Usando seu InfoItem corrigido)
                if (showingAllInfo == 0)
                {
                    new_listingData[activeBtnIdx].second.take(QTD_FILEDS_HIDDEN).forEach{ item ->
                        InfoItem(
                            label = item.first,
                            value = item.second
                        )
                    }
                }
                else
                {
                    new_listingData[activeBtnIdx].second.forEach{ item ->
                        InfoItem(
                            label = item.first,
                            value = item.second
                        )
                    }
                }
                Button(
                    modifier = Modifier.width(160.dp)
                        .wrapContentWidth(Alignment.CenterHorizontally)
                        .height(50.dp),

                    onClick =
                        {
                            showingAllInfo = if(showingAllInfo == 0) 1 else 0
                        }
                )
                {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)
                    )
                    {
                        if (showingAllInfo == 0) // "+" Mostrar tudo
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
            }
        }
    }
}

typealias DeleteListing = (id: Int) -> Unit

// Fazer o botão vermelho (lixeira) para exclusão e o botão de lápis para edição
// Colocar rota no navigation para a tela de edição
@Composable
fun OwnerMyListing(
    navController: NavController,
    id: Int,
    deleteListing: DeleteListing,
    images: List<Pair<Int, String>>,
    listingDataValues: Pair<List<String>, List<String>>,
    modifier: Modifier = Modifier,
    listingId: String? = null
)
{
    var activeBtnIdx by remember{mutableStateOf(0)}
    var showingAllInfo by remember{mutableStateOf(0)}
    val imagesList = getGallery(images)
    val new_listingData = listOf(
        Pair(
            listingData[0].first,
            listOf(
                Pair(
                    listingData[0].second[0],
                    listingDataValues.first[0]
                ),
                Pair(
                    listingData[0].second[1],
                    listingDataValues.first[1]
                ),
                Pair(
                    listingData[0].second[2],
                    listingDataValues.first[2]
                )
            )
        ),
        Pair(
            listingData[1].first,
            listOf(
                Pair(
                    listingData[1].second[0],
                    listingDataValues.second[0]
                ),
                Pair(
                    listingData[1].second[1],
                    listingDataValues.second[1]
                ),
                Pair(
                    listingData[1].second[2],
                    listingDataValues.second[2]
                )
            )
        )
    )

    val pageCount = min(imagesList.size, MAX_IMAGES)
    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = {pageCount}
    )
    Column(
        modifier = Modifier.fillMaxWidth()
    )
    {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(350.dp)
                .padding(top = 10.dp)
        )
        {
            IconButton(
                modifier = Modifier.size(60.dp) // tamanho do botão
                    .background(
                        color = MaterialTheme.colorScheme.primary,
                        shape = CircleShape
                    )
                    .align(Alignment.TopStart)
                    .zIndex(10f),
                enabled = listingId != null,
                onClick = {
                    listingId?.let {
                        navController.navigate(
                            Screens.ownerEditListingRoute(it)
                        )
                    }
                }
            )
            {
                Icon(
                    modifier = Modifier.size(24.dp),
                    imageVector = Icons.Filled.Edit,
                    contentDescription = "Editar anúncio",
                    tint = MaterialTheme.colorScheme.onPrimary
                )
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxWidth()
            )
            {pageIndex ->

                ShowImage(imagesList[pageIndex],Modifier.fillMaxWidth())
            }
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.Center
            )
            {
                repeat(pageCount)
                { iteration ->
                    PagerIndicator(
                        isSelected = pagerState.currentPage == iteration,
                        modifier = Modifier.padding(horizontal = 4.dp)

                    )
                }
            }


        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        )
        {
            buttonItems.forEachIndexed {  index, item ->
                val isActive = index == activeBtnIdx
                val currColor = if (isActive) MaterialTheme.colorScheme.onPrimary
                else MaterialTheme.colorScheme.onSecondaryContainer
                Button(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    onClick = {

                        if(index != activeBtnIdx)
                        {
                            activeBtnIdx = index

                        }
                    },
                    shape = RectangleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isActive) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = currColor
                    )
                )
                {
                    Icon(
                        modifier = Modifier.fillMaxSize(),
                        imageVector = item.icon,
                        contentDescription = item.contentDescription
                    )
                }
            }
        }
        //TESTANDO

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(12.dp), // M3 tipicamente usa bordas um pouco maiores
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            // 2. A Column organiza os itens verticalmente.
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 3. Um Título para o anúncio
                Text(
                    text = new_listingData[activeBtnIdx].first,
                    // Substituindo 'h6' (M2) por 'titleLarge' ou 'headlineSmall' (M3)
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                // 4. Separador visual (Usando Material 3 Divider)
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 4.dp),
                    // Cor do divisor pode ser definida se necessário
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
                )

                // 5. Itens de Informação (Usando seu InfoItem corrigido)
                if (showingAllInfo == 0)
                {
                    new_listingData[activeBtnIdx].second.take(QTD_FILEDS_HIDDEN).forEach{ item ->
                        InfoItem(
                            label = item.first,
                            value = item.second
                        )
                    }
                }
                else
                {
                    new_listingData[activeBtnIdx].second.forEach{ item ->
                        InfoItem(
                            label = item.first,
                            value = item.second
                        )
                    }
                }
                Button(
                    modifier = Modifier.width(160.dp)
                        .wrapContentWidth(Alignment.CenterHorizontally)
                        .height(50.dp)
                        .padding(top = 10.dp),

                    onClick =
                        {
                            showingAllInfo = if(showingAllInfo == 0) 1 else 0
                        }
                )
                {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                    )
                    {
                        if (showingAllInfo == 0) // "+" Mostrar tudo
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
                Button(
                    modifier = Modifier.width(160.dp)
                        .wrapContentWidth(Alignment.CenterHorizontally)
                        .height(50.dp)
                        .padding(top = 10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                    ),
                    onClick =
                        {
                            // Apagar anúncio do BD
                            deleteListing(id)
                        }
                )
                {
                    Row(
                        modifier = Modifier.fillMaxSize()
                            ,
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                    )
                    {

                        Text(modifier=Modifier,
                            text="Remover")
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = "Remover Anúncio"
                        )

                    }
                }
            }
        }
    }
}


// Fazer um composable com feed para a aba "Anúncios" e expansão com seta "mostrar mais" --> Owner
@Composable

fun OwnerListingsFeed(
    listingList: List<ListingDataClass>,
    modifier: Modifier = Modifier
)
{
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp,8.dp)
    )
    {
        items(listingList){ listing ->
            Listing( listing.imagesList, listing.listingDataText)
        }
    }
}


// Fazer um composable com feed para a aba "Meus Anúncios" com lápis para edição' e botão de "+" para criar novo anúncio
@Composable
fun OwnerMyListingsFeed(
    navController: NavController,
    listingList: List<ListingDataClass>,
    deleteListing: DeleteListing,
    modifier: Modifier = Modifier
)
{
    val deleteListing: DeleteListing = { id ->
        deleteListing(id)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 8.dp)
    )
    {
        item {
            Button(
                onClick = {
                    navController.navigate(Screens.OWNER_CREATE_LISTING_SCREEN)
                },
                modifier = Modifier.fillParentMaxWidth()
                    .wrapContentWidth(Alignment.End)
                    .width(130.dp)
                    .height(50.dp),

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
                        text = "Anunciar"
                    )
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Criar anúncio"
                    )
                }
            }
        }
        itemsIndexed(listingList) { index, listing ->
            OwnerMyListing(navController, index, deleteListing, listing.imagesList, listing.listingDataText)
        }

    }
}




@Composable

fun TenantListing(

)
{

}


@Composable

fun TenantListingsFeed(

){

}








// Fazer um composable com feed para a aba "Anúncios" com botão de Tenho Interesse e expansão com seta "mostrar mais" --> Tenant
//@Composable

//@Preview(showBackground = true)
//@Composable
//fun ListingPreview(){
//
//    RoomMateHubTheme {
//        Surface{
//            val navController = rememberNavController()
////            Listing(navController = navController, )
//        }
//    }
//}
