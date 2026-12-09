package com.example.roommatehub.ui.forms.listing

import com.example.roommatehub.ui.theme.RoomMateDimensions as Dim
import com.example.roommatehub.ui.components.RoomMateFormSection
import com.example.roommatehub.ui.components.RoomMateSecondaryButton
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.ArrowDropDown

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.roommatehub.data.ListingImageDraft
import com.example.roommatehub.data.ListingQuantity
import com.example.roommatehub.utils.MAX_IMAGES
import com.example.roommatehub.utils.propertyDataLabels
import kotlinx.coroutines.CancellationException

private val cepTransformation = VisualTransformation { text ->
    val raw = text.text
    val formatted = if (raw.length > 5) {
        raw.take(5) + "-" + raw.drop(5)
    } else {
        raw
    }

    TransformedText(
        AnnotatedString(formatted),
        object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int =
                if (raw.length > 5 && offset > 5) offset + 1 else offset

            override fun transformedToOriginal(offset: Int): Int =
                (if (raw.length > 5 && offset > 5) offset - 1 else offset)
                    .coerceIn(0, raw.length)
        }
    )
}

fun LazyListScope.listingForm(
    state: ListingFormState,
    address: ListingAddressController,
    enabled: Boolean,
    onPickImages: () -> Unit,
    onExploreImages: () -> Unit,
    loadRemoteImage: suspend (String) -> ByteArray
) {
    item {
        RoomMateFormSection("Informações do imóvel", Icons.Filled.Home)
    }

    propertyDataLabels.forEach { label ->
        if (label == "CEP" || label == "Metragem (m²)" ||
            label == "Valor do aluguel (mensal)" || label == "Idade do imóvel (em anos)") {
            item(key = "listing_section_$label") {
                when (label) {
                    "CEP" -> RoomMateFormSection("Endereço", Icons.Filled.LocationOn)
                    "Valor do aluguel (mensal)" -> RoomMateFormSection("Valores mensais", Icons.Filled.Payments)
                    "Metragem (m²)" -> RoomMateFormSection("Área do imóvel", Icons.Filled.Home)
                    else -> RoomMateFormSection("Características", Icons.Filled.Home)
                }
            }
        }
        item(key = label) {
            val error = state.visibleError(label)

            if (label in ListingFormRules.quantityFields) {
                QuantityField(
                    label = label,
                    value = state[label],
                    enabled = enabled,
                    error = error,
                    onChange = { state.setField(label, it) }
                )
            } else {
                val numeric = label == "CEP" ||
                        label == "Idade do imóvel (em anos)"
                val decimal = label in ListingFormRules.moneyFields ||
                        label == "Metragem (m²)"

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    OutlinedTextField(
                        value = state[label],
                        onValueChange = {
                            if (label == "CEP") {
                                address.onCepChanged(it)
                            } else {
                                if (
                                    label in setOf(
                                        "Estado", "Cidade", "Bairro", "Rua"
                                    )
                                ) {
                                    address.invalidate()
                                }
                                state.setField(label, it)
                            }
                        },
                        enabled = enabled,
                        label = { Text(label) },
                        isError = error != null,
                        supportingText = if (error != null) {
                            { Text(error) }
                        } else {
                            null
                        },
                        prefix = if (
                            label in ListingFormRules.moneyFields
                        ) {
                            { Text("R$ ") }
                        } else {
                            null
                        },
                        shape = RoundedCornerShape(Dim.fieldRadius),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = when {
                                numeric -> KeyboardType.Number
                                decimal -> KeyboardType.Decimal
                                else -> KeyboardType.Text
                            }
                        ),
                        visualTransformation =
                            if (label == "CEP") cepTransformation
                            else VisualTransformation.None,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (label == "CEP") {
                        RoomMateSecondaryButton(
                            text = if (address.busy) "Buscando..." else "Usar GPS",
                            onClick = address::useGps,
                            enabled = enabled && !address.busy,
                            icon = Icons.Filled.MyLocation,
                            minHeight = Dim.compactActionHeight,
                            modifier = Modifier.fillMaxWidth()
                        )

                        address.message?.let {
                            Text(
                                text = it,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }

        if (label == "Valor do IPTU (mensal)") {
            item(key = "totalMonthly") {
                OutlinedTextField(
                    value = state.totalMonthlyCents
                        ?.let(ListingFormRules::brl)
                        .orEmpty(),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Valor total mensal") },
                    shape = RoundedCornerShape(Dim.fieldRadius),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    item {
        RoomMateFormSection("Descrição do imóvel", Icons.Filled.Description)
    }

    item {
        OutlinedTextField(
            value = state.draft.description,
            onValueChange = state::setDescription,
            enabled = enabled,
            label = { Text("Descrição") },
            isError =
                state.visibleError("Descrição do Imóvel") != null,
            supportingText = {
                state.visibleError("Descrição do Imóvel")?.let {
                    Text(it)
                }
            },
            shape = RoundedCornerShape(Dim.fieldRadius),
            minLines = 3,
            modifier = Modifier.fillMaxWidth()
        )
    }

    item {
        RoomMateFormSection("Fotos do imóvel", Icons.Filled.PhotoLibrary)
    }

    state.draft.images.chunked(2).forEach { row ->
        item(key = row.joinToString("|") { it.id }) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                row.forEach { image ->
                    key(image.id) {
                        ListingPhoto(
                            image = image,
                            enabled = enabled,
                            loadRemoteImage = loadRemoteImage,
                            onRemove = { state.removeImage(image.id) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (row.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }

    item {
        var expanded by remember { mutableStateOf(false) }
        val canAddImages = enabled &&
                state.draft.images.size < MAX_IMAGES

        LaunchedEffect(canAddImages) {
            if (!canAddImages) expanded = false
        }

        Box(Modifier.fillMaxWidth()) {
            RoomMateSecondaryButton(
                text = "Adicionar fotos",
                icon = Icons.Default.Add,
                onClick = { expanded = true },
                enabled = canAddImages,
                minHeight = Dim.compactActionHeight,
                modifier = Modifier.fillMaxWidth()
            )

            DropdownMenu(
                expanded = expanded && canAddImages,
                onDismissRequest = { expanded = false }
            ) {
                DropdownMenuItem(
                    text = { Text("Galeria de fotos") },
                    onClick = {
                        expanded = false
                        onPickImages()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Explorar arquivos") },
                    onClick = {
                        expanded = false
                        onExploreImages()
                    }
                )
            }
        }
        Text(
            "${state.draft.images.size}/$MAX_IMAGES fotos",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun QuantityField(
    label: String,
    value: String,
    enabled: Boolean,
    error: String?,
    onChange: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val options = ListingFormRules.quantityOptions(label)

    val selected = options.firstOrNull {
        it.code == value
    }

    Column(Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { expanded = true },
                enabled = enabled,
                shape = RoundedCornerShape(Dim.fieldRadius),
                border = BorderStroke(
                    1.dp,
                    if (error != null) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier.fillMaxWidth().heightIn(min = Dim.compactActionHeight)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("$label: ${selected?.label ?: "Selecione"}", modifier = Modifier.weight(1f))
                    Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
                }
            }

            DropdownMenu(
                expanded = expanded && enabled,
                onDismissRequest = { expanded = false }
            ) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option.label) },
                        onClick = {
                            expanded = false
                            onChange(option.code)
                        }
                    )
                }
            }
        }

        error?.let {
            Text(
                text = it,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun ListingPhoto(
    image: ListingImageDraft,
    enabled: Boolean,
    loadRemoteImage: suspend (String) -> ByteArray,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier.height(160.dp).clip(RoundedCornerShape(Dim.fieldRadius))) {
        when (image) {
            is ListingImageDraft.Local -> {
                AsyncImage(
                    model = image.uri,
                    contentDescription = "Foto selecionada",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            is ListingImageDraft.Remote -> {
                var retry by remember(image.id) { mutableStateOf(0) }
                var failed by remember(image.id) { mutableStateOf(false) }

                val bytes by produceState<ByteArray?>(
                    initialValue = null,
                    key1 = image.storagePath,
                    key2 = retry
                ) {
                    failed = false
                    value = null
                    try {
                        value = loadRemoteImage(image.storagePath)
                    } catch (exception: CancellationException) {
                        throw exception
                    } catch (_: Exception) {
                        failed = true
                    }
                }

                when {
                    bytes != null -> AsyncImage(
                        model = bytes,
                        contentDescription = "Foto do anúncio",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )

                    failed -> TextButton(
                        onClick = { retry++ },
                        modifier = Modifier.align(Alignment.Center)
                    ) {
                        Text("Recarregar foto")
                    }

                    else -> CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }
        }

        Surface(
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.align(Alignment.TopStart)
        ) {
            IconButton(
                onClick = onRemove,
                enabled = enabled
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Remover esta foto"
                )
            }
        }
    }
}