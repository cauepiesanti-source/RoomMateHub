package com.example.roommatehub.ui.screens

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.roommatehub.data.OwnerProfile
import com.example.roommatehub.ui.biometric.BiometricGateViewModel
import com.example.roommatehub.ui.biometric.PreparedBiometricChange
import com.example.roommatehub.ui.forms.owner.OwnerFormState
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

internal class OwnerEditViewModel : ViewModel() {
    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()

    val form = OwnerFormState()

    private var initialized = false
    private var loadJob: Job? = null
    private lateinit var userId: String
    private lateinit var email: String
    private lateinit var sessionKey: String
    private lateinit var biometrics: BiometricGateViewModel

    var originalProfile by mutableStateOf<OwnerProfile?>(null)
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
        get() = originalBiometric?.let { biometricDraft != it } ?: false

    val hasUnsavedChanges: Boolean
        get() =
            originalProfile?.let { form.toProfile() != it } == true ||
                    form.hasPasswordDraft ||
                    hasBiometricChanges

    private val biometricBusy: Boolean
        get() =
            biometrics.state.loading ||
                    biometrics.state.saving ||
                    biometrics.pendingRequest != null ||
                    biometrics.editInProgress ||
                    biometrics.offerVisible

    fun initialize(
        uid: String,
        accountEmail: String,
        biometricViewModel: BiometricGateViewModel
    ) {
        if (initialized) return
        val key = biometricViewModel.state.sessionKey ?: return

        initialized = true
        userId = uid
        email = accountEmail
        sessionKey = key
        biometrics = biometricViewModel

        viewModelScope.launch {
            snapshotFlow { biometrics.state }.collect { state ->
                if (
                    originalBiometric == null &&
                    state.sessionKey == sessionKey &&
                    state.preferenceKnown &&
                    !state.loading &&
                    !state.saving
                ) {
                    originalBiometric = state.enabled
                    biometricDraft = state.enabled
                }
            }
        }

        loadProfile()
    }

    fun loadProfile() {
        if (!initialized || isSaving || loadJob?.isActive == true) return

        isLoading = true
        loadError = null

        loadJob = viewModelScope.launch {
            try {
                checkSession()

                val document = firestore.collection("users")
                    .document(userId)
                    .get(Source.SERVER)
                    .await()

                checkSession()

                // O email exibido continua vindo da identidade autenticada.
                val profile = OwnerProfile.fromDocument(document).copy(
                    email = email
                )

                form.restore(profile)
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
            !initialized ||
            isSaving ||
            originalBiometric == null ||
            biometricBusy
        ) return

        biometricDraft = value
        message = null
    }

    fun undoChanges() {
        if (isSaving) return
        originalProfile?.let(form::restore)
        originalBiometric?.let { biometricDraft = it }
        message = null
    }

    fun requestSave() {
        if (!validateBeforeSave()) return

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
        if (validateBeforeSave()) save()
    }

    fun clearMessage() {
        message = null
    }

    fun consumeSaveCompleted() {
        saveCompleted = false
    }

    private fun validateBeforeSave(): Boolean {
        if (
            !initialized ||
            isSaving ||
            isLoading ||
            originalProfile == null
        ) return false

        if (form.hasInvalidFields(passwordOptional = true)) {
            message = "Um ou mais campos estão com valores inválidos."
            return false
        }

        if (
            originalBiometric == null ||
            !biometrics.state.preferenceKnown ||
            biometricBusy
        ) {
            message = "Aguarde a leitura ou operação da preferência biométrica."
            return false
        }

        if (biometrics.state.enabled != originalBiometric) {
            message =
                "A preferência biométrica mudou fora desta edição. " +
                        "Saia e abra a tela novamente."
            return false
        }

        return try {
            checkSession()
            true
        } catch (error: Exception) {
            message = "A sessão mudou. Entre novamente na sua conta."
            false
        }
    }

    private fun save() {
        val submittedProfile = form.toProfile()
        val submittedBiometric = biometricDraft
        val originalPreference = originalBiometric ?: return
        val submittedPassword = form["Senha"]
        val biometricChanged = submittedBiometric != originalPreference

        message = null
        savingMessage = "Preparando confirmação..."

        viewModelScope.launch {
            var prepared: PreparedBiometricChange? = null
            var passwordSaved = false
            var profileSaved = false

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

                if (submittedPassword.isNotEmpty()) {
                    savingMessage = "Alterando senha no Authentication..."

                    val user = checkNotNull(auth.currentUser)
                    user.updatePassword(submittedPassword).await()

                    passwordSaved = true
                    checkSession()
                    form.clearPasswords()
                }

                if (submittedProfile != originalProfile) {
                    savingMessage = "Salvando dados pessoais..."

                    val reference = firestore.collection("users")
                        .document(userId)
                    val fields = submittedProfile.toUpdateFields()

                    firestore.runTransaction { transaction ->
                        val document = transaction.get(reference)
                        check(
                            document.exists() &&
                                    document.getString("accountType") == "Owner"
                        ) {
                            "O perfil Owner não está disponível."
                        }
                        transaction.update(reference, fields)
                        Unit
                    }.await()

                    profileSaved = true
                    checkSession()
                    originalProfile = submittedProfile
                }

                prepared?.let {
                    checkSession()
                    savingMessage = "Salvando preferência biométrica..."
                    biometrics.commitEditChange(it)
                    originalBiometric = submittedBiometric
                }

                saveCompleted = true
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                val reason = when (error) {
                    is FirebaseAuthRecentLoginRequiredException ->
                        "Para alterar a senha, saia da conta pelo menu " +
                                "e entre novamente com a senha atual. " +
                                "Depois reabra a edição."

                    is FirebaseAuthWeakPasswordException ->
                        "A nova senha não atende à política do Firebase."

                    is FirebaseNetworkException ->
                        "Verifique a conexão e tente novamente."

                    is IllegalStateException ->
                        error.message ?: "A operação não está disponível."

                    else ->
                        "Não foi possível concluir. Tente novamente."
                }

                message = buildString {
                    if (passwordSaved) {
                        append("A senha já foi alterada no Authentication. ")
                    }
                    if (profileSaved) {
                        append("Os dados pessoais já foram salvos. ")
                    }
                    if (passwordSaved || profileSaved) {
                        append("As demais alterações continuam pendentes.\n\n")
                    }
                    append(reason)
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