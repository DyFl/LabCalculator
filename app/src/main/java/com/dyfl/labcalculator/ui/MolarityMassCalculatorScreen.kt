package com.dyfl.labcalculator.ui

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.dyfl.labcalculator.calculation.MolarityMassCalculator
import com.dyfl.labcalculator.calculation.MolarityMassField
import com.dyfl.labcalculator.calculation.MolarityMassInput
import com.dyfl.labcalculator.calculation.MolarityMassResult
import com.dyfl.labcalculator.calculation.MolarityVolumeUnit
import com.dyfl.labcalculator.calculation.MolarityUnit
import com.dyfl.labcalculator.calculation.WeighingUnit
import com.dyfl.labcalculator.calculation.UnitChanges
import com.dyfl.labcalculator.calculation.UnitChangeResult
import com.dyfl.labcalculator.presets.PresetKind
import com.dyfl.labcalculator.presets.PresetSettings
import com.dyfl.labcalculator.ui.theme.LabRelatedFieldSpacing
import com.dyfl.labcalculator.ui.theme.LabGroupSpacing
import com.dyfl.labcalculator.ui.theme.LabBlue
import com.dyfl.labcalculator.ui.theme.LabMutedText

@Composable
fun MolarityMassCalculatorScreen(modifier: Modifier = Modifier) {
    var molarity by rememberSaveable { mutableStateOf("") }
    var molarityUnit by rememberSaveable { mutableStateOf(MolarityUnit.MOLAR) }
    var weighingUnit by rememberSaveable { mutableStateOf(WeighingUnit.GRAM) }
    var finalSolutionVolume by rememberSaveable { mutableStateOf("") }
    var volumeUnitName by rememberSaveable { mutableStateOf(MolarityVolumeUnit.MILLILITER.name) }
    var formulaWeight by rememberSaveable { mutableStateOf("") }
    var requiredMass by rememberSaveable { mutableStateOf("") }
    var calculationStepsEncoded by rememberSaveable { mutableStateOf("") }
    var errors by rememberSaveable { mutableStateOf(emptyMap<MolarityMassField, String>()) }
    var unitChangeMessage by rememberSaveable { mutableStateOf<String?>(null) }
    fun volumeUnit() = MolarityVolumeUnit.valueOf(volumeUnitName)
    fun currentInput() = MolarityMassInput(molarity, finalSolutionVolume, volumeUnit(), formulaWeight,
        molarityUnit, weighingUnit)

    fun clearResultAndError(field: MolarityMassField) {
        requiredMass = ""
        calculationStepsEncoded = ""
        unitChangeMessage = null
        errors = errors - field
    }

    fun calculate() {
        when (val result = MolarityMassCalculator.calculate(currentInput())) {
            is MolarityMassResult.Success -> {
                requiredMass = result.formattedMass
                calculationStepsEncoded = encodeCalculationSteps(result.calculationSteps)
                errors = emptyMap()
            }
            is MolarityMassResult.Invalid -> {
                requiredMass = ""
                calculationStepsEncoded = ""
                errors = result.errors.associate { it.field to it.message }
            }
        }
    }

    LabScreen(modifier = modifier, onCalculate = { calculate() }) {
        LabScreenHeading("Mass from molarity", presets = {
            PresetControls(
                kind = PresetKind.MOLARITY_MASS,
                description = "Save molarity, final volume and molar mass as a reagent recipe.",
                currentSettings = { PresetSettings.MolarityMass(currentInput()) },
                onApply = { settings ->
                    val input = (settings as PresetSettings.MolarityMass).input
                    molarity = input.molarity
                    molarityUnit = input.molarityUnit
                    weighingUnit = input.weighingUnit
                    finalSolutionVolume = input.finalSolutionVolume
                    volumeUnitName = input.volumeUnit.name
                    formulaWeight = input.formulaWeight
                    requiredMass = ""
                    calculationStepsEncoded = ""
                    errors = emptyMap()
                    unitChangeMessage = null
                }
            )
        }) {
            if (requiredMass.isNotEmpty()) {
                LabResultCard(label = "Mass to weigh", value = "$requiredMass ${weighingUnit.label}",
                    supportingText = "Bring to $finalSolutionVolume ${volumeUnit().label} total volume.")
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        LabInputsCard {
            LabFormHeading("Inputs", onClear = {
                molarity = ""
                molarityUnit = MolarityUnit.MOLAR
                weighingUnit = WeighingUnit.GRAM
                finalSolutionVolume = ""
                formulaWeight = ""
                volumeUnitName = MolarityVolumeUnit.MILLILITER.name
                requiredMass = ""
                calculationStepsEncoded = ""
                errors = emptyMap()
                unitChangeMessage = null
            })
            LabNumberWithUnit(
                label = "Target molarity",
                value = molarity,
                onValueChange = {
                    molarity = it
                    clearResultAndError(MolarityMassField.MOLARITY)
                },
                unit = molarityUnit,
                options = MolarityUnit.entries,
                unitText = { it.label },
                menuText = { "${it.label} (${it.molesPerLiter.toPlainString()} mol/L)" },
                onUnitChange = { selected ->
                    if (selected != molarityUnit) {
                        when (val change = UnitChanges.molarity(molarity, molarityUnit, selected)) {
                            is UnitChangeResult.Converted -> {
                                molarity = change.values.single()
                                molarityUnit = selected
                                requiredMass = ""
                                calculationStepsEncoded = ""
                                unitChangeMessage = null
                            }
                            is UnitChangeResult.Blocked -> unitChangeMessage = change.message
                            UnitChangeResult.ResetRequired -> error("Molarity units must be compatible.")
                        }
                    }
                },
                error = errors[MolarityMassField.MOLARITY]
            )
            Spacer(modifier = Modifier.height(LabRelatedFieldSpacing))
            LabNumberWithUnit(
                label = "Final solution volume",
                value = finalSolutionVolume,
                onValueChange = {
                    finalSolutionVolume = it
                    clearResultAndError(MolarityMassField.FINAL_SOLUTION_VOLUME)
                },
                unit = volumeUnit(),
                options = MolarityVolumeUnit.entries,
                unitText = { it.label },
                onUnitChange = {
                    val current = volumeUnit()
                    if (it != current) {
                        when (val change = UnitChanges.metric(listOf(finalSolutionVolume), current.metricUnit, it.metricUnit)) {
                            is UnitChangeResult.Converted -> {
                                finalSolutionVolume = change.values.single()
                                volumeUnitName = it.name
                                requiredMass = ""
                                calculationStepsEncoded = ""
                                unitChangeMessage = null
                            }
                            is UnitChangeResult.Blocked -> unitChangeMessage = change.message
                            UnitChangeResult.ResetRequired -> error("Volume units must be compatible.")
                        }
                    }
                },
                error = errors[MolarityMassField.FINAL_SOLUTION_VOLUME],
                supportingText = "Use the final solution volume, including the reagent."
            )
            UnitChangeMessage(unitChangeMessage)

            Spacer(modifier = Modifier.height(LabGroupSpacing))
            LabNumberTextField(
                label = "Molar mass",
                value = formulaWeight,
                onValueChange = {
                    formulaWeight = it
                    clearResultAndError(MolarityMassField.FORMULA_WEIGHT)
                },
                modifier = Modifier.fillMaxWidth(),
                suffix = "g/mol",
                supportingText = "Use the actual reagent, including hydration. Assumes pure reagent.",
                error = errors[MolarityMassField.FORMULA_WEIGHT],
                imeAction = ImeAction.Done
            )
            Spacer(modifier = Modifier.height(LabRelatedFieldSpacing))
            LabDropdown(
                label = "Mass unit", selected = weighingUnit, options = WeighingUnit.entries,
                buttonText = { it.label },
                onSelected = { selected ->
                    if (selected != weighingUnit) {
                        weighingUnit = selected
                        if (requiredMass.isNotEmpty()) calculate()
                    }
                }
            )
        }

        if (calculationStepsEncoded.isNotEmpty()) {
            Spacer(modifier = Modifier.height(14.dp))
            CalculationStepsCard(steps = decodeCalculationSteps(calculationStepsEncoded))
        }
        Spacer(modifier = Modifier.height(LabGroupSpacing))
        MolarityEquationCard()
    }
}

@Composable
private fun MolarityEquationCard() {
    LabFormulaCard {
        Text(
            text = "m = M × V × FW",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = LabBlue
        )
        Text(
            text = "Mass (g) = molarity (mol/L) × volume (L) × molar mass (g/mol)",
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center
        )
        Text(
            text = "Use the final solution volume. 1,000 mL = 1 L. Volume unit changes convert the " +
                "quantity exactly; blanks stay blank and invalid numbers block the change.",
            style = MaterialTheme.typography.bodySmall,
            color = LabMutedText,
            textAlign = TextAlign.Center
        )
        Text(
            text = "Use the molar mass for the actual reagent, including waters of hydration. Assumes pure reagent; no purity correction is applied.",
            style = MaterialTheme.typography.bodySmall,
            color = LabMutedText
        )
        Text(
            text = "1 M = 1,000 mM = 1,000,000 µM. 1 g = 1,000 mg. Five significant figures reflect display rounding, not measurement precision.",
            style = MaterialTheme.typography.bodySmall,
            color = LabMutedText
        )
    }
}
