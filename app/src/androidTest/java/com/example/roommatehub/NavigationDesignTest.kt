package com.example.roommatehub

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.roommatehub.ui.components.RoomMateDestination
import com.example.roommatehub.ui.components.RoomMateDrawerContent
import com.example.roommatehub.ui.theme.RoomMateHubTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class NavigationDesignTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun selectedDestinationAndAccountActions() {
        val selected = mutableStateOf(0)
        var profileCalls = 0
        var signOutRequests = 0
        composeRule.setContent {
            RoomMateHubTheme(darkTheme = true, dynamicColor = false) {
                RoomMateDrawerContent(
                    accountLabel = "Proprietário",
                    destinations = listOf(
                        RoomMateDestination("Meus anúncios", Icons.Filled.Home),
                        RoomMateDestination("Confirmações", Icons.Filled.Assignment, 3)
                    ),
                    selectedIndex = selected.value,
                    onSelect = { selected.value = it },
                    onProfile = { profileCalls++ },
                    onSignOutRequest = { signOutRequests++ }
                )
            }
        }
        composeRule.onNodeWithText("Meus anúncios").assertIsSelected()
        composeRule.onNodeWithText("Confirmações").assertIsNotSelected().performClick()
        composeRule.onNodeWithText("Confirmações").assertIsSelected()
        composeRule.onNodeWithText("3").assertExists()
        composeRule.onNodeWithText("Dados pessoais").performScrollTo().performClick()
        composeRule.onNodeWithText("Sair da conta").performScrollTo().performClick()
        composeRule.runOnIdle {
            assertEquals(1, selected.value)
            assertEquals(1, profileCalls)
            assertEquals(1, signOutRequests)
        }
    }
}
