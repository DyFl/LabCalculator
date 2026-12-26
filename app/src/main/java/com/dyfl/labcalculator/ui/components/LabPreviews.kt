package com.dyfl.labcalculator.ui

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import com.dyfl.labcalculator.calculation.ConcentrationUnit
import com.dyfl.labcalculator.calculation.MS_MSD_BASIS_GUIDANCE
import com.dyfl.labcalculator.calculation.MetricUnit
import com.dyfl.labcalculator.calculation.MolarityVolumeUnit
import com.dyfl.labcalculator.calculation.UnitCategory
import com.dyfl.labcalculator.ui.theme.LabCalculatorTheme
import com.dyfl.labcalculator.ui.theme.LabFieldSpacing
import com.dyfl.labcalculator.ui.theme.LabRelatedFieldSpacing
import com.dyfl.labcalculator.ui.theme.LabGroupSpacing

@Preview(name = "Light · 360 × 640", widthDp = 360, heightDp = 640, showBackground = true)
@Preview(name = "Dark · 360 × 640", widthDp = 360, heightDp = 640,
    showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Light · 360 × 640 · 1.3×", widthDp = 360, heightDp = 640,
    showBackground = true, fontScale = 1.3f)
@Preview(name = "Dark · 360 × 640 · 1.3×", widthDp = 360, heightDp = 640,
    showBackground = true, fontScale = 1.3f, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Light · 320 × 640 · 1.5×", widthDp = 320, heightDp = 640,
    showBackground = true, fontScale = 1.5f)
@Preview(name = "Dark · 320 × 640 · 1.5×", widthDp = 320, heightDp = 640,
    showBackground = true, fontScale = 1.5f, uiMode = Configuration.UI_MODE_NIGHT_YES)
private annotation class LabSmallScreenPreviews

internal enum class LabPreviewState { EMPTY, FILLED, ERROR, RESULT }
internal enum class LabPreviewTab(val title: String, val heading: String) {
    DILUTION("Dilution", "Prepare a dilution"),
    RPD("RPD", "Compare replicates"),
    CONVERT("Convert", "Convert units"),
    MS_MSD("MS/MSD", "MS / MSD"),
    MOLARITY("Molarity", "Mass from molarity")
}

internal data class LabPreviewCase(val tab: LabPreviewTab, val state: LabPreviewState)

internal class LabPreviewParameters : PreviewParameterProvider<LabPreviewCase> {
    override val values = LabPreviewTab.entries.asSequence().flatMap { tab ->
        LabPreviewState.entries.asSequence().map { state -> LabPreviewCase(tab, state) }
    }
    override fun getDisplayName(index: Int): String = values.elementAt(index).let {
        "${it.tab.title} · ${it.state.name.lowercase()}"
    }
}

