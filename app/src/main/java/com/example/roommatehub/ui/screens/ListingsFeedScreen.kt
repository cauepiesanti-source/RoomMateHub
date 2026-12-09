package com.example.roommatehub.ui.screens

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Bed
import androidx.compose.material.icons.filled.Bathtub
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.ui.text.font.FontWeight

import com.example.roommatehub.ui.theme.RoomMateDimensions as Dim
import com.example.roommatehub.ui.components.*

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.roommatehub.data.Listing
import com.example.roommatehub.data.ListingStatus
import com.example.roommatehub.repository.InterestState
import com.example.roommatehub.utils.components.InfoItem
import com.example.roommatehub.utils.components.PagerIndicator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale

@Composable
fun ListingsFeedScreen(
    viewerId: String,
    ownOnly: Boolean,
    modifier: Modifier = Modifier,
    onCreate: (() -> Unit)? = null,
    onEdit: ((String) -> Unit)? = null
) {
    val context = LocalContext.current
    val factory = remember(viewerId, ownOnly) {
        ListingsFeedViewModel.factory(context, viewerId, ownOnly)
    }
    val vm: ListingsFeedViewModel = viewModel(
        key = "listings-feed-$viewerId-$ownOnly",
        factory = factory
    )
    val state by vm.state.collectAsStateWithLifecycle()
    val deletingId by vm.deletingId.collectAsStateWithLifecycle()
    val deletionMessage by vm.deletionMessage.collectAsStateWithLifecycle()
    var confirmDelete by remember(viewerId, ownOnly) { mutableStateOf<Listing?>(null) }
    val interestStates by vm.interestStates.collectAsStateWithLifecycle()
    val interestBusy by vm.interestBusy.collectAsStateWithLifecycle()
    val interestLoading by vm.interestLoading.collectAsStateWithLifecycle()
    val readyFeed = state as? ListingsFeedState.Ready
    val listingIds = readyFeed?.listings?.map { it.id }?.distinct()?.sorted().orEmpty()
    val fromCache = readyFeed?.fromCache ?: true
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val manualRefresh = remember(vm) { MutableStateFlow(0L) }
    var confirmInterest by remember(viewerId, ownOnly) { mutableStateOf<Listing?>(null) }

    LaunchedEffect(vm, listingIds, fromCache, lifecycle) {
        if (!ownOnly && listingIds.isNotEmpty() && !fromCache) {
            lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                // Normal reads every minute; wake sooner on an ambiguous
                // manifestation and use bounded exponential retry on errors.
                var retryDelay = 5_000L
                while (true) {
                    val handledRefresh = manualRefresh.value
                    vm.refreshInterests(listingIds)
                    if (vm.interestMessage.value == null) {
                        retryDelay = 5_000L
                        // A manual request wakes the same loop, resetting the
                        // automatic interval without launching a second query.
                        withTimeoutOrNull(60_000L) {
                            combine(manualRefresh, vm.interestMessage) { request, error ->
                                request != handledRefresh || error != null
                            }.first { it }
                        }
                        if (manualRefresh.value != handledRefresh || vm.interestMessage.value == null) continue
                    }
                    // Manual refresh can also interrupt the error backoff.
                    val requested = withTimeoutOrNull(retryDelay) {
                        manualRefresh.first { it != handledRefresh }
                    }
                    retryDelay = if (requested != null) 5_000L else (retryDelay * 2).coerceAtMost(60_000L)
                }
            }
        }
    }

    confirmInterest?.let { listing ->
        AlertDialog(
            onDismissRequest = { confirmInterest = null },
            title = { Text("Manifestar interesse?") },
            text = {
                Text(
                    "O proprietário poderá consultar seus dados atualizados de perfil: " +
                        "nome, idade, profissão, escolaridade, cidade e estado, descrição, " +
                        "animais, tabagismo, veículo, nacionalidade, sexo, estado civil e filhos. " +
                        "CPF, RG, telefone, data de nascimento completa e CEP não serão compartilhados. " +
                        "A solicitação pendente expira em 7 dias."
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !fromCache && interestBusy == null && !interestLoading &&
                            interestStates[listing.id] == InterestState.AVAILABLE,
                    onClick = {
                        confirmInterest = null
                        vm.manifestInterest(listing)
                    }
                ) { Text("Confirmar interesse") }
            },
            dismissButton = {
                TextButton(onClick = { confirmInterest = null }) { Text("Cancelar") }
            }
        )
    }

    confirmDelete?.let { listing ->
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            title = { Text("Excluir anúncio?") },
            text = {
                Text(
                    "O anúncio \"${listing.input.buildingName.ifBlank { "Imóvel em ${listing.input.address.neighborhood}" }}\" " +
                            "e suas fotos serão excluídos definitivamente. Essa ação não pode ser desfeita."
                )
            },
            confirmButton = {
                TextButton(
                    enabled = deletingId == null,
                    onClick = {
                        confirmDelete = null
                        vm.deleteListing(listing)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("Excluir definitivamente") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = null }) { Text("Cancelar") }
            }
        )
    }

    RoomMateOperationalList(modifier = modifier) {
        if (ownOnly && onCreate != null) {
            item {
                RoomMatePrimaryButton(
                    text = "Anunciar", onClick = onCreate, enabled = deletingId == null,
                    icon = Icons.Filled.Add, minHeight = Dim.compactActionHeight,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        if (ownOnly && deletingId != null) {
            item {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(Modifier.size(24.dp))
                    Text("Excluindo anúncio...")
                }
            }
        }
        if (ownOnly) {
            deletionMessage?.let { message ->
                item {
                    Surface(color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(Dim.fieldRadius)) {
                        Column(Modifier.fillMaxWidth().padding(12.dp)) {
                            Text(message)
                            TextButton(onClick = vm::dismissDeletionMessage) { Text("Fechar") }
                        }
                    }
                }
            }
        }
        when (val current = state) {
            ListingsFeedState.Loading -> item {
                RoomMateLoadingState()
            }
            is ListingsFeedState.Failed -> item {
                Column(
                    Modifier.fillMaxWidth().padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RoomMateEmptyState(current.message, isError = true)
                    RoomMateSecondaryButton("Tentar novamente", onClick = vm::retry,
                        minHeight = Dim.compactActionHeight, modifier = Modifier.fillMaxWidth())
                }
            }
            is ListingsFeedState.Ready -> {
                if (!ownOnly && listingIds.isNotEmpty()) {
                    item {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            RequestsRefreshButton(
                                enabled = !current.fromCache && !interestLoading && interestBusy == null,
                                onClick = { manualRefresh.value += 1L }
                            )
                        }
                    }
                }
                if (current.fromCache) {
                    item {
                        Text(
                            "Exibindo dados locais. Aguardando sincronização.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (current.listings.isEmpty()) {
                    item {
                        RoomMateEmptyState(
                            when {
                                current.fromCache -> "Nenhum anúncio disponível no cache."
                                ownOnly -> "Você ainda não possui anúncios publicados."
                                else -> "Nenhum anúncio disponível no momento."
                            }
                        )
                    }
                }
                items(current.listings, key = { it.id }) { listing ->
                    val isOwner = ownOnly && listing.ownerId == viewerId
                    if (isOwner && listing.status == ListingStatus.DELETING) {
                        PendingDeletionCard(
                            listing = listing,
                            busy = deletingId == listing.id,
                            enabled = deletingId == null,
                            onRetry = { vm.deleteListing(listing) }
                        )
                    } else if (listing.status == ListingStatus.ACTIVE) {
                        ListingFeedCard(
                            listing = listing,
                            ownOnly = ownOnly,
                            actionsEnabled = deletingId == null,
                            onEdit = if (isOwner && onEdit != null) {
                                { onEdit(listing.id) }
                            } else null,
                            onDelete = if (isOwner) {
                                { confirmDelete = listing }
                            } else null,
                            interestLabel = if (!ownOnly) {
                                when {
                                    interestBusy == listing.id -> "Enviando interesse..."
                                    interestStates[listing.id] != null -> interestStates[listing.id]?.label
                                    interestLoading -> "Consultando interesse..."
                                    else -> "Status indisponível"
                                }
                            } else null,
                            interestStatus = if (!ownOnly) interestStates[listing.id] else null,
                            onInterest = if (!ownOnly && !current.fromCache &&
                                !interestLoading && interestBusy == null &&
                                interestStates[listing.id] == InterestState.AVAILABLE
                            ) {
                                { confirmInterest = listing }
                            } else null,
                            loadImage = vm::loadImage
                        )
                    }
                }
            }
        }
    }
}

internal fun formatListingPrice(cents: Long): String =
    NumberFormat.getCurrencyInstance(Locale("pt", "BR")).format(BigDecimal.valueOf(cents, 2))

@Composable
private fun ListingFeedCard(
    listing: Listing,
    ownOnly: Boolean,
    actionsEnabled: Boolean,
    onEdit: (() -> Unit)?,
    onDelete: (() -> Unit)?,
    interestLabel: String?,
    interestStatus: InterestState?,
    onInterest: (() -> Unit)?,
    loadImage: suspend (Listing, String) -> ByteArray
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val input = listing.input
    val address = input.address
    val pricing = input.pricing
    val area = NumberFormat.getNumberInstance(Locale("pt", "BR")).format(input.areaSquareMeters)

    RoomMateOperationalCard {
        Box(Modifier.fillMaxWidth()) {
            key(listing.id, listing.imagePaths) {
                ListingFeedGallery(listing = listing, loadImage = loadImage)
            }
            if (onEdit != null) {
                FilledIconButton(
                    onClick = onEdit,
                    enabled = actionsEnabled,
                    modifier = Modifier.align(Alignment.TopStart).padding(8.dp)
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = "Editar anúncio")
                }
            }
            if (onDelete != null) {
                FilledIconButton(
                    onClick = onDelete,
                    enabled = actionsEnabled,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)
                ) {
                    Icon(Icons.Filled.Delete, contentDescription = "Excluir anúncio")
                }
            }
        }
        RoomMateCardBody {
            RoomMateCardTitle(input.buildingName.ifBlank { "Imóvel em ${address.neighborhood}" })
            RoomMateMeta(
                listOf(address.neighborhood, address.city, address.state)
                    .filter { it.isNotBlank() }.joinToString(" · "),
                icon = Icons.Filled.LocationOn
            )
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(Dim.fieldRadius),
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ) {
                Column(Modifier.padding(Dim.itemSpacing)) {
                    Text(
                        "${formatListingPrice(pricing.totalMonthlyCents)}/mês",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text("Aluguel + condomínio + IPTU", style = MaterialTheme.typography.bodySmall)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Dim.smallSpacing)) {
                ListingFeature("Metragem", "$area m²", Icons.Filled.Straighten, Modifier.weight(1f))
                ListingFeature("Quartos", input.bedrooms.label, Icons.Filled.Bed, Modifier.weight(1f))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Dim.smallSpacing)) {
                ListingFeature("Banheiros", input.bathrooms.label, Icons.Filled.Bathtub, Modifier.weight(1f))
                ListingFeature("Vagas", input.parkingSpaces.label, Icons.Filled.DirectionsCar, Modifier.weight(1f))
            }
            if (expanded) {
                HorizontalDivider()
                InfoItem("Aluguel", formatListingPrice(pricing.rentMonthlyCents))
                InfoItem("Condomínio", formatListingPrice(pricing.condominiumMonthlyCents))
                InfoItem("IPTU mensal", formatListingPrice(pricing.propertyTaxMonthlyCents))
                InfoItem("Idade do imóvel", "${input.propertyAgeYears} anos")
                // Full address is shown to the owner; the tenant sees locality in the feed.
                if (ownOnly) {
                    Text("Endereço", style = MaterialTheme.typography.titleSmall)
                    Text(listOf(address.street, address.number, address.complement)
                        .filter { it.isNotBlank() }.joinToString(", "))
                    if (address.cep.isNotBlank()) Text("CEP: ${address.cep}")
                }
                if (input.description.isNotBlank()) {
                    Text("Descrição", style = MaterialTheme.typography.titleSmall)
                    Text(input.description)
                }
            }
            if (interestLabel != null) {
                if (onInterest == null && interestStatus != null &&
                    interestStatus != InterestState.AVAILABLE && interestLabel == interestStatus.label
                ) {
                    RoomMateInterestStatus(interestStatus, interestLabel)
                } else {
                    RoomMatePrimaryButton(
                        text = interestLabel,
                        modifier = Modifier.fillMaxWidth(),
                        minHeight = Dim.compactActionHeight,
                        enabled = onInterest != null,
                        onClick = { onInterest?.invoke() }
                    )
                }
            }
            RoomMateExpandButton(expanded, onClick = { expanded = !expanded })
        }
    }
}

