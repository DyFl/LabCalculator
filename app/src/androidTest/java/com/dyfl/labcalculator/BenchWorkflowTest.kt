package com.dyfl.labcalculator

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.AnnotatedString
import androidx.test.platform.app.InstrumentationRegistry
import com.dyfl.labcalculator.calculation.ConcentrationUnit
import com.dyfl.labcalculator.presets.CalculatorPresetStore
import com.dyfl.labcalculator.presets.PresetKind
import com.dyfl.labcalculator.presets.PresetSettings
import com.dyfl.labcalculator.ui.LabCalculatorApp
import com.dyfl.labcalculator.ui.LocalPresetStore
import com.dyfl.labcalculator.ui.theme.LabCalculatorTheme
import java.util.UUID
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class BenchWorkflowTest {
    @get:Rule val compose = createComposeRule()
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val preferencesName = "test_workflow_${UUID.randomUUID()}"
    private val store = CalculatorPresetStore(context, preferencesName)

    @After
    fun cleanUp() {
        context.getSharedPreferences(preferencesName, Context.MODE_PRIVATE).edit().clear().commit()
    }

    private fun app() {
        compose.setContent {
            CompositionLocalProvider(LocalPresetStore provides store) {
                LabCalculatorTheme { LabCalculatorApp() }
            }
        }
    }

    private fun field(label: String) = compose.onNode(
        hasSetTextAction() and (hasText(label) or hasContentDescription(label)))
    private fun click(text: String) = compose.tapCalculatorControl(text)
    private fun assertEmpty(label: String) = field(label).assert(
        SemanticsMatcher.expectValue(SemanticsProperties.EditableText, AnnotatedString("")))

    @Test
    fun copyIncludesUnitsAndWorkingExpandsOnRequest() {
        app()
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        compose.runOnIdle { clipboard.setPrimaryClip(ClipData.newPlainText("Test", "Before copying")) }
        field("Stock concentration (C₁)").performTextInput("10")
        field("Target concentration (C₂)").performTextInput("200")
        field("Final solution volume (V₂)").performTextInput("50")
        click("Calculate")
        compose.onNodeWithText("1 mL").assertExists()
        compose.onNodeWithText("Bring to 50 mL total volume, including the stock.", substring = true).assertExists()
        compose.onNodeWithText("Exact stock transfer", substring = true).assertDoesNotExist()
        compose.onNodeWithContentDescription("Copy Stock to transfer")
            .performScrollTo().performClick()
        compose.waitUntil {
            clipboard.primaryClip?.getItemAt(0)?.text?.toString() ==
                "Stock: 10 PPM · Target: 200 PPB\nTransfer 1 mL of stock and make up to 50 mL final solution volume."
        }
        click("Calculation Steps")
        compose.onNodeWithText("Exact stock transfer", substring = true).assertExists()
    }

    @Test
    fun savedDilutionRecipeLoadsInputsAndRequiresFreshCalculation() {
        app()
        field("Stock concentration (C₁)").performTextInput("10")
        field("Target concentration (C₂)").performTextInput("200")
        field("Final solution volume (V₂)").performTextInput("50")
        click("Calculate")
        click("Presets")
        compose.onNodeWithText("Save preset").performClick()
        compose.onNodeWithText("Save concentrations and final volume as a preparation recipe.").assertExists()
        field("Preset name").performTextInput("Daily standard")
        compose.onNodeWithText("Save").performClick()
        compose.waitUntil { store.load(PresetKind.DILUTION).presets.size == 1 }
        compose.waitUntil { compose.onAllNodesWithText("Preset name").fetchSemanticsNodes().isEmpty() }
        compose.waitForIdle()
        click("Clear all")
        click("Presets")
        compose.onNodeWithText("Daily standard").performClick()
        field("Stock concentration (C₁)").assertTextContains("10")
        field("Target concentration (C₂)").assertTextContains("200")
        field("Final solution volume (V₂)").assertTextContains("50")
        compose.onNodeWithText("1 mL").assertDoesNotExist()
        click("Calculate")
        compose.onNodeWithText("1 mL").assertExists()
    }

    @Test
    fun nextSampleKeepsPreparationAndLoadedPresetsClearMeasurements() {
        store.save("Metals daily", PresetSettings.MsMsd("10", "50", ConcentrationUnit.PPM))
        app()
        click("MS/MSD")
        click("Presets")
        compose.onNodeWithText("Metals daily").performClick()
        field("Unspiked sample concentration").performTextInput("5")
        field("Measured MS concentration").performTextInput("55")
        field("Measured MSD concentration").performTextInput("50")
        click("Calculate")
        compose.onNodeWithText("50 PPM").assertExists()
        click("Next sample")
        assertEmpty("Unspiked sample concentration")
        assertEmpty("Measured MS concentration")
        assertEmpty("Measured MSD concentration")
        field("Sample dilution factor").assertTextContains("10")
        field("Added spike concentration").assertTextContains("50")
        compose.onNodeWithText("50 PPM").assertDoesNotExist()
        field("Measured MS concentration").performTextInput("1")
        click("Presets")
        compose.onNodeWithText("Metals daily").performClick()
        assertEmpty("Measured MS concentration")
        assertEquals("10", (store.load(PresetKind.MS_MSD).presets.single().settings as PresetSettings.MsMsd).dilutionFactor)
    }

    @Test
    fun undefinedRpdKeepsOtherResultsAndClearsOnEdit() {
        app()
        click("MS/MSD")
        field("Unspiked sample concentration").performTextInput("5")
        field("Sample dilution factor").performTextReplacement("10")
        field("Added spike concentration").performTextInput("50")
        field("Measured MS concentration").performTextInput("0")
        field("Measured MSD concentration").performTextInput("0")
        click("Calculate")
        compose.onNodeWithText("50 PPB").assertExists()
        compose.onAllNodesWithText("-10.00%").assertCountEquals(2)
        compose.onNodeWithText("Undefined").assertExists()
        compose.onNodeWithContentDescription("Copy MS/MSD RPD").assertIsNotEnabled()
        field("Measured MSD concentration").performTextReplacement("1")
        compose.onNodeWithText("Undefined").assertDoesNotExist()
        compose.onNodeWithText("50 PPB").assertDoesNotExist()
    }
}
