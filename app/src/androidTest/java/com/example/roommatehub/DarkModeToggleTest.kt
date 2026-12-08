package com.example.roommatehub

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.roommatehub.ui.theme.AppearanceController
import com.example.roommatehub.ui.theme.DarkModeToggle
import com.example.roommatehub.ui.theme.LocalAppearance
import com.example.roommatehub.ui.theme.RoomMateHubTheme
import org.junit.Rule
import org.junit.Test

class DarkModeToggleTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun toggleUpdatesSharedAppearanceState() {
        val dark = mutableStateOf(false)
        composeRule.setContent {
            RoomMateHubTheme(darkTheme = dark.value) {
                CompositionLocalProvider(
                    LocalAppearance provides AppearanceController(dark.value) { dark.value = it }
                ) {
                    DarkModeToggle()
                }
            }
        }

        val toggle = composeRule.onNodeWithText("Modo escuro")
        toggle.assertIsOff()
        toggle.performClick()
        toggle.assertIsOn()
        toggle.performClick()
        toggle.assertIsOff()
    }
}
