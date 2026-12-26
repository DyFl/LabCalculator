package com.dyfl.labcalculator.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dyfl.labcalculator.ui.theme.Spectrum
import com.dyfl.labcalculator.ui.theme.SpectrumTheme

internal enum class CalculatorTab(val title: String, val palette: Spectrum, val icon: ImageVector) {
    DILUTION("Dilution", Spectrum.Dilution, LabIcons.Drop),
    RPD("RPD", Spectrum.Rpd, LabIcons.Percent),
    UNIT_CONVERSIONS("Convert", Spectrum.Conversion, LabIcons.Convert),
    MS_MSD("MS/MSD", Spectrum.Spike, LabIcons.Tubes),
    MOLARITY_MASS("Molarity", Spectrum.Molarity, LabIcons.Flask)
}

internal class NumberEntryActions {
    var calculate by mutableStateOf<(() -> Unit)?>(null)
    var fullKeyboard by mutableStateOf(false)
}

internal val LocalNumberEntryActions = staticCompositionLocalOf<NumberEntryActions?> { null }

@Composable
internal fun KeyboardModeButton(actions: NumberEntryActions) {
    val full = actions.fullKeyboard
    TextButton(
        onClick = { actions.fullKeyboard = !full },
        modifier = Modifier.semantics {
            contentDescription = if (full) "Use numeric keyboard" else
                "Use full keyboard for signs and exponents"
        }
    ) { Text(if (full) "123" else "± E") }
}

@Composable
internal fun LabAppChrome(
    selectedTabIndex: Int,
    onTabSelected: (Int) -> Unit,
    content: @Composable () -> Unit
) {
    val entryActions = remember(selectedTabIndex) { NumberEntryActions() }
    SpectrumTheme(CalculatorTab.entries[selectedTabIndex].palette) {
        Surface(color = MaterialTheme.colorScheme.background) {
            val density = LocalDensity.current
            val imeOpen = WindowInsets.ime.getBottom(density) > 0
            var shortViewport by remember { mutableStateOf(false) }
            Column(Modifier.fillMaxSize().systemBarsPadding().displayCutoutPadding().imePadding()
                .onSizeChanged { shortViewport = it.height < with(density) { 280.dp.roundToPx() } }) {
                Box(Modifier.weight(1f)) {
                    CompositionLocalProvider(LocalNumberEntryActions provides entryActions) { content() }
                }
                // A landscape keyboard can leave space for only the editor and Calculate.
                if (!imeOpen || !shortViewport) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    CalculatorNavigation(selectedTabIndex, onTabSelected)
                }
            }
        }
    }
}

@Composable
private fun CalculatorNavigation(selected: Int, onSelect: (Int) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth().selectableGroup()) {
        val scale = LocalDensity.current.fontScale
        val split = maxWidth < 298.dp * scale
        val compact = split || WindowInsets.ime.getBottom(LocalDensity.current) > 0
        Column {
            CalculatorTab.entries.chunked(if (split) 3 else 5).forEach { group ->
                Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp)) {
                    group.forEach { tab ->
                        val active = tab.ordinal == selected
                        val colors = MaterialTheme.colorScheme
                        val tint = if (active) colors.primary else colors.onSurfaceVariant
                        Column(
                            Modifier.weight(1f).heightIn(min = if (compact) 48.dp else 62.dp)
                                .testTag("Tab: ${tab.title}")
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) colors.primaryContainer else colors.background)
                                .selectable(selected = active, role = Role.Tab) { onSelect(tab.ordinal) }
                                .padding(vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)
                        ) {
                            if (!compact) Icon(tab.icon, null, Modifier.size(22.dp), tint = tint)
                            Text(tab.title, color = tint, style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium)
                        }
                    }
                }
            }
        }
    }
}
