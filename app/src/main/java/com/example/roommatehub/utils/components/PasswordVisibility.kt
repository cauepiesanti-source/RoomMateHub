package com.example.roommatehub.utils.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation

internal class PasswordVisibilityState {
    var isVisible by mutableStateOf(false)
        private set

    private val hiddenTransformation = PasswordVisualTransformation()

    val visualTransformation: VisualTransformation
        get() = if (isVisible) {
            VisualTransformation.None
        } else {
            hiddenTransformation
        }

    fun toggle() {
        isVisible = !isVisible
    }
}

@Composable
internal fun rememberPasswordVisibility(): PasswordVisibilityState =
    remember { PasswordVisibilityState() }

@Composable
internal fun PasswordVisibilityToggle(
    state: PasswordVisibilityState,
    fieldLabel: String = "senha",
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    IconButton(
        onClick = state::toggle,
        enabled = enabled,
        modifier = modifier
    ) {
        Icon(
            imageVector = if (state.isVisible) {
                Icons.Default.VisibilityOff
            } else {
                Icons.Default.Visibility
            },
            contentDescription = if (state.isVisible) {
                "Ocultar $fieldLabel"
            } else {
                "Mostrar $fieldLabel"
            }
        )
    }
}