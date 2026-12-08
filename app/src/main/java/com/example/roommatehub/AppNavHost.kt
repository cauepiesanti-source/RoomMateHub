package com.example.roommatehub

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.roommatehub.ui.screens.*
import com.example.roommatehub.utils.Screens
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.roommatehub.ui.session.SessionAccountType
import com.example.roommatehub.ui.session.SessionState
import com.example.roommatehub.ui.session.SessionViewModel
import com.example.roommatehub.ui.biometric.BiometricGate
import com.example.roommatehub.ui.biometric.BiometricGateViewModel
import com.example.roommatehub.ui.biometric.BiometricEnableOffer
import androidx.navigation.NavType
import androidx.navigation.navArgument
@Composable
fun AppNavHost(
    sessionViewModel: SessionViewModel,
    biometricViewModel: BiometricGateViewModel
) {
    when (val session = sessionViewModel.state) {
        SessionState.Checking -> {
            SessionStatusScreen(
                message = "Verificando sessão...",
                loading = true
            )
        }

        is SessionState.Public -> {
            key(session.navigationKey) {
                PublicAppearanceHost {
                    PublicNavHost(
                        startAtLogin = session.startAtLogin,
                        onAuthenticated =
                            sessionViewModel::onPasswordAuthenticated,
                        onRegistered =
                            sessionViewModel::onAccountCreated
                    )
                }
            }
        }
        is SessionState.EmailVerificationRequired -> {
            PublicAppearanceHost {
                EmailVerificationScreen(
                    email = session.email,
                    deadlineMillis = session.deadlineMillis,
                    message = sessionViewModel.verificationMessage,
                    sending = sessionViewModel.sendingVerification,
                    resendAvailableAt = sessionViewModel.resendAvailableAt,
                    onCheck = sessionViewModel::verifySession,
                    onResend = sessionViewModel::resendVerification,
                    onExit = sessionViewModel::openLogin
                )
            }
        }
        is SessionState.Authenticated -> {
            key(session.navigationKey) {
                BiometricGate(
                    session = session,
                    viewModel = biometricViewModel,
                    onUsePassword = {
                        biometricViewModel.bindSession(null)
                        sessionViewModel.openLogin()
                    }
                ) {
                    AuthenticatedNavHost(
                        session = session,
                        onSignOut = {
                            biometricViewModel.bindSession(null)
                            sessionViewModel.signOut()
                        },
                        biometricViewModel = biometricViewModel
                    )

                    BiometricEnableOffer(
                        viewModel = biometricViewModel
                    )
                }
            }
        }

        is SessionState.Invalid -> {
            SessionStatusScreen(
                message = session.message,
                primaryLabel = "Ir para login",
                onPrimary = sessionViewModel::openLogin
            )
        }

        is SessionState.Unavailable -> {
            SessionStatusScreen(
                message = session.message,
                primaryLabel = "Tentar novamente",
                onPrimary = sessionViewModel::verifySession,
                secondaryLabel = "Entrar com outra conta",
                onSecondary = sessionViewModel::openLogin
            )
        }
    }
}
@Composable
private fun PublicNavHost(
    startAtLogin: Boolean,
    onAuthenticated: (String) -> Unit,
    onRegistered: (String) -> Unit
) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = if (startAtLogin) {
            Screens.LOGIN_SCREEN
        } else {
            Screens.ENTRY_SCREEN
        }
    ) {
        composable(Screens.ENTRY_SCREEN) {
            EntryScreen(navController = navController)
        }

        composable(Screens.LOGIN_SCREEN) {
            LoginScreen(
                navController = navController,
                onAuthenticated = onAuthenticated
            )
        }

        composable(Screens.RECOVERY_PASSWORD_REQUEST_SCREEN) {
            RecoveryPasswordRequestScreen(navController = navController)
        }

        composable(Screens.CHOOSE_ACCOUNT_TYPE_SCREEN) {
            ChooseAccountTypeScreen(navController = navController)
        }

        composable(Screens.OWNER_FILL_PERSONAL_DATA_SCREEN) {
            OwnerFillPersonalDataScreen(
                navController = navController,
                onRegistered = onRegistered
            )
        }

        composable(Screens.TENANT_FILL_PERSONAL_DATA_SCREEN) {
            TenantFillPersonalDataScreen(
                navController = navController,
                onRegistered = onRegistered
            )
        }

        composable(Screens.GET_CEP_SCREEN) {
            GetCEPScreen(navController = navController)
        }
    }
}

@Composable
private fun AuthenticatedNavHost(
    session: SessionState.Authenticated,
    onSignOut: () -> Unit,
    biometricViewModel: BiometricGateViewModel
) {
    val navController = rememberNavController()

    val startDestination = when (session.accountType) {
        SessionAccountType.TENANT -> Screens.TENANT_MAIN_SCREEN
        SessionAccountType.OWNER -> Screens.OWNER_MAIN_SCREEN
    }

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        when (session.accountType) {
            SessionAccountType.TENANT -> {
                composable(Screens.TENANT_MAIN_SCREEN) {
                    TenantMainScreen(
                        navController = navController,
                        viewerId = session.uid,
                        onSignOut = onSignOut
                    )
                }

                composable(Screens.TENANT_EDIT_PERSONAL_DATA_SCREEN) {
                    TenantEditPersonalDataScreen(
                        navController = navController,
                        userId = session.uid,
                        email = session.email,
                        biometricViewModel = biometricViewModel
                    )
                }
            }

            SessionAccountType.OWNER -> {
                composable(Screens.OWNER_MAIN_SCREEN) {
                    OwnerMainScreen(
                        navController = navController,
                        ownerId = session.uid,
                        onSignOut = onSignOut
                    )
                }

                composable(Screens.OWNER_EDIT_PERSONAL_DATA_SCREEN) {
                    OwnerEditPersonalDataScreen(
                        navController = navController,
                        userId = session.uid,
                        email = session.email,
                        biometricViewModel = biometricViewModel
                    )
                }

                composable(Screens.OWNER_CREATE_LISTING_SCREEN) {
                    OwnerCreateListingScreen(
                        navController = navController,
                        ownerId = session.uid
                    )
                }

                composable(
                    route = Screens.OWNER_EDIT_LISTING_SCREEN,
                    arguments = listOf(
                        navArgument("listingId") {
                            type = NavType.StringType
                        }
                    )
                ) { entry ->
                    OwnerEditListingScreen(
                        navController = navController,
                        ownerId = session.uid,
                        listingId = requireNotNull(
                            entry.arguments?.getString("listingId")
                        )
                    )
                }
            }
        }

        composable(Screens.GET_CEP_SCREEN) {
            GetCEPScreen(navController = navController)
        }
    }
}

@Composable
private fun SessionStatusScreen(
    message: String,
    loading: Boolean = false,
    primaryLabel: String? = null,
    onPrimary: () -> Unit = {},
    secondaryLabel: String? = null,
    onSecondary: () -> Unit = {}
) {
    Surface(
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(
                space = 16.dp,
                alignment = Alignment.CenterVertically
            ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (loading) {
                CircularProgressIndicator()
            }

            Text(text = message)

            if (primaryLabel != null) {
                Button(onClick = onPrimary) {
                    Text(primaryLabel)
                }
            }

            if (secondaryLabel != null) {
                OutlinedButton(onClick = onSecondary) {
                    Text(secondaryLabel)
                }
            }
        }
    }
}

