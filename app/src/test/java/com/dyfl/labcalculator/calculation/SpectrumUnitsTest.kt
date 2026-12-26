package com.dyfl.labcalculator.calculation

import com.dyfl.labcalculator.presets.CalculatorPreset
import com.dyfl.labcalculator.presets.PresetCodec
import com.dyfl.labcalculator.presets.PresetSettings
import java.math.BigDecimal
import org.junit.Assert.*
import org.junit.Test

class SpectrumUnitsTest {
    @Test fun nanogramsNormalizeWithinMassPerVolumeOnly() {
        val ng = ConcentrationUnit.NANOGRAM_PER_LITER
        val mg = ConcentrationUnit.MILLIGRAM_PER_LITER
        val input = DilutionInput("0.1", mg, "200", ng, "50")
        val result = DilutionCalculator.calculate(input) as DilutionResult.Success
        assertEquals("0.1", result.volumeFromStockMl.toExactString())
        assertTrue(result.calculationSteps.any { "0.001 µg/L" in it })
        assertEquals(UnitChangeResult.ResetRequired,
            UnitChanges.concentrations(listOf("500"), ng, ConcentrationUnit.PPB))
        val values = listOf("0.000005", "0.00005", "0.000055", "0.00005")
        val converted = UnitChanges.concentrations(values, mg, ng) as UnitChangeResult.Converted
        assertEquals(listOf("5", "50", "55", "50"), converted.values)
        val qc = MsMsdCalculator.calculate(MsMsdInput("5", "2", "50", "55", "50", ng)) as MsMsdResult.Success
        assertEquals("10 ng/L", qc.formattedOriginalSourceConcentration)
        assertEquals("9.52%", qc.formattedMsMsdRpd)
    }

    @Test fun perMilliliterUnitsMatchAllMassConcentrations() {
        val factors = mapOf(MetricUnit.NANOGRAM_PER_LITER to 0, MetricUnit.MICROGRAM_PER_LITER to 3,
            MetricUnit.MILLIGRAM_PER_LITER to 6, MetricUnit.GRAM_PER_LITER to 9,
            MetricUnit.MICROGRAM_PER_MILLILITER to 6, MetricUnit.MILLIGRAM_PER_MILLILITER to 9)
        assertEquals(factors.keys, MetricUnit.forCategory(UnitCategory.MASS_CONCENTRATION).toSet())
        for ((from, a) in factors) for ((to, b) in factors) {
            val quantity = "1.234567890123456789"
            val result = UnitConverter.convert(quantity, from, to) as UnitConversionResult.Success
            assertEquals(0, BigDecimal(quantity).scaleByPowerOfTen(a-b).compareTo(result.exactValue))
        }
    }

    @Test fun weighingUsesExactMolarityAndRoundsOnlyTheChosenOutput() {
        val converted = UnitChanges.molarity("0.00123456789", MolarityUnit.MOLAR,
            MolarityUnit.MICROMOLAR) as UnitChangeResult.Converted
        assertEquals("1234.56789", converted.values.single())
        assertTrue(UnitChanges.molarity("invalid", MolarityUnit.MOLAR,
            MolarityUnit.MILLIMOLAR) is UnitChangeResult.Blocked)
        val input = MolarityMassInput("2.5", "100", MolarityVolumeUnit.MILLILITER,
            "58.44", MolarityUnit.MILLIMOLAR, WeighingUnit.MILLIGRAM)
        val result = MolarityMassCalculator.calculate(input) as MolarityMassResult.Success
        assertEquals(0, BigDecimal("0.01461").compareTo(result.exactMassGrams))
        assertEquals("14.610", result.formattedMass)
        assertTrue(result.calculationSteps.last().contains("14.610 mg"))
        val micro = input.copy(molarity = "2500", molarityUnit = MolarityUnit.MICROMOLAR)
        assertEquals(result.formattedMass, (MolarityMassCalculator.calculate(micro) as
            MolarityMassResult.Success).formattedMass)
    }

    @Test fun legacyReagentRecipesKeepTheirUnitsAndNewRecipesRoundTrip() {
        val v1 = "1|old|Daily|MOLARITY_MASS|1|100|MILLILITER|58.44"
        val old = checkNotNull(PresetCodec.decode(v1))
        assertEquals(v1, PresetCodec.encode(old))
        val input = (old.settings as PresetSettings.MolarityMass).input
        assertEquals(MolarityUnit.MOLAR, input.molarityUnit)
        assertEquals(WeighingUnit.GRAM, input.weighingUnit)
        for (unit in MolarityUnit.entries) for (output in WeighingUnit.entries) {
            val settings = PresetSettings.MolarityMass(input.copy(molarityUnit = unit, weighingUnit = output))
            val preset = CalculatorPreset("mix", "Mix", settings)
            assertEquals(preset, PresetCodec.decode(PresetCodec.encode(preset)))
        }
        assertNull(PresetCodec.decode("$v1|MILLIMOLAR"))
        assertNull(PresetCodec.decode("$v1|UNKNOWN|GRAM"))
    }
}
