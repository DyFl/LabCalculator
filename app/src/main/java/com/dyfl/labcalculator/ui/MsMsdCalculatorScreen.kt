package com.dyfl.labcalculator.ui

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.dyfl.labcalculator.calculation.ConcentrationUnit
import com.dyfl.labcalculator.calculation.MsMsdCalculator
import com.dyfl.labcalculator.calculation.MsMsdField
import com.dyfl.labcalculator.calculation.MsMsdInput
import com.dyfl.labcalculator.calculation.MsMsdResult
import com.dyfl.labcalculator.calculation.UnitChanges
import com.dyfl.labcalculator.calculation.UnitChangeResult
import com.dyfl.labcalculator.calculation.CONCENTRATION_CHANGE_GUIDANCE
import com.dyfl.labcalculator.calculation.MS_MSD_BASIS_GUIDANCE
import com.dyfl.labcalculator.presets.PresetKind
import com.dyfl.labcalculator.presets.PresetSettings
import com.dyfl.labcalculator.ui.theme.LabFieldSpacing
import com.dyfl.labcalculator.ui.theme.LabRelatedFieldSpacing
import com.dyfl.labcalculator.ui.theme.LabSectionHeadingSpacing
import com.dyfl.labcalculator.ui.theme.LabGroupSpacing
import com.dyfl.labcalculator.ui.theme.LabBlue
import com.dyfl.labcalculator.ui.theme.LabActionShape
import com.dyfl.labcalculator.ui.theme.LocalSpectrum
import com.dyfl.labcalculator.ui.theme.LabCalculatorTheme
import com.dyfl.labcalculator.ui.theme.LabMutedText
import com.dyfl.labcalculator.ui.theme.LabText
import kotlinx.coroutines.launch

