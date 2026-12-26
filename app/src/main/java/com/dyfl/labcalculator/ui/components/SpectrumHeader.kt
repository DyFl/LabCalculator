package com.dyfl.labcalculator.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.dyfl.labcalculator.ui.theme.LabPagePadding
import com.dyfl.labcalculator.ui.theme.LocalSpectrum

/** Keep the curved lines behind the trailing edge, clear of the title and the main value. */
@Composable
internal fun LabScreenHeading(
    title: String,
    subtitle: String? = null,
    presets: (@Composable () -> Unit)? = null,
    result: @Composable ColumnScope.() -> Unit = {}
) {
    val palette = LocalSpectrum.current
    Column(Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(bottomStart = 26.dp, bottomEnd = 26.dp))
        .background(Brush.horizontalGradient(listOf(palette.deep, palette.tone, palette.edge)))
        .drawBehind {
            val center = Offset(size.width, minOf(size.height * 1.18f, 145.dp.toPx()))
            val radius = minOf(85.dp.toPx(), size.width * .22f)
            repeat(19) { i ->
                rotate(-32f + i * 3, center) {
                    drawOval(Color.White.copy(alpha = .14f),
                        center - Offset(radius, radius * 1.45f), Size(radius * 2, radius * 2.9f),
                        style = Stroke(.8.dp.toPx()))
                }
            }
        }.padding(horizontal = LabPagePadding, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, Modifier.weight(1f).testTag("Calculator heading").semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold, color = Color.White)
            presets?.invoke()
        }
        if (subtitle != null) {
            Text(subtitle, Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodyMedium,
                color = Color.White)
        }
        result()
    }
}
