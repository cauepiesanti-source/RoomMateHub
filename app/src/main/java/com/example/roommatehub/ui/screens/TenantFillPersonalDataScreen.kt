package com.example.roommatehub.ui.screens

import androidx.compose.material3.MaterialTheme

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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.roommatehub.ui.forms.tenant.rememberTenantAddressController
import com.example.roommatehub.ui.forms.tenant.rememberTenantFormState
import com.example.roommatehub.ui.forms.tenant.tenantPersonalDataForm
import com.example.roommatehub.ui.forms.tenant.tenantPersonalDataLabels as personalDataLabels
import com.example.roommatehub.ui.theme.RoomMateHubTheme
import com.example.roommatehub.utils.Screens
import com.example.roommatehub.utils.components.AccountCreationConfirmationDialog
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

private const val TENANT_ACCOUNT_TYPE = "Tenant"

@Composable
fun TenantFillPersonalDataScreen(
    navController: NavController,
    modifier: Modifier = Modifier,
    onRegistered: (String) -> Unit = {}
) {

    val form = rememberTenantFormState()
    val address = rememberTenantAddressController(form)

    val personalDataValues = form.personalDataValues

    var showCreateAccountDialog by remember {
        mutableStateOf(false)
    }
    var showInvalidFieldsDialog by remember {
        mutableStateOf(false)
    }
    var isCreatingAccount by remember {
        mutableStateOf(false)
    }
    var authErrorMessage by remember {
        mutableStateOf<String?>(null)
    }

    val auth = FirebaseAuth.getInstance()
    val firestore = FirebaseFirestore.getInstance()

    val clearForm: () -> Unit = {
        form.clear()
    }

    val hasInvalidFields = form.hasInvalidFields()
    val hasInvalidPreferences = form.hasInvalidPreferences()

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
            tenantPersonalDataForm(
                state = form,
                onCepChanged = address::onCepChanged,
                onSearchCep = address::searchCep,
                isSearchingCep = address.isSearchingCep
            )

            item {
                Button(
                    onClick = clearForm,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError

                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Limpar")
                }
            }

            item {
                Button(
                    onClick = {
                        if (hasInvalidFields || hasInvalidPreferences) {
                            showInvalidFieldsDialog = true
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
                    if (!isCreatingAccount) {
                        isCreatingAccount = true

                        val email = personalDataValues[
                            personalDataLabels.indexOf("Email")
                        ].value

                        val password = personalDataValues[
                            personalDataLabels.indexOf("Senha")
                        ].value

                        auth.createUserWithEmailAndPassword(email, password)
                            .addOnCompleteListener { authTask ->
                                if (authTask.isSuccessful) {
                                    val userId = authTask.result.user?.uid

                                    if (userId == null) {
                                        isCreatingAccount = false
                                        authErrorMessage =
                                            "Não foi possível identificar a conta criada."

                                        return@addOnCompleteListener
                                    }

                                    val tenantData = hashMapOf<String, Any>().apply {
                                        putAll(form.toProfile().toDocumentFields())
                                        put("accountType", TENANT_ACCOUNT_TYPE)
                                        put("createdAt", FieldValue.serverTimestamp())
                                        put("updatedAt", FieldValue.serverTimestamp())
                                    }

                                    firestore.collection("users")
                                        .document(userId)
                                        .set(tenantData)
                                        .addOnSuccessListener {
                                            isCreatingAccount = false
                                            showCreateAccountDialog = false

                                            // Mantém a sessão para verificar o e-mail.
                                            onRegistered(userId)
                                        }
                                        .addOnFailureListener {
                                            isCreatingAccount = false
                                            showCreateAccountDialog = false

                                            auth.signOut()

                                            authErrorMessage =
                                                "A conta foi criada, mas não foi possível " +
                                                "salvar o perfil. Tente entrar novamente. " +
                                                "Se o perfil não existir, aguarde a limpeza " +
                                                "do cadastro e tente novamente."
                                        }
                                } else {
                                    isCreatingAccount = false

                                    authErrorMessage = when (authTask.exception) {
                                        is FirebaseAuthUserCollisionException ->
                                            "Este e-mail já possui uma conta."

                                        is FirebaseAuthWeakPasswordException ->
                                            "A senha não atende aos requisitos de segurança."

                                        is FirebaseAuthInvalidCredentialsException ->
                                            "O e-mail informado é inválido."

                                        else ->
                                            "Não foi possível criar a conta. Tente novamente."
                                    }
                                }
                            }
                    }
                }
            )
        }

        if (showInvalidFieldsDialog) {
            AlertDialog(
                onDismissRequest = {
                    showInvalidFieldsDialog = false
                },
                title = {
                    Text("Dados inválidos")
                },
                text = {
                    Text("Um ou mais campos estão com valores inválidos.")
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showInvalidFieldsDialog = false
                        }
                    ) {
                        Text("Entendi")
                    }
                }
            )
        }

        authErrorMessage?.let { message ->
            AlertDialog(
                onDismissRequest = {
                    authErrorMessage = null
                },
                title = {
                    Text("Erro ao criar conta")
                },
                text = {
                    Text(message)
                },
                confirmButton = {
                    Button(
                        onClick = {
                            authErrorMessage = null
                        }
                    ) {
                        Text("Entendi")
                    }
                }
            )
        }

        address.errorMessage?.let { message ->
            AlertDialog(
                onDismissRequest = {
                    address.errorMessage = null
                },
                title = {
                    Text("Não foi possível buscar o CEP")
                },
                text = {
                    Text(message)
                },
                confirmButton = {
                    Button(
                        onClick = {
                            address.errorMessage = null
                        }
                    ) {
                        Text("Entendi")
                    }
                }
            )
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
