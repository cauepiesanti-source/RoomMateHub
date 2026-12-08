package com.example.roommatehub.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

data class AppearanceController(
    val darkMode: Boolean,
    val onDarkModeChange: (Boolean) -> Unit
)

val LocalAppearance = compositionLocalOf<AppearanceController?> { null }

@Composable
fun DarkModeToggle(modifier: Modifier = Modifier) {
    val appearance = LocalAppearance.current
    val darkMode = appearance?.darkMode ?: isSystemInDarkTheme()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(
                value = darkMode,
                enabled = appearance != null,
                role = Role.Switch,
                onValueChange = { appearance?.onDarkModeChange?.invoke(it) }
            )
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.DarkMode, contentDescription = null)
        Text(
            text = "Modo escuro",
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge
        )
        Switch(
            checked = darkMode,
            onCheckedChange = null,
            enabled = appearance != null
        )
    }
}
