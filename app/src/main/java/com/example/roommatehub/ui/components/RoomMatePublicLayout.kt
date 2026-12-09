package com.example.roommatehub.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.roommatehub.ui.theme.RoomMateDimensions as Dim

/** PublicAppearanceHost owns the settings icon. Reserve its row, even without Back. */
@Composable
fun RoomMatePublicLayout(
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize()
                .safeDrawingPadding()
                .imePadding()
                .padding(horizontal = Dim.screenPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            val bodyHeight = (maxHeight - Dim.publicToolbarHeight - Dim.sectionSpacing)
                .coerceAtLeast(0.dp)
            Column(
                modifier = Modifier.widthIn(max = Dim.contentMaxWidth)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = Dim.sectionSpacing)
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth().heightIn(min = Dim.publicToolbarHeight),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (onBack != null) RoomMateBackButton(onClick = onBack)
                }
                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(min = bodyHeight),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Dim.sectionSpacing, Alignment.CenterVertically),
                    content = content
                )
            }
        }
    }
}
