package com.example.roommatehub.ui.screens

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.example.roommatehub.ui.components.RoomMateInfoCard
import com.example.roommatehub.ui.components.RoomMatePrimaryButton
import com.example.roommatehub.ui.components.RoomMatePublicLayout
import com.example.roommatehub.ui.components.RoomMateScreenHeader
import com.example.roommatehub.ui.components.RoomMateSecondaryButton
import com.example.roommatehub.ui.theme.RoomMateDimensions as Dim
import com.example.roommatehub.ui.theme.RoomMateHubTheme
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

    EmailVerificationContent(
        email = email, remaining = remaining, deadlineLabel = deadlineLabel,
        message = message, sending = sending, resendSeconds = resendSeconds,
        onCheck = onCheck, onResend = onResend, onExit = onExit
    )
}

@Composable
internal fun EmailVerificationContent(
    email: String,
    remaining: Long?,
    deadlineLabel: String?,
    message: String?,
    sending: Boolean,
    resendSeconds: Long,
    onCheck: () -> Unit,
    onResend: () -> Unit,
    onExit: () -> Unit
) {
    val locale = Locale.forLanguageTag("pt-BR")
    RoomMatePublicLayout {
        RoomMateScreenHeader(
            title = "Confirme seu e-mail",
            description = "Abra sua caixa de entrada e clique no link de confirmação. Verifique também o spam.",
            icon = Icons.Filled.MarkEmailRead,
            centered = true
        )
        Text(
            text = email,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        RoomMateInfoCard(isError = remaining != null && remaining <= 0L) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Dim.smallSpacing)
            ) {
                if (remaining != null && remaining > 0L) {
                    Text(
                        text = "Confirme até $deadlineLabel para evitar a exclusão da conta.",
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = String.format(locale, "%02d:%02d", remaining / 60L, remaining % 60L),
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold
                    )
                } else if (remaining != null) {
                    Text(
                        text = "O prazo de 30 minutos terminou. Se a conta ainda existir, você pode confirmar antes da próxima limpeza.",
                        textAlign = TextAlign.Center
                    )
                } else {
                    Text(
                        text = "Contas não verificadas podem ser excluídas após 30 minutos.",
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
        if (message != null) {
            Text(
                text = message,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(Dim.actionSpacing),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            RoomMatePrimaryButton(
                text = "Já confirmei meu e-mail",
                onClick = onCheck,
                enabled = !sending,
                loading = sending,
                modifier = Modifier.fillMaxWidth()
            )
            RoomMateSecondaryButton(
                text = if (resendSeconds > 0L) "Reenviar em $resendSeconds s" else "Reenviar e-mail",
                onClick = onResend,
                enabled = !sending && resendSeconds == 0L,
                modifier = Modifier.fillMaxWidth()
            )
            TextButton(onClick = onExit) {
                Text("Voltar para o login")
            }
        }
    }
}

@Preview(name = "Claro", showBackground = true, widthDp = 393, heightDp = 851)
@Preview(name = "Escuro", showBackground = true, widthDp = 393, heightDp = 851,
    uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun EmailVerificationScreenPreview() {
    RoomMateHubTheme(dynamicColor = false) {
        EmailVerificationContent(
            email = "usuario@example.com", remaining = 1450L, deadlineLabel = "09/12 às 15:30",
            message = null, sending = false, resendSeconds = 12L,
            onCheck = {}, onResend = {}, onExit = {}
        )
    }
}
