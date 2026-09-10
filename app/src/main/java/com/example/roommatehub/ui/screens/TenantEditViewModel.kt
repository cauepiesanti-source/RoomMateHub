package com.example.roommatehub.ui.screens

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.roommatehub.data.TenantProfile
import com.example.roommatehub.ui.biometric.BiometricGateViewModel
import com.example.roommatehub.ui.biometric.PreparedBiometricChange
import com.example.roommatehub.ui.forms.tenant.TenantFormState
import com.example.roommatehub.ui.forms.tenant.tenantEditPersonalDataLabels
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

internal class TenantEditViewModel : ViewModel() {

    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()

    val form = TenantFormState()

    private var initialized = false
    private lateinit var userId: String
    private lateinit var email: String
    private lateinit var sessionKey: String
    private lateinit var biometrics: BiometricGateViewModel

    var originalProfile by mutableStateOf<TenantProfile?>(null)
        private set

    var originalBiometric by mutableStateOf<Boolean?>(null)
        private set

    var biometricDraft by mutableStateOf(false)
        private set

    var isLoading by mutableStateOf(true)
        private set

    var loadError by mutableStateOf<String?>(null)
        private set

    var message by mutableStateOf<String?>(null)
        private set

    var savingMessage by mutableStateOf<String?>(null)
        private set

    var showDisableConfirmation by mutableStateOf(false)
        private set

    var saveCompleted by mutableStateOf(false)
        private set

    val isSaving: Boolean
        get() = savingMessage != null

    val hasBiometricChanges: Boolean
        get() = originalBiometric?.let {
            biometricDraft != it
        } ?: false

    val hasUnsavedChanges: Boolean
        get() =
            originalProfile?.let { form.toProfile() != it } == true ||
                    hasBiometricChanges

    fun initialize(
        uid: String,
        accountEmail: String,
        biometricViewModel: BiometricGateViewModel
    ) {
        if (initialized) {
            return
        }

        val key = biometricViewModel.state.sessionKey ?: return

        initialized = true
        userId = uid
        email = accountEmail
        sessionKey = key
        biometrics = biometricViewModel

        viewModelScope.launch {
            snapshotFlow { biometrics.state }
                .collect { biometricState ->
                    if (
                        originalBiometric == null &&
                        biometricState.sessionKey == sessionKey &&
                        biometricState.preferenceKnown &&
                        !biometricState.loading &&
                        !biometricState.saving
                    ) {
                        originalBiometric = biometricState.enabled
                        biometricDraft = biometricState.enabled
                    }
                }
        }

        loadProfile()
    }

    fun loadProfile() {
        if (!initialized || isSaving) {
            return
        }

        isLoading = true
        loadError = null

        viewModelScope.launch {
            try {
                checkSession()

                val document = firestore.collection("users")
                    .document(userId)
                    .get(Source.SERVER)
                    .await()

                checkSession()

                require(document.exists()) {
                    "O perfil não foi encontrado."
                }
                require(document.getString("accountType") == "Tenant") {
                    "Este perfil não é de inquilino."
                }

                val profile = TenantProfile.fromDocument(document)

                form.restore(profile)
                form["Email"] = email
                originalProfile = profile
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                loadError =
                    "Não foi possível carregar o perfil. " +
                            "Verifique a conexão e a integridade dos dados."
            } finally {
                isLoading = false
            }
        }
    }

    fun updateBiometricDraft(value: Boolean) {
        if (
            isSaving ||
            originalBiometric == null ||
            biometrics.state.loading ||
            biometrics.state.saving ||
            biometrics.pendingRequest != null ||
            biometrics.editInProgress
        ) {
            return
        }

        biometricDraft = value
        message = null
    }

    fun undoChanges() {
        if (isSaving) {
            return
        }

        originalProfile?.let(form::restore)
        originalBiometric?.let { biometricDraft = it }
        message = null
    }

    fun requestSave() {
        if (!validateBeforeSave()) {
            return
        }

        if (originalBiometric == true && !biometricDraft) {
            showDisableConfirmation = true
        } else {
            save()
        }
    }

    fun cancelDisableConfirmation() {
        showDisableConfirmation = false
    }

    fun confirmDisableAndSave() {
        showDisableConfirmation = false

        if (validateBeforeSave()) {
            save()
        }
    }

    fun clearMessage() {
        message = null
    }

    fun consumeSaveCompleted() {
        saveCompleted = false
    }

    private fun validateBeforeSave(): Boolean {
        if (!initialized || isSaving || originalProfile == null) {
            return false
        }

        if (
            form.hasInvalidFields(tenantEditPersonalDataLabels) ||
            form.hasInvalidPreferences()
        ) {
            message = "Um ou mais campos estão com valores inválidos."
            return false
        }

        if (
            originalBiometric == null ||
            !biometrics.state.preferenceKnown ||
            biometrics.state.loading ||
            biometrics.state.saving ||
            biometrics.pendingRequest != null ||
            biometrics.editInProgress
        ) {
            message =
                "Aguarde a leitura ou a operação da preferência biométrica."
            return false
        }

        if (biometrics.state.enabled != originalBiometric) {
            message =
                "A preferência biométrica mudou fora desta edição. " +
                        "Saia e abra a tela novamente para atualizá-la."
            return false
        }

        return try {
            checkSession()
            true
        } catch (error: Exception) {
            message = error.message
            false
        }
    }

    private fun save() {
        val submittedProfile = form.toProfile()
        val submittedBiometric = biometricDraft
        val originalPreference = originalBiometric ?: return
        val biometricChanged = submittedBiometric != originalPreference

        message = null
        savingMessage = "Preparando confirmação..."

        viewModelScope.launch {
            var prepared: PreparedBiometricChange? = null
            var personalStepCompleted = false

            try {
                checkSession()

                if (biometricChanged) {
                    savingMessage = if (submittedBiometric) {
                        "Confirme a ativação no diálogo biométrico do Android."
                    } else {
                        "Preparando alteração da preferência..."
                    }

                    prepared = biometrics.prepareEditChange(
                        expectedSessionKey = sessionKey,
                        original = originalPreference,
                        target = submittedBiometric
                    )
                }

                checkSession()

                if (submittedProfile != originalProfile) {
                    savingMessage = "Salvando dados pessoais..."

                    firestore.collection("users")
                        .document(userId)
                        .update(submittedProfile.toUpdateFields())
                        .await()

                    checkSession()

                    // Nova referência do que efetivamente foi salvo.
                    originalProfile = submittedProfile
                }

                personalStepCompleted = true

                prepared?.let { change ->
                    checkSession()
                    savingMessage = "Salvando preferência biométrica..."

                    biometrics.commitEditChange(change)

                    originalBiometric = submittedBiometric
                }

                saveCompleted = true
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                message = if (personalStepCompleted && biometricChanged) {
                    "Os dados pessoais estão salvos, mas a alteração " +
                            "biométrica não foi concluída. " +
                            "Ela continua pendente. Tente confirmar novamente.\n\n" +
                            error.message.orEmpty()
                } else {
                    "Não foi possível concluir a confirmação. " +
                            "A preferência biométrica não foi alterada.\n\n" +
                            error.message.orEmpty()
                }
            } finally {
                prepared?.let(biometrics::releaseEditChange)
                savingMessage = null
            }
        }
    }

    private fun checkSession() {
        check(
            auth.currentUser?.uid == userId &&
                    biometrics.state.sessionKey == sessionKey
        ) {
            "A sessão mudou. Entre novamente na sua conta."
        }
    }
}