package com.example.roommatehub.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun EmailVerificationScreen(
    email: String,
    deadlineMillis: Long?,
    message: String?,
    sending: Boolean,
    resendAvailableAt: Long,
    onCheck: () -> Unit,
    onResend: () -> Unit,
    onExit: () -> Unit
) {
    var now by remember {
        mutableStateOf(System.currentTimeMillis())
    }

    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1000L)
        }
    }

    BackHandler(onBack = onExit)

    val remaining = deadlineMillis?.let {
        ((it - now + 999L) / 1000L)
            .coerceAtLeast(0L)
    }

    val resendSeconds =
        ((resendAvailableAt - now + 999L) / 1000L)
            .coerceAtLeast(0L)

    val locale = Locale.forLanguageTag("pt-BR")

    val deadlineLabel = deadlineMillis?.let {
        SimpleDateFormat(
            "dd/MM 'às' HH:mm",
            locale
        ).format(Date(it))
    }

    Surface(
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),

            horizontalAlignment =
                Alignment.CenterHorizontally,

            verticalArrangement =
                Arrangement.spacedBy(
                    16.dp,
                    Alignment.CenterVertically
                )
        ) {
            Text(
                text = "Confirme seu e-mail",
                style = MaterialTheme.typography.headlineSmall
            )

            Text(
                text = email,
                style = MaterialTheme.typography.titleMedium
            )

            Text(
                text = "Abra sua caixa de entrada e clique " +
                        "no link de confirmação. Verifique também o spam.",
                textAlign = TextAlign.Center
            )

            if (remaining != null && remaining > 0L) {

                Text(
                    text = "Confirme até $deadlineLabel " +
                            "para evitar a exclusão da conta.",
                    textAlign = TextAlign.Center
                )

                Text(
                    text = String.format(
                        locale,
                        "%02d:%02d",
                        remaining / 60L,
                        remaining % 60L
                    ),
                    style = MaterialTheme.typography.headlineMedium
                )

            } else if (remaining != null) {

                Text(
                    text = "O prazo de 30 minutos terminou. " +
                            "Se a conta ainda existir, você pode " +
                            "confirmar antes da próxima limpeza.",
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.error
                )

            } else {

                Text(
                    text = "Contas não verificadas podem " +
                            "ser excluídas após 30 minutos.",
                    textAlign = TextAlign.Center
                )
            }

            if (message != null) {
                Text(
                    text = message,
                    textAlign = TextAlign.Center
                )
            }

            if (sending) {
                CircularProgressIndicator()
            }

            Button(
                onClick = onCheck,
                enabled = !sending,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Já confirmei meu e-mail")
            }

            OutlinedButton(
                onClick = onResend,
                enabled = !sending && resendSeconds == 0L,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    if (resendSeconds > 0L) {
                        "Reenviar em $resendSeconds s"
                    } else {
                        "Reenviar e-mail"
                    }
                )
            }

            TextButton(onClick = onExit) {
                Text("Voltar para o login")
            }
        }
    }
}