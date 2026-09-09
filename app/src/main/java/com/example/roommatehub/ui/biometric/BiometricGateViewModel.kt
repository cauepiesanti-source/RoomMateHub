package com.example.roommatehub.ui.biometric

import android.app.Application
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.roommatehub.data.local.BiometricPreferences
import com.example.roommatehub.ui.session.SessionState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

internal const val BIOMETRIC_AUTHENTICATORS =
    BiometricManager.Authenticators.BIOMETRIC_STRONG

enum class BiometricPurpose {
    UNLOCK,
    ENABLE
}

data class BiometricRequest(
    val sessionKey: String,
    val purpose: BiometricPurpose,
    val started: Boolean = false
)

data class BiometricGateState(
    val sessionKey: String? = null,
    val loading: Boolean = true,
    val preferenceKnown: Boolean = false,
    val enabled: Boolean = false,
    val unlocked: Boolean = false,
    val saving: Boolean = false,
    val message: String? = null
)

class BiometricGateViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val preferences = BiometricPreferences(application)
    private val biometricManager = BiometricManager.from(application)

    private var session: SessionState.Authenticated? = null
    private var readJob: Job? = null

    var state by mutableStateOf(BiometricGateState())
        private set

    var pendingRequest by mutableStateOf<BiometricRequest?>(null)
        private set

    fun bindSession(newSession: SessionState.Authenticated?) {
        if (session?.navigationKey == newSession?.navigationKey) {
            return
        }

        readJob?.cancel()
        session = newSession

        /*
         * Uma operação já iniciada aguarda seu callback terminal.
         * Não substituímos seu contexto pelo de outra conta.
         */
        if (pendingRequest?.started != true) {
            pendingRequest = null
        }

        state = BiometricGateState(
            sessionKey = newSession?.navigationKey,
            loading = newSession != null
        )

        if (newSession != null) {
            readPreference()
        }
    }

    fun readPreference() {
        val currentSession = session ?: return

        if (state.saving) {
            return
        }

        readJob?.cancel()

        val key = currentSession.navigationKey
        val wasUnlocked = state.unlocked

        state = state.copy(
            loading = true,
            message = null
        )

        readJob = viewModelScope.launch {
            try {
                val enabled = preferences.isEnabled(currentSession.uid)

                if (session?.navigationKey != key) {
                    return@launch
                }

                val unlocked =
                    wasUnlocked ||
                            currentSession.authenticatedWithPassword ||
                            !enabled

                state = state.copy(
                    loading = false,
                    preferenceKnown = true,
                    enabled = enabled,
                    unlocked = unlocked
                )

                if (!unlocked) {
                    requestUnlock()
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                if (session?.navigationKey != key) {
                    return@launch
                }

                state = state.copy(
                    loading = false,
                    preferenceKnown = false,
                    /*
                     * A senha acabou de autenticar a conta no Firebase.
                     * Esse caso não depende de um bypass persistido.
                     */
                    unlocked =
                        wasUnlocked ||
                                currentSession.authenticatedWithPassword,
                    message =
                        "Não foi possível ler a preferência biométrica. " +
                                "Tente novamente ou entre com sua senha."
                )
            }
        }
    }

    fun requestUnlock() {
        if (
            state.loading ||
            !state.preferenceKnown ||
            !state.enabled ||
            state.unlocked
        ) {
            return
        }

        requestAuthentication(BiometricPurpose.UNLOCK)
    }

    fun requestEnable() {
        if (
            !state.unlocked ||
            !state.preferenceKnown ||
            state.enabled ||
            state.loading
        ) {
            return
        }

        requestAuthentication(BiometricPurpose.ENABLE)
    }

    private fun requestAuthentication(purpose: BiometricPurpose) {
        val currentSession = session ?: return

        if (pendingRequest != null || state.saving) {
            return
        }

        val availability = biometricManager.canAuthenticate(
            BIOMETRIC_AUTHENTICATORS
        )

        if (availability != BiometricManager.BIOMETRIC_SUCCESS) {
            state = state.copy(
                message = availabilityMessage(availability)
            )
            return
        }

        state = state.copy(message = null)

        pendingRequest = BiometricRequest(
            sessionKey = currentSession.navigationKey,
            purpose = purpose
        )
    }

    fun claimRequest(
        currentSession: SessionState.Authenticated?
    ): BiometricRequest? {
        val request = pendingRequest ?: return null

        if (
            request.started ||
            !matchesCurrentSession(request, currentSession)
        ) {
            return null
        }

        pendingRequest = request.copy(started = true)
        return request
    }

    fun authenticationSucceeded(
        currentSession: SessionState.Authenticated?
    ) {
        val request = pendingRequest ?: return
        pendingRequest = null

        if (!matchesCurrentSession(request, currentSession)) {
            return
        }

        when (request.purpose) {
            BiometricPurpose.UNLOCK -> {
                state = state.copy(
                    unlocked = true,
                    message = null
                )
            }

            BiometricPurpose.ENABLE -> {
                persistPreference(enabled = true)
            }
        }
    }

    fun authenticationFailed(
        currentSession: SessionState.Authenticated?
    ) {
        val request = pendingRequest ?: return

        if (!matchesCurrentSession(request, currentSession)) {
            return
        }

        /*
         * Não é um resultado terminal.
         * O prompt permanece aberto e pode aceitar outra tentativa.
         */
        state = state.copy(
            message = "Biometria não reconhecida. Tente novamente."
        )
    }

    fun authenticationError(
        code: Int,
        systemMessage: String,
        currentSession: SessionState.Authenticated?
    ) {
        val request = pendingRequest ?: return
        pendingRequest = null

        if (!matchesCurrentSession(request, currentSession)) {
            return
        }

        state = state.copy(
            message = when (code) {
                BiometricPrompt.ERROR_NEGATIVE_BUTTON,
                BiometricPrompt.ERROR_USER_CANCELED,
                BiometricPrompt.ERROR_CANCELED ->
                    "Autenticação cancelada."

                BiometricPrompt.ERROR_LOCKOUT ->
                    "Muitas tentativas. Aguarde antes de tentar novamente " +
                            "ou entre com sua senha."

                BiometricPrompt.ERROR_LOCKOUT_PERMANENT ->
                    "A biometria foi bloqueada pelo Android. " +
                            "Entre com sua senha e verifique o bloqueio nas " +
                            "configurações do aparelho."

                BiometricPrompt.ERROR_HW_UNAVAILABLE ->
                    "O sensor está temporariamente indisponível."

                BiometricPrompt.ERROR_HW_NOT_PRESENT ->
                    "Não há sensor compatível com a biometria exigida."

                BiometricPrompt.ERROR_NO_BIOMETRICS ->
                    "Não há biometria cadastrada no aparelho."

                BiometricPrompt.ERROR_SECURITY_UPDATE_REQUIRED ->
                    "O Android exige uma atualização de segurança " +
                            "para usar esta biometria."

                BiometricPrompt.ERROR_TIMEOUT ->
                    "O tempo para autenticar terminou. Tente novamente."

                else -> systemMessage.ifBlank {
                    "Não foi possível autenticar. Tente novamente."
                }
            }
        )
    }

    fun promptLaunchFailed(
        currentSession: SessionState.Authenticated?
    ) {
        val request = pendingRequest ?: return
        pendingRequest = null

        if (!matchesCurrentSession(request, currentSession)) {
            return
        }

        state = state.copy(
            message =
                "Não foi possível iniciar a autenticação biométrica. " +
                        "A configuração pode ser incompatível ou indisponível."
        )
    }

    fun disableConfirmed() {
        if (
            !state.unlocked ||
            !state.preferenceKnown ||
            !state.enabled ||
            state.saving ||
            pendingRequest != null
        ) {
            return
        }

        persistPreference(enabled = false)
    }

    private fun persistPreference(enabled: Boolean) {
        val currentSession = session ?: return
        val key = currentSession.navigationKey

        state = state.copy(
            saving = true,
            message = null
        )

        viewModelScope.launch {
            try {
                preferences.setEnabled(currentSession.uid, enabled)

                if (session?.navigationKey != key) {
                    return@launch
                }

                /*
                 * Alterar a preferência não recria nem bloqueia o grafo
                 * da execução que já está autorizada.
                 */
                state = state.copy(
                    enabled = enabled,
                    saving = false,
                    message = if (enabled) {
                        "Biometria habilitada para esta conta neste aparelho."
                    } else {
                        "Biometria desabilitada para esta conta neste aparelho."
                    }
                )
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                if (session?.navigationKey != key) {
                    return@launch
                }

                state = state.copy(
                    saving = false,
                    message =
                        "Não foi possível salvar a preferência. Tente novamente."
                )
            }
        }
    }

    private fun matchesCurrentSession(
        request: BiometricRequest,
        currentSession: SessionState.Authenticated?
    ): Boolean {
        return request.sessionKey == session?.navigationKey &&
                request.sessionKey == currentSession?.navigationKey &&
                request.sessionKey == state.sessionKey
    }

    private fun availabilityMessage(code: Int): String {
        return when (code) {
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE ->
                "Este aparelho não possui biometria compatível " +
                        "com a segurança exigida."

            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED ->
                "Cadastre uma biometria compatível nas configurações do Android."

            BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE ->
                "O sensor biométrico está temporariamente indisponível."

            BiometricManager.BIOMETRIC_ERROR_SECURITY_UPDATE_REQUIRED ->
                "Atualize a segurança do Android para usar esta biometria."

            BiometricManager.BIOMETRIC_ERROR_UNSUPPORTED ->
                "Esta configuração biométrica não é compatível com o aparelho."

            else ->
                "Não foi possível confirmar a disponibilidade da biometria. " +
                        "Tente novamente ou use sua senha."
        }
    }
}