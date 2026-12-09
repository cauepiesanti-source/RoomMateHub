package com.example.roommatehub

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.assertIsNotEnabled
import com.example.roommatehub.repository.InterestState
import com.example.roommatehub.ui.components.RoomMateInterestStatus
import com.example.roommatehub.ui.components.RoomMateFilterSelector
import com.example.roommatehub.ui.components.RoomMateExpandButton
import com.example.roommatehub.ui.theme.RoomMateHubTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class OperationalDesignTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun statusesHaveExplicitLabelsInBothThemes() {
        val dark = mutableStateOf(false)
        composeRule.setContent {
            RoomMateHubTheme(darkTheme = dark.value, dynamicColor = false) {
                Column {
                    RoomMateInterestStatus(InterestState.PENDING, "Pendente")
                    RoomMateInterestStatus(InterestState.APPROVED, "Aprovada")
                    RoomMateInterestStatus(InterestState.REJECTED, "Rejeitada")
                    RoomMateInterestStatus(InterestState.CLOSED, "Encerrada")
                }
            }
        }
        repeat(2) {
            listOf("Pendente", "Aprovada", "Rejeitada", "Encerrada").forEach {
                composeRule.onNodeWithText(it).assertExists()
            }
            composeRule.runOnIdle { dark.value = true }
        }
    }

    @Test
    fun disabledSelectorAndExpandableDetails() {
        val expanded = mutableStateOf(false)
        var calls = 0
        composeRule.setContent {
            RoomMateHubTheme(dynamicColor = false) {
                Column {
                    RoomMateFilterSelector("Edifício", "Nenhum anúncio",
                        onClick = { calls++ }, enabled = false)
                    RoomMateExpandButton(expanded.value) { expanded.value = !expanded.value }
                }
            }
        }
        composeRule.onNodeWithText("Nenhum anúncio").assertIsNotEnabled()
        composeRule.onNodeWithText("Mostrar mais").performClick()
        composeRule.onNodeWithText("Mostrar menos").assertExists()
        composeRule.runOnIdle { assertEquals(0, calls) }
    }
}