/** All five tabs and four states exercise shared UI without mutating stored state. */
@Composable
internal fun LabComponentPreview(state: LabPreviewState, tab: LabPreviewTab = LabPreviewTab.DILUTION) {
    val filled = state == LabPreviewState.FILLED || state == LabPreviewState.RESULT
    val error = state == LabPreviewState.ERROR
    LabAppChrome(tab.ordinal, {}) {
        LabScreen(onCalculate = {}, scrollState = rememberScrollState()) {
            LabScreenHeading(tab.heading) {
                if (state == LabPreviewState.RESULT) {
                    CompositionLocalProvider(LocalCalculationRequest provides 1) {
                        when (tab) {
                            LabPreviewTab.DILUTION -> LabResultCard("Stock to transfer", "1 mL",
                                supportingText = "Bring to 50 mL total volume, including the stock.")
                            LabPreviewTab.RPD -> LabResultCard("Relative Percent Difference", "18.18%")
                            LabPreviewTab.CONVERT -> LabResultCard("Converted result", "1000 µg/L")
                            LabPreviewTab.MOLARITY -> LabResultCard("Mass to weigh", "58.440 g")
                            LabPreviewTab.MS_MSD -> {
                                MsMsdResultSummary("50 PPB", "100.00%", "90.00%", "9.52%")
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
            if (tab == LabPreviewTab.MS_MSD) {
                LabInfoRow(MS_MSD_BASIS_GUIDANCE)
                Spacer(Modifier.height(LabFieldSpacing))
            }
            LabInputsCard {
                LabFormHeading("Inputs") {}
                Column {
                    when (tab) {
                        LabPreviewTab.DILUTION -> {
                            LabInfoRow("Stock and target need the same concentration basis. " +
                                "Keep PPM/PPB separate from mass per volume.")
                            Spacer(Modifier.height(LabRelatedFieldSpacing))
                            LabConcentrationInput("Stock concentration (C₁)", if (filled) "10" else "", {},
                                ConcentrationUnit.PPM, {},
                                error = if (error) "Enter the stock concentration." else null)
                            Spacer(Modifier.height(LabRelatedFieldSpacing))
                            LabConcentrationInput("Target concentration (C₂)", if (filled) "200" else "", {},
                                ConcentrationUnit.PPB, {}, error = null)
                            Spacer(Modifier.height(LabGroupSpacing))
                            LabNumberTextField(if (filled) "50" else "", {}, label = "Final solution volume (V₂)",
                                suffix = "mL", supportingText = "Total prepared solution volume, including the stock.",
                                imeAction = ImeAction.Done)
                        }
                        LabPreviewTab.RPD -> {
                            LabNumberTextField(if (filled) "10" else "", {}, label = "Original result",
                                error = if (error) "Enter the original sample result." else null)
                            Spacer(Modifier.height(LabRelatedFieldSpacing))
                            LabNumberTextField(if (filled) "12" else "", {}, label = "Replicate result",
                                imeAction = ImeAction.Done)
                        }
                        LabPreviewTab.CONVERT -> {
                            // The longest names also exercise wrapping in dropdown fields.
                            LabDropdown("Category", UnitCategory.MASS_CONCENTRATION, UnitCategory.entries,
                                buttonText = { it.displayName }, onSelected = {})
                            Spacer(Modifier.height(LabGroupSpacing))
                            Column(verticalArrangement = Arrangement.spacedBy(LabRelatedFieldSpacing)) {
                                LabDropdown("Starting unit", MetricUnit.MILLIGRAM_PER_LITER,
                                    MetricUnit.forCategory(UnitCategory.MASS_CONCENTRATION),
                                    buttonText = { "${it.displayName} (${it.symbol})" }, onSelected = {})
                                LabSwapUnitsButton {}
                                LabDropdown("Destination unit", MetricUnit.MICROGRAM_PER_LITER,
                                    MetricUnit.forCategory(UnitCategory.MASS_CONCENTRATION),
                                    buttonText = { "${it.displayName} (${it.symbol})" }, onSelected = {})
                            }
                            Spacer(Modifier.height(LabGroupSpacing))
                            LabNumberTextField(if (filled) "1" else "", {}, label = "Value to convert",
                                suffix = "mg/L", error = if (error) "Enter the value to convert." else null,
                                imeAction = ImeAction.Done)
                        }
                        LabPreviewTab.MS_MSD -> {
                            Text("Preparation settings", style = MaterialTheme.typography.titleSmall)
                            LabDropdown("Shared concentration unit", ConcentrationUnit.PPB, ConcentrationUnit.entries,
                                buttonText = { it.label }, menuText = { it.description }, onSelected = {},
                                supportingText = "All concentrations are in PPB.")
                            Spacer(Modifier.height(LabRelatedFieldSpacing))
                            LabNumberTextField(if (filled) "10" else "1", {}, label = "Sample dilution factor",
                                supportingText = "Use 1 for undiluted or 10 for a tenfold dilution. Applies only to the unspiked result.")
                            Spacer(Modifier.height(LabGroupSpacing))
                            LabNumberTextField(if (filled) "50" else "", {}, label = "Added spike concentration", suffix = "PPB",
                                supportingText = "Enter the spike contribution in each final aliquot, excluding native analyte.")
                            Spacer(Modifier.height(LabGroupSpacing))
                            Text("Measurements", style = MaterialTheme.typography.titleSmall)
                            LabNumberTextField(if (filled) "5" else "", {}, label = "Unspiked sample concentration", suffix = "PPB",
                                error = if (error) "Enter the raw source result." else null,
                                supportingText = "Before applying the dilution factor.")
                            Spacer(Modifier.height(LabRelatedFieldSpacing))
                            LabNumberTextField(if (filled) "55" else "", {}, label = "Measured MS concentration", suffix = "PPB")
                            Spacer(Modifier.height(LabRelatedFieldSpacing))
                            LabNumberTextField(if (filled) "50" else "", {}, label = "Measured MSD concentration", suffix = "PPB", imeAction = ImeAction.Done)
                        }
                        LabPreviewTab.MOLARITY -> {
                            LabNumberTextField(if (filled) "1" else "", {}, label = "Target molarity",
                                suffix = "M (mol/L)", error = if (error) "Enter the target molarity." else null)
                            Spacer(Modifier.height(LabRelatedFieldSpacing))
                            LabNumberWithUnit("Final solution volume", if (filled) "1000" else "", {},
                                MolarityVolumeUnit.MILLILITER, MolarityVolumeUnit.entries,
                                unitText = { it.label }, onUnitChange = {},
                                supportingText = "Use the final solution volume, including the reagent.")
                            Spacer(Modifier.height(LabGroupSpacing))
                            LabNumberTextField(if (filled) "58.44" else "", {}, label = "Molar mass",
                                suffix = "g/mol", imeAction = ImeAction.Done,
                                supportingText = "Use the actual reagent, including hydration. Assumes pure reagent.")
                        }
                    }
                    Spacer(Modifier.height(LabGroupSpacing))
                }
            }
            if (state == LabPreviewState.RESULT) {
                Spacer(Modifier.height(14.dp))
                CalculationStepsCard(steps = listOf("Substitute the entered values.", "Calculated result with units."))
            }
            Spacer(Modifier.height(LabGroupSpacing))
            LabFormulaCard { Text("Formula and input assumptions") }
        }
    }
}

@LabSmallScreenPreviews
@Composable
private fun CalculatorStatePreview(@PreviewParameter(LabPreviewParameters::class) case: LabPreviewCase) =
    LabCalculatorTheme { LabComponentPreview(case.state, case.tab) }
