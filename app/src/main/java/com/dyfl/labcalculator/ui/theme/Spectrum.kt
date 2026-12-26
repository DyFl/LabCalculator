package com.dyfl.labcalculator.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

internal enum class Spectrum(
    val deep: Color, val tone: Color, val edge: Color, val light: Color
) {
    Dilution(Color(0xFF2928AA), Color(0xFF2E40CC), Color(0xFF006BA5), Color(0xFFB7C4FF)),
    Rpd(Color(0xFF4D1D91), Color(0xFF6929AC), Color(0xFF9B3278), Color(0xFFD7ADFF)),
    Conversion(Color(0xFF004847), Color(0xFF00625C), Color(0xFF007588), Color(0xFF76E1D5)),
    Spike(Color(0xFF7A1B42), Color(0xFFA32749), Color(0xFFAA4026), Color(0xFFFFB1BE)),
    Molarity(Color(0xFF153476), Color(0xFF185198), Color(0xFF006C80), Color(0xFFA6D8FF))
}

internal val LocalSpectrum = staticCompositionLocalOf { Spectrum.Dilution }

@Composable
internal fun SpectrumTheme(palette: Spectrum, content: @Composable () -> Unit) {
    val base = MaterialTheme.colorScheme
    val dark = base.background.luminance() < 0.5f
    val accent = if (dark) palette.light else palette.tone
    val scheme = base.copy(
        primary = accent,
        onPrimary = if (dark) Color(0xFF141824) else Color.White,
        primaryContainer = lerp(base.background, accent, if (dark) 0.17f else 0.09f),
        onPrimaryContainer = accent,
        surfaceTint = accent
    )
    CompositionLocalProvider(LocalSpectrum provides palette) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
