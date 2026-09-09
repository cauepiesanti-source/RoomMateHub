package com.example.roommatehub.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.roommatehub.data.TenantProfile
import com.example.roommatehub.ui.forms.tenant.rememberTenantAddressController
import com.example.roommatehub.ui.forms.tenant.rememberTenantFormState
import com.example.roommatehub.ui.forms.tenant.tenantEditPersonalDataLabels
import com.example.roommatehub.ui.forms.tenant.tenantPersonalDataForm
import com.example.roommatehub.utils.Screens
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import java.util.concurrent.atomic.AtomicBoolean
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.platform.LocalFocusManager

@Composable
fun TenantEditPersonalDataScreen(
    navController: NavController,
    modifier: Modifier = Modifier
) {
    val auth = remember { FirebaseAuth.getInstance() }
    var user by remember { mutableStateOf(auth.currentUser) }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener {
            user = it.currentUser
        }

        auth.addAuthStateListener(listener)

        onDispose {
            auth.removeAuthStateListener(listener)
        }
    }

    val currentUser = user

    if (currentUser == null) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Entre na sua conta para editar o perfil.")

            Button(
                onClick = {
                    navController.navigate(Screens.LOGIN_SCREEN) {
                        popUpTo(Screens.TENANT_EDIT_PERSONAL_DATA_SCREEN) {
                            inclusive = true
                        }
                        launchSingleTop = true
                    }
                }
            ) {
                Text("Ir para login")
            }
        }
    } else {
        key(currentUser.uid) {
            TenantEditPersonalDataContent(
                navController = navController,
                userId = currentUser.uid,
                email = currentUser.email.orEmpty(),
                modifier = modifier
            )
        }
    }
}

