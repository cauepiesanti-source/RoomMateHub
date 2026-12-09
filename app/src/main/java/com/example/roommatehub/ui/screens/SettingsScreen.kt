package com.example.roommatehub.ui.screens

import android.content.res.Configuration
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.ui.tooling.preview.Preview
import com.example.roommatehub.ui.components.RoomMateTopBar
import com.example.roommatehub.ui.components.RoomMateScreenHeader
import com.example.roommatehub.ui.theme.RoomMateHubTheme
import com.example.roommatehub.ui.theme.RoomMateDimensions as Dim
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.window.SecureFlagPolicy
import androidx.core.view.WindowCompat
import com.example.roommatehub.ui.theme.DarkModeToggle
import com.example.roommatehub.ui.theme.LocalAppearance

/**
 * A full-screen modal keeps the underlying public navigation destination composed.
 * This protects registration/login fields held in remember rather than a ViewModel.
 */
@Composable
fun PublicAppearanceHost(content: @Composable () -> Unit) {
    var showSettings by rememberSaveable { mutableStateOf(false) }
    val focus = LocalFocusManager.current

    Box(Modifier.fillMaxSize()) {
        content()
        IconButton(
            onClick = {
                focus.clearFocus()
                showSettings = true
            },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.End)
                )
                .padding(end = 8.dp)
        ) {
            Icon(Icons.Filled.Settings, contentDescription = "Configurações")
        }
    }

    if (showSettings) {
        Dialog(
            onDismissRequest = { showSettings = false },
            properties = DialogProperties(
                dismissOnClickOutside = false,
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
                securePolicy = SecureFlagPolicy.SecureOn
            )
        ) {
            SettingsScreen(onBack = { showSettings = false })
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val darkMode = LocalAppearance.current?.darkMode ?: isSystemInDarkTheme()
    val view = LocalView.current
    SideEffect {
        val window = (view.parent as? DialogWindowProvider)?.window
        if (window != null) {
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkMode
                isAppearanceLightNavigationBars = !darkMode
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Scaffold(
            topBar = {
                RoomMateTopBar(
                    title = "Configurações",
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                        }
                    }
                )
            }
        ) { padding ->
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier.widthIn(max = Dim.contentMaxWidth + Dim.screenPadding * 2)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(Dim.screenPadding),
                    verticalArrangement = Arrangement.spacedBy(Dim.itemSpacing)
                ) {
                    RoomMateScreenHeader(
                        title = "Aparência",
                        description = "Personalize a aparência do aplicativo.",
                        icon = Icons.Filled.DarkMode
                    )
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(Dim.cardRadius),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(Dim.itemSpacing),
                            verticalArrangement = Arrangement.spacedBy(Dim.smallSpacing)
                        ) {
                            DarkModeToggle()
                            Text(
                                text = "Altere a aparência do aplicativo.",
                                modifier = Modifier.padding(horizontal = Dim.smallSpacing),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(name = "Claro", showBackground = true, widthDp = 393, heightDp = 851)
@Preview(name = "Escuro", showBackground = true, widthDp = 393, heightDp = 851,
    uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SettingsScreenPreview() {
    RoomMateHubTheme(dynamicColor = false) {
        SettingsScreen(onBack = {})
    }
}
