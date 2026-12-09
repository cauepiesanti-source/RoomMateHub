package com.example.roommatehub.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun InfoItem(
    label: String,
    value: String
) {
    // Row para colocar o Rótulo e o Valor lado a lado
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween, // Espaçamento para empurrar valor para a direita
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Rótulo: Um texto que descreve o campo.
        Text(
            text = "$label:",
            // Material 3 usa 'titleMedium' ou 'bodyLarge' como substitutos comuns para 'subtitle1'
            style = MaterialTheme.typography.titleMedium,
            // Material 3 usa 'colorScheme' em vez de 'colors'
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f) // Cor mais suave (cinza escuro)
        )
        // Valor: A informação real.
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold, // Texto em negrito leve (Precisa da importação de ui.text.font)
            color = MaterialTheme.colorScheme.onSurface // Cor principal
        )
    }
}