@Composable
private fun TenantEditPersonalDataContent(
    navController: NavController,
    userId: String,
    email: String,
    modifier: Modifier
) {
    val auth = remember { FirebaseAuth.getInstance() }
    val firestore = remember { FirebaseFirestore.getInstance() }

    val form = rememberTenantFormState()
    val address = rememberTenantAddressController(form)
    val active = remember { AtomicBoolean(true) }
    val focusManager = LocalFocusManager.current

    var originalProfile by remember {
        mutableStateOf<TenantProfile?>(null)
    }
    var isLoading by remember { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var loadAttempt by remember { mutableStateOf(0) }
    var showDiscardDialog by remember { mutableStateOf(false) }

    DisposableEffect(active) {
        onDispose {
            active.set(false)
        }
    }

    DisposableEffect(firestore, userId, loadAttempt) {
        var cancelled = false

        isLoading = true
        loadError = null

        firestore.collection("users")
            .document(userId)
            .get(Source.SERVER)
            .addOnSuccessListener { document ->
                if (
                    !cancelled &&
                    active.get() &&
                    auth.currentUser?.uid == userId
                ) {
                    val result = runCatching {
                        require(document.exists()) {
                            "O perfil não foi encontrado."
                        }
                        require(document.getString("accountType") == "Tenant") {
                            "Este perfil não é de inquilino."
                        }

                        TenantProfile.fromDocument(document)
                    }

                    result.onSuccess { profile ->
                        address.invalidate()
                        form.restore(profile)
                        form["Email"] = email

                        originalProfile = profile
                        isLoading = false
                    }.onFailure {
                        loadError =
                            "Não foi possível carregar o perfil. " +
                                    "O documento está ausente, incompleto ou incompatível."
                        isLoading = false
                    }
                }
            }
            .addOnFailureListener {
                if (
                    !cancelled &&
                    active.get() &&
                    auth.currentUser?.uid == userId
                ) {
                    loadError =
                        "Não foi possível carregar o perfil. " +
                                "Verifique a conexão e tente novamente."
                    isLoading = false
                }
            }

        onDispose {
            cancelled = true
        }
    }

    val hasUnsavedChanges = originalProfile?.let { original ->
        form.toProfile() != original
    } ?: false

    val leaveScreen: () -> Unit = {
        address.invalidate()
        focusManager.clearFocus(force = true)

        if (!navController.popBackStack()) {
            navController.navigate(Screens.TENANT_MAIN_SCREEN) {
                launchSingleTop = true
            }
        }
    }

    val requestLeaveScreen: () -> Unit = {
        if (!isSaving) {
            if (hasUnsavedChanges) {
                showDiscardDialog = true
            } else {
                leaveScreen()
            }
        }
    }

    BackHandler {
        requestLeaveScreen()
    }

    Column(
        modifier = modifier.fillMaxSize()
    ) {
        Button(
            modifier = Modifier.padding(start = 15.dp, top = 30.dp),
            enabled = !isSaving,
            onClick = requestLeaveScreen
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Voltar"
            )
        }

        when {
            isLoading -> {
                Text(
                    text = "Carregando dados...",
                    modifier = Modifier.padding(16.dp)
                )
            }

            loadError != null -> {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(loadError.orEmpty())

                    Button(
                        onClick = {
                            isLoading = true
                            loadAttempt++
                        }
                    ) {
                        Text("Tentar novamente")
                    }
                }
            }

            originalProfile != null -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    tenantPersonalDataForm(
                        state = form,
                        onCepChanged = address::onCepChanged,
                        onSearchCep = address::searchCep,
                        isSearchingCep = address.isSearchingCep,
                        fieldLabels = tenantEditPersonalDataLabels,
                        readOnlyFields = setOf("Email")
                    )

                    item {
                        Button(
                            onClick = {
                                originalProfile?.let { original ->
                                    focusManager.clearFocus(force = true)
                                    address.invalidate()
                                    form.restore(original)
                                    message = null
                                }
                            },
                            enabled = !isSaving,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.Red
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Desfazer alterações")
                        }
                    }

                    item {
                        Button(
                            onClick = {
                                if (!isSaving) {
                                    if (
                                        form.hasInvalidFields(
                                            tenantEditPersonalDataLabels
                                        ) ||
                                        form.hasInvalidPreferences()
                                    ) {
                                        message =
                                            "Um ou mais campos estão com valores inválidos."
                                    } else if (auth.currentUser?.uid != userId) {
                                        message =
                                            "A sessão mudou. Entre novamente na sua conta."
                                    } else {
                                        // Impede resultados antigos de CEP/GPS
                                        // de alterar o formulário durante o envio.
                                        address.invalidate()

                                        val submittedProfile = form.toProfile()
                                        isSaving = true
                                        message = null

                                        firestore.collection("users")
                                            .document(userId)
                                            .update(submittedProfile.toUpdateFields())
                                            .addOnSuccessListener {
                                                if (
                                                    active.get() &&
                                                    auth.currentUser?.uid == userId
                                                ) {
                                                    isSaving = false
                                                    leaveScreen()
                                                }
                                            }
                                            .addOnFailureListener {
                                                if (
                                                    active.get() &&
                                                    auth.currentUser?.uid == userId
                                                ) {
                                                    isSaving = false
                                                    message =
                                                        "Não foi possível salvar as alterações. " +
                                                                "Tente novamente."
                                                }
                                            }
                                    }
                                }
                            },
                            enabled =
                                !isSaving && !address.isSearchingCep,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Confirmar alterações")
                        }
                    }
                }
            }
        }
    }

    if (showDiscardDialog) {
        DiscardTenantChangesDialog(
            onDismiss = {
                showDiscardDialog = false
            },
            onConfirm = {
                showDiscardDialog = false
                leaveScreen()
            }
        )
    }

    if (isSaving) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Salvando alterações") },
            text = { Text("Aguarde a conclusão do salvamento.") },
            confirmButton = {}
        )
    }

    message?.let { currentMessage ->
        TenantEditMessageDialog(
            title = "Edição do perfil",
            message = currentMessage,
            onDismiss = { message = null }
        )
    }

    address.errorMessage?.let { currentMessage ->
        TenantEditMessageDialog(
            title = "Não foi possível buscar o CEP",
            message = currentMessage,
            onDismiss = { address.errorMessage = null }
        )
    }
}

@Composable
private fun TenantEditMessageDialog(
    title: String,
    message: String,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("Entendi")
            }
        }
    )
}

@Composable
private fun DiscardTenantChangesDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Descartar alterações?")
        },
        text = {
            Text("As alterações não confirmadas serão perdidas.")
        },
        confirmButton = {
            Button(onClick = onConfirm) {
                Text("Descartar")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}