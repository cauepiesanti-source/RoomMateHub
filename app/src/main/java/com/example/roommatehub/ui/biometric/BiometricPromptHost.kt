package com.example.roommatehub.ui.biometric

import androidx.biometric.BiometricPrompt
import androidx.compose.runtime.snapshotFlow
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.roommatehub.ui.session.SessionState
import com.example.roommatehub.ui.session.SessionViewModel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

class BiometricPromptHost(
    private val activity: FragmentActivity,
    private val biometricViewModel: BiometricGateViewModel,
    private val sessionViewModel: SessionViewModel
) {

    private fun currentSession(): SessionState.Authenticated? =
        sessionViewModel.state as? SessionState.Authenticated

    private val prompt = BiometricPrompt(
        activity,
        ContextCompat.getMainExecutor(activity),
        object : BiometricPrompt.AuthenticationCallback() {

            override fun onAuthenticationSucceeded(
                result: BiometricPrompt.AuthenticationResult
            ) {
                biometricViewModel.authenticationSucceeded(
                    currentSession()
                )
            }

            override fun onAuthenticationFailed() {
                biometricViewModel.authenticationFailed(
                    currentSession()
                )
            }

            override fun onAuthenticationError(
                errorCode: Int,
                errString: CharSequence
            ) {
                biometricViewModel.authenticationError(
                    code = errorCode,
                    systemMessage = errString.toString(),
                    currentSession = currentSession()
                )
            }
        }
    )

    init {
        /*
         * Observa a identidade/sessão mesmo quando a Activity não está
         * RESUMED. A coroutine termina quando a Activity é destruída.
         */
        activity.lifecycleScope.launch {
            snapshotFlow { sessionViewModel.state }
                .collect { sessionState ->
                    val authenticated =
                        sessionState as? SessionState.Authenticated

                    biometricViewModel.bindSession(authenticated)

                    val pending = biometricViewModel.pendingRequest

                    if (
                        pending?.started == true &&
                        pending.sessionKey != authenticated?.navigationKey
                    ) {
                        prompt.cancelAuthentication()
                    }
                }
        }

        /*
         * Apenas abre um novo prompt quando a Activity está RESUMED.
         * claimRequest impede repetição na rotação ou recomposição.
         */
        activity.lifecycleScope.launch {
            activity.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                snapshotFlow { biometricViewModel.pendingRequest }
                    .collect {
                        val request = biometricViewModel.claimRequest(
                            currentSession()
                        ) ?: return@collect

                        val info = BiometricPrompt.PromptInfo.Builder()
                            .setTitle(
                                when (request.purpose) {
                                    BiometricPurpose.UNLOCK ->
                                        "Desbloquear RoomMateHub"
                                    BiometricPurpose.ENABLE,
                                    BiometricPurpose.ENABLE_FOR_EDIT ->
                                        "Habilitar biometria"
                                }
                            )
                            .setSubtitle(
                                "Confirme sua identidade usando a biometria do aparelho."
                            )
                            .setAllowedAuthenticators(
                                BIOMETRIC_AUTHENTICATORS
                            )
                            .setNegativeButtonText("Cancelar")
                            .build()

                        try {
                            prompt.authenticate(info)
                        } catch (error: RuntimeException) {
                            biometricViewModel.promptLaunchFailed(
                                currentSession()
                            )
                        }
                    }
            }
        }
    }
}