@Composable
private fun ListingFeature(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(Dim.fieldRadius),
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
    ) {
        Column(
            modifier = Modifier.padding(Dim.smallSpacing),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun PendingDeletionCard(
    listing: Listing,
    busy: Boolean,
    enabled: Boolean,
    onRetry: () -> Unit
) {
    RoomMateOperationalCard {
        RoomMateCardBody {
            RoomMateCardTitle(
                listing.input.buildingName.ifBlank { "Imóvel em ${listing.input.address.neighborhood}" }
            )
            Text(
                if (busy) "Excluindo anúncio..." else "Exclusão pendente",
                color = MaterialTheme.colorScheme.error
            )
            Text("A exclusão já foi iniciada. O anúncio não está mais publicado no servidor.")
            if (busy) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            } else {
                RoomMateSecondaryButton("Concluir exclusão", onClick = onRetry, enabled = enabled,
                    minHeight = Dim.compactActionHeight, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun ListingFeedGallery(
    listing: Listing,
    loadImage: suspend (Listing, String) -> ByteArray
) {
    val paths = listing.imagePaths
    if (paths.isEmpty()) {
        Box(
            Modifier.fillMaxWidth().height(180.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Filled.BrokenImage, contentDescription = null)
                Text("Anúncio sem fotos")
            }
        }
        return
    }
    val pager = rememberPagerState(pageCount = { paths.size })
    Column {
        HorizontalPager(
            state = pager,
            modifier = Modifier.fillMaxWidth().height(280.dp),
            key = { paths[it] }
        ) { page ->
            PublishedListingPhoto(
                listing = listing,
                path = paths[page],
                position = page,
                loadImage = loadImage
            )
        }
        if (paths.size > 1) {
            Row(
                Modifier.fillMaxWidth().padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)
            ) {
                paths.indices.forEach { index -> PagerIndicator(index == pager.currentPage) }
            }
        }
    }
}

@Composable
private fun PublishedListingPhoto(
    listing: Listing,
    path: String,
    position: Int,
    loadImage: suspend (Listing, String) -> ByteArray
) {
    var retry by remember(path) { mutableStateOf(0) }
    var failed by remember(path) { mutableStateOf(false) }
    val bytes by produceState<ByteArray?>(null, path, retry) {
        failed = false
        value = null
        try {
            value = loadImage(listing, path)
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            failed = true
        }
    }
    val context = LocalContext.current
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        when {
            bytes != null -> {
                val request = remember(bytes, context) {
                    ImageRequest.Builder(context)
                        .data(bytes)
                        .diskCachePolicy(CachePolicy.DISABLED)
                        .memoryCachePolicy(CachePolicy.DISABLED)
                        .build()
                }
                AsyncImage(
                    model = request,
                    contentDescription = "Foto ${position + 1} do anúncio",
                    contentScale = ContentScale.Crop,
                    error = rememberVectorPainter(Icons.Filled.BrokenImage),
                    modifier = Modifier.fillMaxSize()
                )
            }
            failed -> TextButton(onClick = { retry++ }) { Text("Recarregar foto") }
            else -> CircularProgressIndicator(Modifier.size(32.dp))
        }
    }
}
