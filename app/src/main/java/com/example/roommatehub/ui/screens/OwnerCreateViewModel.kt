package com.example.roommatehub.ui.screens

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.roommatehub.data.OwnerProfile
import com.example.roommatehub.ui.forms.owner.OwnerFormState
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

internal class OwnerCreateViewModel : ViewModel() {
    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()

    val form = OwnerFormState()

    private var submittedProfile: OwnerProfile? = null

    private var createdUid by mutableStateOf<String?>(null)

    val hasCreatedAccount: Boolean
        get() = createdUid != null

    var busy by mutableStateOf(false)
        private set

    var showConfirmation by mutableStateOf(false)
        private set

    var message by mutableStateOf<String?>(null)
        private set

    var completed by mutableStateOf(false)
        private set

    val completedUid: String?
        get() = if (completed) createdUid else null

    fun clearMessage() {
        message = null
    }

    fun clearForm() {
        if (!busy && !hasCreatedAccount) {
            form.clear()
            message = null
        }
    }

    fun requestCreation() {
        if (busy || completed) return

        if (hasCreatedAccount) {
            createOrRetryProfile()
        } else if (form.hasInvalidFields()) {
            message = "Um ou mais campos estão com valores inválidos."
        } else {
            showConfirmation = true
        }
    }

    fun dismissConfirmation() {
        if (!busy) showConfirmation = false
    }

    fun createOrRetryProfile() {
        if (busy || completed) return

        if (!hasCreatedAccount && form.hasInvalidFields()) {
            showConfirmation = false
            message = "Um ou mais campos estão com valores inválidos."
            return
        }

        val initialProfile = submittedProfile ?: form.toProfile()
        val password = if (hasCreatedAccount) null else form["Senha"]

        showConfirmation = false
        message = null
        busy = true

        viewModelScope.launch {
            try {
                if (!hasCreatedAccount) {
                    check(auth.currentUser == null) {
                        "Já existe uma conta autenticada."
                    }

                    val user = checkNotNull(
                        auth.createUserWithEmailAndPassword(
                            initialProfile.email,
                            checkNotNull(password)
                        ).await().user
                    ) {
                        "Não foi possível identificar a conta criada."
                    }

                    createdUid = user.uid
                    submittedProfile = initialProfile.copy(
                        email = user.email ?: initialProfile.email
                    )
                }

                val uid = checkNotNull(createdUid)
                val profile = checkNotNull(submittedProfile)

                check(auth.currentUser?.uid == uid) {
                    "A sessão de criação mudou."
                }

                val reference = firestore.collection("users").document(uid)

                // O retry não sobrescreve um perfil diferente nem
                // recria o usuário no Authentication.
                firestore.runTransaction { transaction ->
                    val existing = transaction.get(reference)

                    if (existing.exists()) {
                        check(OwnerProfile.fromDocument(existing) == profile) {
                            "Já existe um perfil diferente para esta conta."
                        }
                    } else {
                        transaction.set(
                            reference,
                            profile.toDocumentFields() + mapOf(
                                "accountType" to "Owner",
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }

                    Unit
                }.await()

                check(auth.currentUser?.uid == uid) {
                    "A sessão mudou durante o cadastro."
                }

                // Mantém a sessão para a confirmação do e-mail.
                form.clear()
                completed = true
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                message = if (hasCreatedAccount) {
                    "A conta foi criada no Authentication, mas o perfil " +
                            "não foi concluído. Use “Tentar salvar perfil”. " +
                            "Não tente criar outra conta com o mesmo email."
                } else {
                    when (error) {
                        is FirebaseAuthUserCollisionException ->
                            "Este e-mail já possui uma conta."

                        is FirebaseAuthWeakPasswordException ->
                            "A senha não atende aos requisitos de segurança."

                        is FirebaseAuthInvalidCredentialsException ->
                            "O e-mail informado é inválido."

                        else ->
                            "Não foi possível criar a conta. " +
                                    "Verifique a conexão e tente novamente."
                    }
                }
            } finally {
                busy = false
            }
        }
    }

    fun leave() {
        if (busy) return

        if (
            createdUid != null &&
            auth.currentUser?.uid == createdUid
        ) {
            auth.signOut()
        }

        form.clear()
    }
}