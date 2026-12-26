package com.dyfl.labcalculator.calculation

import java.math.BigDecimal

internal sealed interface UnitChangeResult {
    data class Converted(val values: List<String>) : UnitChangeResult
    data class Blocked(val message: String) : UnitChangeResult
    data object ResetRequired : UnitChangeResult
}

/** Quantity-preserving, atomic changes. Blank fields remain blank; no rounded display is reused. */
internal object UnitChanges {
    fun molarity(value: String, from: MolarityUnit, to: MolarityUnit): UnitChangeResult =
        convert(listOf(value), from.molesPerLiter, to.molesPerLiter)

    fun concentrations(values: List<String>, from: ConcentrationUnit, to: ConcentrationUnit): UnitChangeResult =
        if (from.family != to.family) UnitChangeResult.ResetRequired
        else convert(values, from.baseMultiplier, to.baseMultiplier)

    fun metric(values: List<String>, from: MetricUnit, to: MetricUnit): UnitChangeResult =
        if (from.category != to.category) UnitChangeResult.ResetRequired
        else convert(values, from.baseUnitMultiplier, to.baseUnitMultiplier)

    private fun convert(values: List<String>, from: BigDecimal, to: BigDecimal): UnitChangeResult {
        // Build the complete replacement before exposing any changed value to the UI.
        val converted = mutableListOf<String>()
        // All compatible factors are powers of ten. Shifting the decimal keeps the
        // original coefficient, including zeros needed for a reverse conversion.
        val factor = from.divide(to).stripTrailingZeros()
        for (text in values) {
            if (text.isBlank()) {
                converted += text
                continue
            }
            try {
                val value = parseLabDecimal(text.trim()).multiply(factor)
                val normalized = value.stripTrailingZeros()
                val plain = normalized.toPlainString()
                val replacement = if (plain.length <= MAX_NUMBER_INPUT_LENGTH) plain else {
                    // Keep the coefficient when possible (10E1000 → 10E997 → 10E1000).
                    // A long, zero-padded integer may need its shorter normalized form.
                    val scientific = "${value.unscaledValue()}E${-value.scale()}"
                    if (value.scale() < 0 && scientific.length <= MAX_NUMBER_INPUT_LENGTH) scientific
                    else normalized.toString()
                }
                // Conversion must remain editable and supported by the same parser as calculation.
                parseLabDecimal(replacement)
                converted += replacement
            } catch (_: NumberFormatException) {
                return UnitChangeResult.Blocked("Units unchanged. Fix invalid or out-of-range numbers " +
                    "in the populated fields before converting. " +
                    "Blank fields may stay blank.")
            }
        }
        return UnitChangeResult.Converted(converted)
    }
}

internal const val CONCENTRATION_CHANGE_GUIDANCE =
    "Compatible unit changes convert entered quantities exactly. Blank fields stay blank; " +
        "invalid numbers block the change. Changing family clears concentrations for re-entry; " +
        "confirmation is required when any concentration is populated. PPM/PPB and mass per volume are distinct bases."

internal const val MS_MSD_BASIS_GUIDANCE =
    "Assumes spiking after dilution with negligible spike volume. Enter all three measurements " +
        "before dilution correction, using the same dilution and concentration basis."
