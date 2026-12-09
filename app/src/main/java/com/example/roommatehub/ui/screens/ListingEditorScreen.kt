package com.example.roommatehub.ui.screens

import com.example.roommatehub.ui.theme.RoomMateDimensions as Dim
import com.example.roommatehub.ui.components.RoomMateFormLayout
import com.example.roommatehub.ui.components.RoomMateFormList
import com.example.roommatehub.ui.components.RoomMateScreenHeader
import com.example.roommatehub.ui.components.RoomMatePrimaryButton
import com.example.roommatehub.ui.components.RoomMateSecondaryButton

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.roommatehub.repository.ListingSavePhase
import com.example.roommatehub.repository.ListingSaveProgress
import com.example.roommatehub.ui.forms.listing.listingForm
import com.example.roommatehub.ui.forms.listing.rememberListingAddressController
import com.example.roommatehub.utils.MAX_IMAGES

@Composable
internal fun ListingEditorScreen(
    ownerId: String,
    listingId: String?,
    onBack: () -> Unit,
    onEditCreated: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current.applicationContext
    val factory = remember(ownerId, listingId, context) {
        ListingEditorViewModel.factory(
            ownerId = ownerId,
            listingId = listingId,
            resolver = context.contentResolver
        )
    }

    val vm: ListingEditorViewModel = viewModel(
        key = "listing:$ownerId:${listingId ?: "new"}",
        factory = factory
    )

    val address = rememberListingAddressController(vm.form)
    val focusManager = LocalFocusManager.current

    var confirmation by rememberSaveable {
        mutableStateOf<String?>(null)
    }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(MAX_IMAGES)
    ) {
        vm.addImages(it)
    }

    val filesPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) vm.addImages(uris)
    }

    val requestBack: () -> Unit = {
        if (!vm.blocked) {
            if (vm.form.hasUnsavedChanges && vm.savedListing == null) {
                confirmation = "leave"
            } else {
                address.invalidate()
                onBack()
            }
        }
    }

    BackHandler(onBack = requestBack)

    RoomMateFormLayout(modifier = modifier, onBack = requestBack, backEnabled = !vm.blocked) {

        if (vm.saving) {
            ListingSaveProgressPanel(vm.saveProgress)
        }

        when {
            vm.loading -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator()
                    Text("Carregando anúncio...")
                }
            }

            vm.loadError != null -> {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(requireNotNull(vm.loadError))
                    Button(onClick = vm::reload) {
                        Text("Tentar novamente")
                    }
                }
            }

            else -> {
                RoomMateFormList {
                    item(key = "form_header") {
                        RoomMateScreenHeader(
                            title = if (vm.editing) "Editar anúncio" else "Anunciar imóvel",
                            description = if (vm.editing) "Atualize os dados do seu imóvel."
                                else "Preencha as informações e adicione as fotos do imóvel."
                        )
                    }
                    val saved = vm.savedListing

                    if (saved != null) {
                        item {
                            Text(
                                if (vm.editing) "Anúncio atualizado."
                                else "Anúncio criado."
                            )
                            Text("ID: ${saved.id}")
                        }

                        if (!vm.editing) {
                            item {
                                Button(
                                    onClick = { onEditCreated(saved.id) },
                                    enabled = !vm.saving
                                ) {
                                    Text("Editar anúncio")
                                }
                            }
                        }

                        item {
                            Button(
                                onClick = onBack,
                                enabled = !vm.saving
                            ) {
                                Text("Voltar")
                            }
                        }
                    } else {
                        listingForm(
                            state = vm.form,
                            address = address,
                            enabled = vm.canEdit,
                            onPickImages = {
                                picker.launch(
                                    PickVisualMediaRequest(
                                        ActivityResultContracts
                                            .PickVisualMedia.ImageOnly
                                    )
                                )
                            },
                            onExploreImages = {
                                filesPicker.launch(arrayOf("image/*"))
                            },
                            loadRemoteImage = vm::loadImage
                        )

                        item {
                            RoomMatePrimaryButton(
                                text = if (vm.saving) "Salvando..."
                                    else if (vm.editing) "Atualizar anúncio"
                                    else "Criar anúncio",
                                onClick = {
                                    focusManager.clearFocus(force = true)
                                    address.invalidate()
                                    vm.save()
                                },
                                enabled = vm.canEdit &&
                                        (!vm.editing ||
                                                vm.form.hasUnsavedChanges),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        item {
                            RoomMateSecondaryButton(
                                text = if (vm.editing) "Descartar alterações"
                                    else "Limpar dados",
                                onClick = {
                                    focusManager.clearFocus(force = true)
                                    address.invalidate()
                                    vm.reset()
                                },
                                enabled = vm.canEdit,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    vm.message?.let { message ->
                        item { Text(message) }
                    }

                    if (vm.resultUnknown) {
                        item {
                            Button(
                                onClick = vm::verifyResult,
                                enabled = !vm.saving
                            ) {
                                Text("Verificar resultado")
                            }
                        }
                    }

                    if (vm.requiresReload) {
                        item {
                            Button(
                                onClick = { confirmation = "reload" },
                                enabled = !vm.blocked
                            ) {
                                Text("Recarregar anúncio")
                            }
                        }
                    }

                    if (vm.cleanupPending.isNotEmpty()) {
                        item {
                            Text(
                                "Há arquivos sem referência aguardando limpeza. " +
                                        "Isso não altera os dados já confirmados."
                            )
                            Text(
                                vm.cleanupPending.joinToString("\n"),
                                style = MaterialTheme.typography.bodySmall
                            )
                            OutlinedButton(
                                onClick = vm::retryCleanup,
                                enabled = !vm.blocked
                            ) {
                                Text("Tentar limpeza novamente")
                            }
                        }
                    }

                }
            }
        }
    }

    confirmation?.let { action ->
        AlertDialog(
            onDismissRequest = { confirmation = null },
            title = { Text("Descartar alterações?") },
            text = {
                Text(
                    if (action == "reload") {
                        "O rascunho será substituído pelos dados atuais do anúncio."
                    } else {
                        "As alterações ainda não confirmadas serão perdidas."
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmation = null
                        address.invalidate()
                        focusManager.clearFocus(force = true)

                        if (action == "reload") vm.reload()
                        else onBack()
                    }
                ) {
                    Text("Descartar")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmation = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun ListingSaveProgressPanel(progress: ListingSaveProgress?) {
    val completed = progress?.completedImages ?: 0
    val total = progress?.totalImages ?: 0
    val prepared = progress?.preparedImages ?: 0
    val compressing = progress?.phase == ListingSavePhase.COMPRESSING
    val current = (prepared + 1).coerceAtMost(total)
    val label = when (progress?.phase) {
        ListingSavePhase.VALIDATING -> "Validando e preparando anúncio..."
        ListingSavePhase.COMPRESSING -> if (prepared == total) {
            "Fotos preparadas."
        } else {
            "Comprimindo foto $current de $total..."
        }
        ListingSavePhase.UPLOADING -> if (completed == total) {
            "Fotos enviadas."
        } else {
            "Enviando fotos..."
        }
        ListingSavePhase.FINALIZING -> "Finalizando anúncio..."
        ListingSavePhase.RECOVERING -> "Verificando o resultado do salvamento..."
        null -> "Processando..."
    }
    val imagePhase = progress?.phase == ListingSavePhase.COMPRESSING ||
            progress?.phase == ListingSavePhase.UPLOADING

    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(Dim.cardRadius),
        modifier = Modifier.fillMaxWidth().padding(horizontal = Dim.screenPadding, vertical = Dim.smallSpacing)
    ) {
        Column(
            Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            if (imagePhase && total > 0) {
                LinearProgressIndicator(
                    progress = {
                        (if (compressing) prepared else completed).toFloat() / total.toFloat()
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            if (total > 0) {
                Text(
                    if (compressing) "$prepared de $total fotos preparadas"
                    else "$completed de $total fotos novas enviadas",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}
