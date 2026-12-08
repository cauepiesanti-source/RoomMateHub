package com.example.roommatehub.ui.session

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.example.roommatehub.data.TenantProfile
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import java.util.UUID
import com.example.roommatehub.data.OwnerProfile
enum class SessionAccountType {
    TENANT,
    OWNER
}

sealed interface SessionState {

    object Checking : SessionState

    data class Public(
        val startAtLogin: Boolean = false,
        val navigationKey: String = UUID.randomUUID().toString()
    ) : SessionState

    data class EmailVerificationRequired(
        val uid: String,
        val email: String,
        val deadlineMillis: Long?
    ) : SessionState

    data class Authenticated(
        val uid: String,
        val email: String,
        val accountType: SessionAccountType,
        val authenticatedWithPassword: Boolean = false,
        val navigationKey: String = UUID.randomUUID().toString()
    ) : SessionState

    data class Invalid(
        val message: String
    ) : SessionState

    data class Unavailable(
        val message: String
    ) : SessionState
}

class SessionViewModel : ViewModel() {

    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()

    var state: SessionState by mutableStateOf(SessionState.Checking)
        private set

    var verificationMessage by mutableStateOf<String?>(null)
        private set

    var sendingVerification by mutableStateOf(false)
        private set

    var resendAvailableAt by mutableStateOf(0L)
        private set

    private var sendOnNextPendingUid: String? = null

    private var passwordAuthenticatedUid: String? = null

    private var receivedInitialAuthState = false
    private var expectedUid: String? = null

    // Invalida callbacks de tentativas anteriores.
    private var attemptVersion = 0L

