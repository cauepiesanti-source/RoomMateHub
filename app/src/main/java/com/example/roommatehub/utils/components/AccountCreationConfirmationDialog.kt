package com.example.roommatehub.utils.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp

@Composable
fun AccountCreationConfirmationDialog(
    email: String,
    password: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val passwordVisibility = rememberPasswordVisibility()

    val displayedPassword = passwordVisibility.visualTransformation
        .filter(AnnotatedString(password))
        .text
        .text

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Confirmar criação da conta") },
        text = {
            Column {
                Text("Confirme as credenciais antes de criar a conta.")

                Spacer(modifier = Modifier.height(12.dp))

                Text("E-mail: $email")

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Senha: $displayedPassword",
                        modifier = Modifier.weight(1f)
                    )

                    PasswordVisibilityToggle(
                        state = passwordVisibility
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = onConfirm) {
                Text("Confirmar")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}