@Composable
fun MsMsdCalculatorScreen(modifier: Modifier = Modifier) {
    var rawSourceResult by rememberSaveable { mutableStateOf("") }
    var dilutionFactor by rememberSaveable { mutableStateOf("1") }
    var finalSpikeConcentration by rememberSaveable { mutableStateOf("") }
    var msResult by rememberSaveable { mutableStateOf("") }
    var msdResult by rememberSaveable { mutableStateOf("") }
    var concentrationUnitName by rememberSaveable {
        mutableStateOf(ConcentrationUnit.PPB.name)
    }

    var originalSourceConcentration by rememberSaveable { mutableStateOf("") }
    var msRecovery by rememberSaveable { mutableStateOf("") }
    var msdRecovery by rememberSaveable { mutableStateOf("") }
    var msMsdRpd by rememberSaveable { mutableStateOf("") }
    var calculationSectionsEncoded by rememberSaveable { mutableStateOf("") }
    var rpdUnavailableReason by rememberSaveable { mutableStateOf<String?>(null) }
    var fieldErrors by rememberSaveable { mutableStateOf(emptyMap<MsMsdField, String>()) }
    var unitChangeMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingUnitName by rememberSaveable { mutableStateOf<String?>(null) }
    fun currentUnit() = ConcentrationUnit.valueOf(concentrationUnitName)
    val sourceFocus = remember { FocusRequester() }
    val sourceRequester = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()

    fun clearCalculatedValues() {
        originalSourceConcentration = ""
        msRecovery = ""
        msdRecovery = ""
        msMsdRpd = ""
        rpdUnavailableReason = null
        calculationSectionsEncoded = ""
    }

    fun inputChanged(field: MsMsdField) {
        clearCalculatedValues()
        unitChangeMessage = null
        fieldErrors = fieldErrors - field
    }

    fun resetConcentrations(unit: ConcentrationUnit) {
        concentrationUnitName = unit.name
        rawSourceResult = ""
        finalSpikeConcentration = ""
        msResult = ""
        msdResult = ""
        fieldErrors = fieldErrors.filterKeys { it == MsMsdField.DILUTION_FACTOR }
        clearCalculatedValues()
        unitChangeMessage = null
        pendingUnitName = null
    }

    fun concentrationUnitChanged(unit: ConcentrationUnit) {
        val previousUnit = currentUnit()
        if (unit == previousUnit) return
        val concentrations = listOf(rawSourceResult, finalSpikeConcentration, msResult, msdResult)
        when (val change = UnitChanges.concentrations(
            concentrations, previousUnit, unit)) {
            is UnitChangeResult.Converted -> {
                rawSourceResult = change.values[0]
                finalSpikeConcentration = change.values[1]
                msResult = change.values[2]
                msdResult = change.values[3]
                concentrationUnitName = unit.name
                clearCalculatedValues()
                unitChangeMessage = null
            }
            is UnitChangeResult.Blocked -> unitChangeMessage = change.message
            UnitChangeResult.ResetRequired -> {
                if (concentrations.all { it.isBlank() }) resetConcentrations(unit)
                else pendingUnitName = unit.name
            }
        }
    }

    fun clearMeasurements() {
        rawSourceResult = ""
        msResult = ""
        msdResult = ""
        clearCalculatedValues()
        unitChangeMessage = null
        pendingUnitName = null
    }

    fun nextSample() {
        clearMeasurements()
        fieldErrors = fieldErrors.filterKeys {
            it == MsMsdField.DILUTION_FACTOR || it == MsMsdField.FINAL_SPIKE_CONCENTRATION
        }
        scope.launch {
            // Wait for the cleared form to lay out, then show the first measurement and keyboard.
            withFrameNanos { }
            sourceFocus.requestFocus()
            sourceRequester.bringIntoView()
        }
    }

    if (pendingUnitName != null) UnitResetDialog(
        description = "No conversion between these concentration families is supported. Clear source, spike, MS and MSD, " +
            "select ${ConcentrationUnit.valueOf(checkNotNull(pendingUnitName)).label}, and re-enter. Dilution factor stays.",
        onCancel = { pendingUnitName = null },
        onReset = {
            resetConcentrations(ConcentrationUnit.valueOf(checkNotNull(pendingUnitName)))
        }
    )

    fun calculate() {
        when (
            val result = MsMsdCalculator.calculate(
                MsMsdInput(
                    rawSourceResult = rawSourceResult,
                    dilutionFactor = dilutionFactor,
                    finalSpikeConcentration = finalSpikeConcentration,
                    msResult = msResult,
                    msdResult = msdResult,
                    concentrationUnit = currentUnit()
                )
            )
        ) {
            is MsMsdResult.Success -> {
                originalSourceConcentration = result.formattedOriginalSourceConcentration
                msRecovery = result.formattedMsRecovery
                msdRecovery = result.formattedMsdRecovery
                msMsdRpd = result.formattedMsMsdRpd
                calculationSectionsEncoded = encodeCalculationStepSections(
                    result.calculationSections.map { section ->
                        CalculationStepsSection(section.title, section.steps)
                    }
                )
                rpdUnavailableReason = result.rpdUnavailableReason
                fieldErrors = emptyMap()
            }

            is MsMsdResult.Invalid -> {
                clearCalculatedValues()
                fieldErrors = result.errors.associate { it.field to it.message }
            }
        }
    }

    LabScreen(modifier = modifier, onCalculate = { calculate() }) {
        val concentrationUnit = currentUnit()
        val hasResult = originalSourceConcentration.isNotEmpty()
        LabScreenHeading("MS / MSD", subtitle = "Matrix spike and matrix spike duplicate", presets = {
            PresetControls(
                kind = PresetKind.MS_MSD,
                description = "Save units, dilution factor and spike concentration for later samples.",
                currentSettings = {
                    PresetSettings.MsMsd(dilutionFactor, finalSpikeConcentration, currentUnit())
                },
                onApply = { settings ->
                    val preparation = settings as PresetSettings.MsMsd
                    dilutionFactor = preparation.dilutionFactor
                    finalSpikeConcentration = preparation.finalSpikeConcentration
                    concentrationUnitName = preparation.concentrationUnit.name
                    clearMeasurements()
                    fieldErrors = emptyMap()
                }
            )
        }) {
            if (hasResult) {
                Spacer(Modifier.height(LabFieldSpacing))
                MsMsdResultSummary(originalSourceConcentration, msRecovery, msdRecovery,
                    msMsdRpd, rpdUnavailableReason,
                    preparation = "${dilutionFactor}× dilution · $finalSpikeConcentration ${concentrationUnit.label} added after dilution")
                Spacer(Modifier.height(8.dp))
                Button(onClick = ::nextSample,
                    modifier = Modifier.fillMaxWidth(),
                    shape = LabActionShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = LocalSpectrum.current.tone)
                ) { Text("Next sample") }
            }
        }
        Spacer(Modifier.height(8.dp))

        LabInputsCard {
            LabFormHeading("Preparation settings", onClear = {
                dilutionFactor = "1"
                finalSpikeConcentration = ""
                concentrationUnitName = ConcentrationUnit.PPB.name
                clearMeasurements()
                fieldErrors = emptyMap()
            })
            LabDropdown(
                label = "Shared concentration unit",
                selected = concentrationUnit,
                options = ConcentrationUnit.entries,
                buttonText = { it.label },
                menuText = { it.description },
                onSelected = ::concentrationUnitChanged,
                modifier = Modifier.fillMaxWidth(),
                supportingText = "All concentrations are in ${concentrationUnit.label}."
            )
            UnitChangeMessage(unitChangeMessage)
            Spacer(modifier = Modifier.height(LabRelatedFieldSpacing))
            MsMsdInputField(
                label = "Sample dilution factor",
                supportingText = "Use 1 for undiluted or 10 for a tenfold dilution. Applies only to the unspiked result.",
                value = dilutionFactor,
                onValueChange = {
                    dilutionFactor = it
                    inputChanged(MsMsdField.DILUTION_FACTOR)
                },
                error = fieldErrors[MsMsdField.DILUTION_FACTOR]
            )

            Spacer(modifier = Modifier.height(LabGroupSpacing))
            MsMsdInputField(
                label = "Added spike concentration",
                supportingText =
                    "Enter the spike contribution in each final aliquot, excluding native analyte.",
                value = finalSpikeConcentration,
                onValueChange = {
                    finalSpikeConcentration = it
                    inputChanged(MsMsdField.FINAL_SPIKE_CONCENTRATION)
                },
                error = fieldErrors[MsMsdField.FINAL_SPIKE_CONCENTRATION],
                unit = concentrationUnit
            )

            Spacer(modifier = Modifier.height(LabGroupSpacing))
            LabInfoRow(MS_MSD_BASIS_GUIDANCE)
            Spacer(Modifier.height(LabRelatedFieldSpacing))
            Column(Modifier.bringIntoViewRequester(sourceRequester)) {
                Text("Measurements", modifier = Modifier.padding(bottom = LabSectionHeadingSpacing).semantics { heading() },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold)
                MsMsdInputField(
                    label = "Unspiked sample concentration",
                    supportingText = "Before applying the dilution factor.",
                    value = rawSourceResult,
                    onValueChange = {
                        rawSourceResult = it
                        inputChanged(MsMsdField.RAW_SOURCE_RESULT)
                    },
                    error = fieldErrors[MsMsdField.RAW_SOURCE_RESULT],
                    unit = concentrationUnit,
                    modifier = Modifier.focusRequester(sourceFocus)
                )
            }
            Spacer(modifier = Modifier.height(LabRelatedFieldSpacing))
            MsMsdInputField(
                label = "Measured MS concentration",
                value = msResult,
                onValueChange = {
                    msResult = it
                    inputChanged(MsMsdField.MS_RESULT)
                },
                error = fieldErrors[MsMsdField.MS_RESULT],
                unit = concentrationUnit
            )

            Spacer(modifier = Modifier.height(LabRelatedFieldSpacing))
            MsMsdInputField(
                label = "Measured MSD concentration",
                value = msdResult,
                onValueChange = {
                    msdResult = it
                    inputChanged(MsMsdField.MSD_RESULT)
                },
                error = fieldErrors[MsMsdField.MSD_RESULT],
                unit = concentrationUnit,
                imeAction = ImeAction.Done
            )

            Spacer(modifier = Modifier.height(LabGroupSpacing))
            if (!hasResult) {
                androidx.compose.material3.FilledTonalButton(onClick = ::nextSample,
                    modifier = Modifier.fillMaxWidth(), shape = LabActionShape) { Text("Next sample") }
            }
        }

        if (calculationSectionsEncoded.isNotEmpty()) {
            Spacer(modifier = Modifier.height(14.dp))
            CalculationStepsCard(
                sections = decodeCalculationStepSections(calculationSectionsEncoded)
            )
        }
        Spacer(modifier = Modifier.height(LabGroupSpacing))
        MsMsdEquationCard(concentrationUnit)
    }
}

