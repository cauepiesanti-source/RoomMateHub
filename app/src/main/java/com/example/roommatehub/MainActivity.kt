package com.example.roommatehub

import com.example.roommatehub.ui.theme.ThemeViewModel

import com.example.roommatehub.ui.theme.LocalAppearance

import com.example.roommatehub.ui.theme.AppearanceController

import androidx.core.view.WindowCompat

import androidx.compose.ui.Modifier

import androidx.compose.runtime.getValue

import androidx.compose.runtime.collectAsState

import androidx.compose.runtime.SideEffect

import androidx.compose.runtime.CompositionLocalProvider

import androidx.compose.material3.Surface

import androidx.compose.material3.MaterialTheme

import androidx.compose.foundation.layout.fillMaxSize

import androidx.compose.foundation.isSystemInDarkTheme

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.fragment.app.FragmentActivity
import com.example.roommatehub.ui.biometric.BiometricGateViewModel
import com.example.roommatehub.ui.biometric.BiometricPromptHost
import com.example.roommatehub.ui.session.SessionViewModel
import com.example.roommatehub.ui.theme.RoomMateHubTheme

class MainActivity : FragmentActivity() {

    private val sessionViewModel: SessionViewModel by viewModels()
    private val biometricViewModel: BiometricGateViewModel by viewModels()
    private val themeViewModel: ThemeViewModel by viewModels()

    private lateinit var biometricPromptHost: BiometricPromptHost

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

//        window.addFlags(
//            android.view.WindowManager.LayoutParams.FLAG_SECURE
//        )

        biometricPromptHost = BiometricPromptHost(
            activity = this,
            biometricViewModel = biometricViewModel,
            sessionViewModel = sessionViewModel
        )

        enableEdgeToEdge()

        setContent {
            val preference by themeViewModel.preference.collectAsState()
            val darkMode = preference?.darkMode ?: isSystemInDarkTheme()

            SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !darkMode
                    isAppearanceLightNavigationBars = !darkMode
                }
            }

            RoomMateHubTheme(darkTheme = darkMode) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    // Wait for the stored preference before displaying interactive screens.
                    if (preference != null) {
                        CompositionLocalProvider(
                            LocalAppearance provides AppearanceController(
                                darkMode = darkMode,
                                onDarkModeChange = themeViewModel::setDarkMode
                            )
                        ) {
                            AppNavHost(
                                sessionViewModel = sessionViewModel,
                                biometricViewModel = biometricViewModel
                            )
                        }
                    }
                }
            }
        }
    }
}