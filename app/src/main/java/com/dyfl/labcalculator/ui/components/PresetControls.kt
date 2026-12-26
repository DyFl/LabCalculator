package com.dyfl.labcalculator.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.TextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.dyfl.labcalculator.presets.CalculatorPresetStore
import com.dyfl.labcalculator.presets.DeletePresetResult
import com.dyfl.labcalculator.presets.MAX_PRESET_NAME_LENGTH
import com.dyfl.labcalculator.presets.PresetKind
import com.dyfl.labcalculator.presets.PresetSettings
import com.dyfl.labcalculator.presets.SavePresetResult
import com.dyfl.labcalculator.presets.PresetLoadResult
import com.dyfl.labcalculator.presets.message
import com.dyfl.labcalculator.presets.validationError
import com.dyfl.labcalculator.ui.theme.LabError
import com.dyfl.labcalculator.ui.theme.LabMutedText
import com.dyfl.labcalculator.ui.theme.LabControlShape
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal val LocalPresetStore = staticCompositionLocalOf<CalculatorPresetStore?> { null }

@Composable
internal fun PresetControls(
    kind: PresetKind,
    description: String,
    currentSettings: () -> PresetSettings,
    onApply: (PresetSettings) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val providedStore = LocalPresetStore.current
    val inspectionMode = LocalInspectionMode.current
    val store = remember(context, providedStore, inspectionMode) {
        providedStore ?: if (inspectionMode) null else CalculatorPresetStore(context)
    }
    var loadResult by remember(store, kind) {
        mutableStateOf(store?.load(kind) ?: PresetLoadResult.Empty)
    }
    val presets = loadResult.presets
    var showSaveDialog by rememberSaveable { mutableStateOf(false) }
    var showLoadDialog by rememberSaveable { mutableStateOf(false) }
    var name by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    var nameError by rememberSaveable { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val settingsSnapshot = currentSettings()
    LaunchedEffect(settingsSnapshot) { error = null }
    DisposableEffect(store, kind) {
        val unsubscribe = store?.let { observedStore ->
            observedStore.observe(kind) { loadResult = observedStore.load(kind) }
        }
        onDispose { unsubscribe?.invoke() }
    }

    TextButton(
        onClick = {
            error = null
            loadResult = store?.load(kind) ?: PresetLoadResult.Empty
            showLoadDialog = true
        },
        modifier = modifier.heightIn(min = 48.dp),
        shape = LabControlShape,
        colors = ButtonDefaults.textButtonColors(
            contentColor = Color.White, containerColor = Color(0x55081038)),
        contentPadding = PaddingValues(horizontal = 12.dp)
    ) { Text("Presets") }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { if (!busy) showSaveDialog = false },
            title = { Text("Save preset") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(settingsSnapshot.summary(), style = MaterialTheme.typography.bodyMedium)
                    Text(description, style = MaterialTheme.typography.bodySmall, color = LabMutedText)
                    TextField(
                        shape = LabControlShape,
                        value = name,
                        onValueChange = {
                            name = it.take(MAX_PRESET_NAME_LENGTH)
                            nameError = null
                        },
                        label = { Text("Preset name") },
                        singleLine = true,
                        enabled = !busy,
                        isError = nameError != null,
                        supportingText = { nameError?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall, color = LabError)
                        } }
                    )
                }
            },
            confirmButton = {
                TextButton(
                    shape = LabControlShape,
                    enabled = !busy && store != null,
                    onClick = {
                        val settings = currentSettings()
                        busy = true
                        scope.launch {
                            val result = withContext(Dispatchers.IO) {
                                checkNotNull(store).save(name, settings)
                            }
                            busy = false
                            when (result) {
                                is SavePresetResult.Saved -> {
                                    loadResult = store?.load(kind) ?: PresetLoadResult.Empty
                                    showSaveDialog = false
                                    error = null
                                }
                                is SavePresetResult.Invalid -> nameError = result.message
                            }
                        }
                    }
                ) { Text(if (busy) "Saving…" else "Save") }
            },
            dismissButton = {
                TextButton(shape = LabControlShape, enabled = !busy,
                    onClick = { showSaveDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showLoadDialog) {
        val listScroll = rememberScrollState()
        AlertDialog(
            onDismissRequest = { if (!busy) showLoadDialog = false },
            title = { Text("Presets") },
            text = {
                Column(modifier = Modifier.heightIn(max = 360.dp)
                    .verticalScroll(listScroll)) {
                    error?.let { Text(it, color = LabError) }
                    loadResult.message?.let { Text(it) }
                    presets.forEach { preset ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(
                                shape = LabControlShape,
                                enabled = !busy,
                                onClick = {
                                    onApply(preset.settings)
                                    showLoadDialog = false
                                    error = null
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(Modifier.fillMaxWidth()) {
                                    Text(preset.name)
                                    Text(preset.settings.summary(), color = LabMutedText,
                                        style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            TextButton(
                                shape = LabControlShape,
                                enabled = !busy,
                                onClick = {
                                    busy = true
                                    scope.launch {
                                        val result = withContext(Dispatchers.IO) {
                                            checkNotNull(store).delete(preset)
                                        }
                                        busy = false
                                        when (result) {
                                            DeletePresetResult.Deleted -> {
                                                loadResult = checkNotNull(store).load(kind)
                                                error = null
                                            }
                                            is DeletePresetResult.Invalid -> {
                                                error = result.message
                                                listScroll.scrollTo(0)
                                            }
                                        }
                                    }
                                },
                                modifier = Modifier.semantics {
                                    contentDescription = "Delete ${preset.name}"
                                }
                            ) { Text("Delete") }
                        }
                    }
                }
            },
            confirmButton = {
                androidx.compose.material3.Button(
                    shape = LabControlShape, enabled = !busy && store != null,
                    onClick = {
                        error = currentSettings().validationError()
                        if (error == null) {
                            name = ""
                            nameError = null
                            showLoadDialog = false
                            showSaveDialog = true
                        } else {
                            scope.launch { listScroll.scrollTo(0) }
                        }
                    }
                ) { Text("Save preset") }
            },
            dismissButton = {
                TextButton(shape = LabControlShape, enabled = !busy,
                    onClick = { showLoadDialog = false }) { Text("Close") }
            }
        )
    }
}

private fun PresetSettings.summary(): String = when (this) {
    is PresetSettings.Dilution -> with(input) {
        "$stockConcentration ${stockUnit.label} → $finalConcentration ${finalUnit.label} · $finalSolutionVolumeMl mL"
    }
    is PresetSettings.MsMsd -> "${dilutionFactor}× dilution · $finalSpikeConcentration ${concentrationUnit.label} added"
    is PresetSettings.Conversion -> "${fromUnit.symbol} → ${toUnit.symbol}"
    is PresetSettings.MolarityMass -> with(input) {
        "$molarity ${molarityUnit.label} · $finalSolutionVolume ${volumeUnit.label} · $formulaWeight g/mol → ${weighingUnit.label}"
    }
}