    private val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        if (!receivedInitialAuthState) {
            receivedInitialAuthState = true
            verifySession()
        } else {
            when (state) {
                is SessionState.Public,
                is SessionState.Invalid -> {
                    /*
                     * O cadastro autentica antes de gravar o perfil.
                     * A conclusão do cadastro ou o login explícito
                     * solicita a verificação da sessão.
                     */
                }

                else -> {
                    val currentUid = firebaseAuth.currentUser?.uid

                    if (currentUid != expectedUid) {
                        if (currentUid == null) {
                            invalidateSession(
                                "Sua sessão não está mais disponível. Entre novamente."
                            )
                        } else {
                            verifySession()
                        }
                    }
                }
            }
        }
    }

    init {
        auth.addAuthStateListener(authListener)
    }

    fun onPasswordAuthenticated(uid: String) {
        if (
            state !is SessionState.Public ||
            auth.currentUser?.uid != uid
        ) {
            return
        }

        passwordAuthenticatedUid = uid
        verifySession()
    }

    fun onAccountCreated(uid: String) {
        if (
            state !is SessionState.Public ||
            auth.currentUser?.uid != uid
        ) {
            return
        }

        passwordAuthenticatedUid = uid
        sendOnNextPendingUid = uid

        verifySession()
    }

    fun resendVerification() {
        val pending =
            state as? SessionState.EmailVerificationRequired
                ?: return

        if (
            sendingVerification ||
            System.currentTimeMillis() < resendAvailableAt
        ) {
            return
        }

        sendVerification(pending.uid)
    }

    private fun sendVerification(uid: String) {
        val user = auth.currentUser ?: return

        if (user.uid != uid || sendingVerification) return

        val attempt = attemptVersion

        sendingVerification = true
        resendAvailableAt = System.currentTimeMillis() + 60_000L
        verificationMessage = null

        auth.setLanguageCode("pt-BR")

        user.sendEmailVerification()
            .addOnCompleteListener { task ->

                if (!isCurrentAttempt(attempt, uid)) {
                    return@addOnCompleteListener
                }

                sendingVerification = false

                verificationMessage = if (task.isSuccessful) {
                    "E-mail de confirmação enviado."
                } else {
                    "Não foi possível enviar o e-mail. " +
                            "Confira a conexão e tente reenviar."
                }
            }
    }

    private fun resetVerification() {
        verificationMessage = null
        sendingVerification = false
        resendAvailableAt = 0L
        sendOnNextPendingUid = null
    }

    fun verifySession() {
        if (state is SessionState.EmailVerificationRequired && sendingVerification) return

        val wasPending = state is SessionState.EmailVerificationRequired
        val attempt = ++attemptVersion
        val user = auth.currentUser

        if (
            expectedUid != null &&
            expectedUid != user?.uid
        ) {
            resetVerification()
        }

        sendingVerification = false

        if (user?.uid != passwordAuthenticatedUid) {
            passwordAuthenticatedUid = null
        }

        if (user == null) {
            resetVerification()
            expectedUid = null
            state = SessionState.Public()
            return
        }

        expectedUid = user.uid
        state = SessionState.Checking

        if (user.isAnonymous) {
            invalidateSession(
                "Esta sessão não corresponde a uma conta cadastrada."
            )
            return
        }

        val uid = user.uid

        user.reload()
            .addOnSuccessListener {

                if (!isCurrentAttempt(attempt, uid)) {
                    return@addOnSuccessListener
                }

                val refreshed = auth.currentUser
                    ?: return@addOnSuccessListener

                android.util.Log.d(
                    "EmailVerification",
                    "Email: ${refreshed.email} | " +
                            "Verificado: ${refreshed.isEmailVerified}"
                )

                if (!refreshed.isEmailVerified) {
                    if (wasPending) {
                        verificationMessage = "E-mail ainda não confirmado. Confira o link recebido."
                    }
                    loadPendingVerification(attempt, uid)
                    return@addOnSuccessListener
                }

                resetVerification()

                refreshSessionToken(attempt, uid)
            }
            .addOnFailureListener { error ->
                handleFailure(attempt, uid, error)
            }
    }

    private fun loadPendingVerification(
        attempt: Long,
        uid: String
    ) {
        firestore.collection("users")
            .document(uid)
            .get(Source.SERVER)
            .addOnSuccessListener { document ->

                if (!isCurrentAttempt(attempt, uid)) {
                    return@addOnSuccessListener
                }

                if (!document.exists()) {
                    invalidateSession(
                        "O cadastro não foi concluído. " +
                                "Aguarde a limpeza da conta não " +
                                "verificada e tente novamente."
                    )
                    return@addOnSuccessListener
                }

                val user = auth.currentUser
                    ?: return@addOnSuccessListener

                val creation = user.metadata?.creationTimestamp

                state = SessionState.EmailVerificationRequired(
                    uid = uid,
                    email = user.email.orEmpty(),
                    deadlineMillis = creation
                        ?.takeIf { it > 0L }
                        ?.plus(30 * 60_000L)
                )

                if (sendOnNextPendingUid == uid) {
                    sendOnNextPendingUid = null
                    sendVerification(uid)
                }
            }
            .addOnFailureListener { error ->
                handleFailure(attempt, uid, error)
            }
    }

    private fun refreshSessionToken(
        attempt: Long,
        uid: String
    ) {
        val user = auth.currentUser

        if (!isCurrentAttempt(attempt, uid) || user == null) {
            return
        }

        user.getIdToken(true)
            .addOnSuccessListener {
                if (!isCurrentAttempt(attempt, uid)) {
                    return@addOnSuccessListener
                }

                loadAccountProfile(attempt, uid)
            }
            .addOnFailureListener { error ->
                handleFailure(attempt, uid, error)
            }
    }

    private fun loadAccountProfile(
        attempt: Long,
        uid: String
    ) {
        firestore.collection("users")
            .document(uid)
            .get(Source.SERVER)
            .addOnSuccessListener { document ->
                if (!isCurrentAttempt(attempt, uid)) {
                    return@addOnSuccessListener
                }

                if (!document.exists()) {
                    invalidateSession(
                        "Não foi encontrado um perfil associado à sua conta."
                    )
                    return@addOnSuccessListener
                }

                val accountType = when (
                    document.get("accountType") as? String
                ) {
                    "Tenant" -> SessionAccountType.TENANT

                    // Contrato para documentos de proprietário.
                    "Owner" -> SessionAccountType.OWNER

                    else -> null
                }

                if (accountType == null) {
                    invalidateSession(
                        "O tipo de perfil desta conta não é reconhecido."
                    )
                    return@addOnSuccessListener
                }

                if (accountType == SessionAccountType.TENANT) {
                    val profileResult = runCatching {
                        TenantProfile.fromDocument(document)
                    }

                    if (profileResult.isFailure) {
                        invalidateSession(
                            "O perfil de inquilino está incompleto ou incompatível."
                        )
                        return@addOnSuccessListener
                    }
                }

                if (accountType == SessionAccountType.OWNER) {
                    val profileResult = runCatching {
                        OwnerProfile.fromDocument(document)
                    }

                    if (profileResult.isFailure) {
                        invalidateSession(
                            "O perfil de proprietário está incompleto ou incompatível."
                        )
                        return@addOnSuccessListener
                    }
                }

                val currentUser = auth.currentUser

                if (currentUser?.uid != uid) {
                    return@addOnSuccessListener
                }

                state = SessionState.Authenticated(
                    uid = uid,
                    email = currentUser.email.orEmpty(),
                    accountType = accountType,
                    authenticatedWithPassword = passwordAuthenticatedUid == uid
                )
            }
            .addOnFailureListener { error ->
                handleFailure(attempt, uid, error)
            }
    }

    private fun isCurrentAttempt(
        attempt: Long,
        uid: String
    ): Boolean {
        return attempt == attemptVersion &&
                auth.currentUser?.uid == uid
    }

    private fun handleFailure(
        attempt: Long,
        uid: String,
        error: Exception
    ) {
        if (attempt != attemptVersion) {
            return
        }

        if (auth.currentUser == null) {
            invalidateSession(
                "Sua sessão não está mais disponível. Entre novamente."
            )
            return
        }

        if (auth.currentUser?.uid != uid) {
            return
        }

        val authCode = (error as? FirebaseAuthException)?.errorCode

        val invalidSession =
            error is FirebaseAuthInvalidUserException ||
                    authCode in setOf(
                "ERROR_USER_DISABLED",
                "ERROR_USER_NOT_FOUND",
                "ERROR_INVALID_USER_TOKEN",
                "ERROR_USER_TOKEN_EXPIRED"
            )

        if (invalidSession) {
            invalidateSession(
                "Sua sessão expirou ou a conta não está mais disponível. " +
                        "Entre novamente."
            )
        } else {
            /*
             * Falha de conexão, indisponibilidade, permissão ou outro erro
             * não comprovam que a sessão deva ser apagada.
             *
             * A interface protegida continua bloqueada.
             */
            state = SessionState.Unavailable(
                "Não foi possível verificar a sessão e carregar o perfil. " +
                        "Verifique a conexão e tente novamente. " +
                        "Se o problema persistir, o acesso ao perfil precisa ser verificado."
            )
        }
    }

    private fun invalidateSession(message: String) {

        resetVerification()
        passwordAuthenticatedUid = null
        attemptVersion++
        expectedUid = null

        // Define o estado antes de signOut para preservar a mensagem.
        state = SessionState.Invalid(message)
        auth.signOut()
    }

    fun openLogin() {
        signOut(startAtLogin = true)
    }

    fun signOut(startAtLogin: Boolean = false) {
        resetVerification()
        passwordAuthenticatedUid = null
        attemptVersion++
        expectedUid = null

        // Uma nova chave impede reaproveitar o histórico da sessão anterior.
        state = SessionState.Public(startAtLogin = startAtLogin)
        auth.signOut()
    }

    override fun onCleared() {
        attemptVersion++
        auth.removeAuthStateListener(authListener)
        super.onCleared()
    }
}