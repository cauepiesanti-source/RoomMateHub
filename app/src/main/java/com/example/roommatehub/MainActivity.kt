package com.example.roommatehub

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

    private lateinit var biometricPromptHost: BiometricPromptHost

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.addFlags(
            android.view.WindowManager.LayoutParams.FLAG_SECURE
        )

        biometricPromptHost = BiometricPromptHost(
            activity = this,
            biometricViewModel = biometricViewModel,
            sessionViewModel = sessionViewModel
        )

        enableEdgeToEdge()

        setContent {
            RoomMateHubTheme {
                AppNavHost(
                    sessionViewModel = sessionViewModel,
                    biometricViewModel = biometricViewModel
                )
            }
        }
    }
}