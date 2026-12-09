package com.example.roommatehub.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.roommatehub.repository.InterestState
import com.example.roommatehub.ui.theme.RoomMateDimensions as Dim

/** Status is always communicated by text and icon, not color alone. */
@Composable
internal fun RoomMateInterestStatus(
    status: InterestState,
    label: String,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val dark = colors.surface.luminance() < 0.5f
    val (background, foreground, icon) = when (status) {
        InterestState.PENDING -> Triple(
            if (dark) Color(0xFF453921) else Color(0xFFFFF0CD),
            if (dark) Color(0xFFF9D47F) else Color(0xFF684400),
            Icons.Filled.Schedule
        )
        InterestState.APPROVED -> Triple(
            if (dark) Color(0xFF193D2C) else Color(0xFFDDF4E5),
            if (dark) Color(0xFFA1E7B9) else Color(0xFF195A32),
            Icons.Filled.CheckCircle
        )
        InterestState.REJECTED, InterestState.REJECTED_BLOCKED -> Triple(
            colors.errorContainer, colors.onErrorContainer, Icons.Filled.Cancel
        )
        InterestState.CLOSED -> Triple(
            colors.surfaceVariant, colors.onSurfaceVariant, Icons.Filled.Info
        )
        InterestState.AVAILABLE -> Triple(
            colors.primaryContainer, colors.onPrimaryContainer, Icons.Filled.Info
        )
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(Dim.fieldRadius),
        color = background,
        contentColor = foreground
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = Dim.smallSpacing),
            horizontalArrangement = Arrangement.spacedBy(Dim.smallSpacing),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        }
    }
}