@Composable
private fun MsMsdEquationCard(concentrationUnit: ConcentrationUnit) {
    LabFormulaCard {
        Text(
            text = "All concentration terms use ${concentrationUnit.label}.",
            style = MaterialTheme.typography.bodySmall,
            color = LabMutedText
        )
        Text(
            text = "Dilution-corrected sample = Unspiked sample × Dilution factor",
            style = MaterialTheme.typography.bodyMedium,
            color = LabText
        )
        Text(
            text = "MS recovery (%) = ((MS − Unspiked sample) ÷ Spike) × 100",
            style = MaterialTheme.typography.bodyMedium,
            color = LabText
        )
        Text(
            text = "MSD recovery (%) = ((MSD − Unspiked sample) ÷ Spike) × 100",
            style = MaterialTheme.typography.bodyMedium,
            color = LabText
        )
        Text(
            text = "RPD (%) = |MS − MSD| ÷ |(MS + MSD) ÷ 2| × 100",
            style = MaterialTheme.typography.bodyMedium,
            color = LabText
        )
        Text(
            text = "Dilution handling",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = LabBlue
        )
        Text(
            text = "Only the native source result is multiplied by the dilution factor; " +
                "the spike, measured MS/MSD results, recoveries, and RPD are not.",
            style = MaterialTheme.typography.bodySmall,
            color = LabMutedText
        )
        Text(
            text = "RPD compares measured MS/MSD concentrations, not recoveries. No pass/fail decision is made.",
            style = MaterialTheme.typography.bodySmall,
            color = LabMutedText
        )
        Text(CONCENTRATION_CHANGE_GUIDANCE, style = MaterialTheme.typography.bodySmall,
            color = LabMutedText)
    }
}

@Composable
private fun MsMsdInputField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    error: String?,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    unit: ConcentrationUnit? = null,
    imeAction: ImeAction = ImeAction.Next
) {
    LabNumberTextField(
        label = label,
        value = value,
        onValueChange = onValueChange,
        suffix = unit?.label,
        modifier = modifier.fillMaxWidth(),
        supportingText = supportingText,
        error = error,
        imeAction = imeAction
    )
}

@Preview(showBackground = true, widthDp = 320, heightDp = 1000)
@Composable
private fun MsMsdCalculatorNarrowPreview() {
    LabCalculatorTheme {
        MsMsdCalculatorScreen()
    }
}
