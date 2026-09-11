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
                     * O cadastro autentica o usuário antes de gravar o perfil
                     * e depois executa signOut().
                     *
                     * Enquanto o fluxo público está aberto, o login explícito
                     * é quem solicita verifySession() após autenticar.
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

    fun verifySession() {
        val attempt = ++attemptVersion
        val user = auth.currentUser

        if (user?.uid != passwordAuthenticatedUid) {
            passwordAuthenticatedUid = null
        }

        if (user == null) {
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

                refreshSessionToken(attempt, uid)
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