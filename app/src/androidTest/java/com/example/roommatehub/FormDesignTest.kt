package com.example.roommatehub

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.roommatehub.ui.components.RoomMateFormLayout
import com.example.roommatehub.ui.components.RoomMateFormList
import com.example.roommatehub.ui.components.RoomMateFormSection
import com.example.roommatehub.ui.components.RoomMatePrimaryButton
import com.example.roommatehub.ui.theme.RoomMateHubTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class FormDesignTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun formBackAndSaveForwardToCallbacks() {
        var backCalls = 0
        var saveCalls = 0
        composeRule.setContent {
            RoomMateHubTheme(darkTheme = false, dynamicColor = false) {
                RoomMateFormLayout(onBack = { backCalls++ }) {
                    RoomMateFormList {
                        item {
                            RoomMateFormSection("Informações pessoais", Icons.Filled.Person)
                        }
                        item {
                            RoomMatePrimaryButton(
                                text = "Confirmar alterações",
                                onClick = { saveCalls++ },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
        composeRule.onNodeWithText("Informações pessoais").assertExists()
        composeRule.onNodeWithText("Voltar").assertIsEnabled().performClick()
        composeRule.onNodeWithText("Confirmar alterações").assertIsEnabled().performClick()
        composeRule.runOnIdle {
            assertEquals(1, backCalls)
            assertEquals(1, saveCalls)
        }
    }

    @Test
    fun formBackCanBeDisabledDuringSave() {
        composeRule.setContent {
            RoomMateHubTheme(darkTheme = true, dynamicColor = false) {
                RoomMateFormLayout(onBack = {}, backEnabled = false) {
                    RoomMateFormList {
                        item {
                            RoomMateFormSection("Informações pessoais", Icons.Filled.Person)
                        }
                    }
                }
            }
        }
        composeRule.onNodeWithText("Voltar").assertIsNotEnabled()
    }
}
