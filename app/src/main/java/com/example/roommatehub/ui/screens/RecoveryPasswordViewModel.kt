package com.example.roommatehub.ui.screens

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.example.roommatehub.utils.MAX_EMAIL_ADD_LENGTH
import com.example.roommatehub.utils.acceptsAuthInput
import com.example.roommatehub.utils.validateAccountEmail
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidUserException

internal sealed interface PasswordResetState {
    object Idle : PasswordResetState
    object Sending : PasswordResetState
    object Success : PasswordResetState

    data class Error(
        val message: String,
        val inputError: Boolean = false
    ) : PasswordResetState
}

internal class RecoveryPasswordViewModel : ViewModel() {

    private val auth = FirebaseAuth.getInstance()

    private var cleared = false

    var email by mutableStateOf("")
        private set

    var state by mutableStateOf<PasswordResetState>(
        PasswordResetState.Idle
    )
        private set

    fun updateEmail(value: String) {
        if (
            cleared ||
            state == PasswordResetState.Sending ||
            state == PasswordResetState.Success
        ) {
            return
        }

        if (
            acceptsAuthInput(
                value = value,
                maxLength = MAX_EMAIL_ADD_LENGTH
            )
        ) {
            email = value
            state = PasswordResetState.Idle
        }
    }

    fun sendResetEmail() {
        if (
            cleared ||
            state == PasswordResetState.Sending ||
            state == PasswordResetState.Success
        ) {
            return
        }

        val requestedEmail = email

        if (!validateAccountEmail(requestedEmail)) {
            state = PasswordResetState.Error(
                message = "Informe um e-mail válido.",
                inputError = true
            )
            return
        }

        state = PasswordResetState.Sending

        try {
            auth.setLanguageCode("pt")

            auth.sendPasswordResetEmail(requestedEmail)
                .addOnCompleteListener { task ->
                    if (!cleared) {
                        state = if (task.isSuccessful) {
                            PasswordResetState.Success
                        } else {
                            stateForFailure(task.exception)
                        }
                    }
                }
        } catch (exception: Exception) {
            if (!cleared) {
                state = stateForFailure(exception)
            }
        }
    }

    private fun stateForFailure(
        exception: Exception?
    ): PasswordResetState {
        val errorCode =
            (exception as? FirebaseAuthException)?.errorCode

        return when {
            exception is FirebaseAuthInvalidUserException ||
                    errorCode == "ERROR_USER_NOT_FOUND" ||
                    errorCode == "ERROR_USER_DISABLED" -> {
                // Mantém a resposta neutra também em configurações
                // que ainda retornem erros sobre a existência da conta.
                PasswordResetState.Success
            }

            errorCode == "ERROR_INVALID_EMAIL" -> {
                PasswordResetState.Error(
                    message = "Informe um e-mail válido.",
                    inputError = true
                )
            }

            exception is FirebaseNetworkException -> {
                PasswordResetState.Error(
                    message =
                        "Não foi possível concluir a solicitação. " +
                                "Verifique a conexão e tente novamente."
                )
            }

            exception is FirebaseTooManyRequestsException -> {
                PasswordResetState.Error(
                    message =
                        "Muitas solicitações. Aguarde um pouco " +
                                "e tente novamente."
                )
            }

            else -> {
                PasswordResetState.Error(
                    message =
                        "Não foi possível concluir a solicitação " +
                                "agora. Tente novamente mais tarde."
                )
            }
        }
    }

    override fun onCleared() {
        cleared = true
        super.onCleared()
    }
}