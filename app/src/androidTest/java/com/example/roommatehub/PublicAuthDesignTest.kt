package com.example.roommatehub

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.roommatehub.ui.screens.EmailVerificationContent
import com.example.roommatehub.ui.screens.LoginContent
import com.example.roommatehub.ui.screens.PasswordResetState
import com.example.roommatehub.ui.screens.RecoveryPasswordRequestContent
import com.example.roommatehub.ui.theme.RoomMateHubTheme
import com.example.roommatehub.utils.components.rememberPasswordVisibility
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class PublicAuthDesignTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun loginActionsForwardToExistingCallbacks() {
        var loginCalls = 0
        var recoveryCalls = 0
        composeRule.setContent {
            RoomMateHubTheme(darkTheme = false, dynamicColor = false) {
                LoginContent(
                    user = "test@example.com", password = "password",
                    passwordVisibility = rememberPasswordVisibility(),
                    emailErrorMessage = null, loginFailed = false, loginError = null,
                    isSigningIn = false, onUserChange = {}, onPasswordChange = {},
                    onBack = {}, onRecovery = { recoveryCalls++ }, onLogin = { loginCalls++ }
                )
            }
        }
        composeRule.onNodeWithText("Entrar").performScrollTo().assertIsEnabled().performClick()
        composeRule.onNodeWithText("Recuperar senha").performScrollTo().performClick()
        composeRule.runOnIdle {
            assertEquals(1, loginCalls)
            assertEquals(1, recoveryCalls)
        }
    }

    @Test
    fun recoveryWhileSendingDisablesSubmit() {
        composeRule.setContent {
            RoomMateHubTheme(darkTheme = true, dynamicColor = false) {
                RecoveryPasswordRequestContent(
                    email = "test@example.com", state = PasswordResetState.Sending,
                    onEmailChange = {}, onSend = {}, onBack = {}
                )
            }
        }
        composeRule.onNodeWithText("Enviando...").performScrollTo().assertIsNotEnabled()
    }

    @Test
    fun verificationResendCooldownAndCheckArePreserved() {
        var checkCalls = 0
        composeRule.setContent {
            RoomMateHubTheme(darkTheme = true, dynamicColor = false) {
                EmailVerificationContent(
                    email = "test@example.com", remaining = 60L, deadlineLabel = "09/12 às 15:30",
                    message = null, sending = false, resendSeconds = 15L,
                    onCheck = { checkCalls++ }, onResend = {}, onExit = {}
                )
            }
        }
        composeRule.onNodeWithText("01:00").assertExists()
        composeRule.onNodeWithText("Reenviar em 15 s").performScrollTo().assertIsNotEnabled()
        composeRule.onNodeWithText("Já confirmei meu e-mail").performScrollTo().assertIsEnabled().performClick()
        composeRule.runOnIdle { assertEquals(1, checkCalls) }
    }
}
