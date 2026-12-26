package com.dyfl.labcalculator

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.test.platform.app.InstrumentationRegistry
import com.dyfl.labcalculator.presets.*
import com.dyfl.labcalculator.ui.LabCalculatorApp
import com.dyfl.labcalculator.ui.LocalPresetStore
import com.dyfl.labcalculator.ui.theme.LabCalculatorTheme
import java.io.File
import java.util.UUID
import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class ConcentrationUnitsUiTest {
    @get:Rule val compose = createComposeRule()
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val preferencesName = "test_units_${UUID.randomUUID()}"
    private val preferences = context.getSharedPreferences(preferencesName, Context.MODE_PRIVATE)
    private val store = CalculatorPresetStore(context, preferencesName)
    private var renderedDensity: Density? = null

    @After fun cleanUp() { preferences.edit().clear().commit() }

    private fun app(restoration: StateRestorationTester? = null) {
        val content: @androidx.compose.runtime.Composable () -> Unit = {
            renderedDensity = LocalDensity.current
            CompositionLocalProvider(LocalPresetStore provides store) {
                LabCalculatorTheme { LabCalculatorApp() }
            }
        }
        if (restoration == null) compose.setContent(content) else restoration.setContent(content)
    }
    private fun field(label: String) = compose.onNode(hasSetTextAction() and (hasContentDescription(label) or hasText(label)))
    private fun value(label: String, text: String) = field(label).performScrollTo().performTextReplacement(text)
    private fun expect(label: String, text: String) = field(label).assert(
        SemanticsMatcher.expectValue(SemanticsProperties.EditableText, AnnotatedString(text)))
    private fun click(text: String) = compose.tapCalculatorControl(text)
    private fun select(label: String, option: String) {
        compose.onNodeWithContentDescription(label).performScrollTo().performClick()
        compose.onNode(hasText(option) and hasAnyAncestor(isPopup())).performClick()
    }
    private fun selectThenCalculate(label: String, option: String) {
        val calculate = compose.onNodeWithText("Calculate").fetchSemanticsNode()
            .config[SemanticsActions.OnClick].action!!
        compose.onNodeWithContentDescription(label).performScrollTo().performClick()
        val choose = compose.onNode(hasText(option) and hasAnyAncestor(isPopup()))
            .fetchSemanticsNode().config[SemanticsActions.OnClick].action!!
        compose.runOnIdle {
            choose()
            calculate()
        }
    }

    @Test fun volumeChangeThenCalculateReadsCurrentLitersBeforeRecomposition() {
        app()
        click("Molarity")
        value("Target molarity", "0.02")
        value("Final solution volume", "250")
        value("Molar mass", "58.44")
        selectThenCalculate("Unit for Final solution volume", "L")
        expect("Final solution volume", "0.25")
        compose.onNodeWithText("0.29220 g").assertExists()
        click("Calculation Steps")
        compose.onNodeWithText("Volume is already in liters: 0.25 L.", substring = true).assertExists()
    }

    @Test fun sharedUnitChangeThenCalculateUsesCurrentConcentrationsBeforeRecomposition() {
        app()
        click("MS/MSD")
        msValues()
        selectThenCalculate("Shared concentration unit", "PPM (parts per million)")
        expect("Unspiked sample concentration", "0.005")
        compose.onNodeWithText("0.05 PPM").assertExists()
        compose.onNodeWithText("100.00%").assertExists()
        compose.onNodeWithText("90.00%").assertExists()
        compose.onNodeWithText("9.52%").assertExists()
        click("Calculation Steps")
        compose.onNodeWithText("Dilution-corrected sample concentration = 0.05 PPM.", substring = true).assertExists()
    }

    @Test fun dilutionEditThenCalculateValidatesTheLatestTextBeforeRecomposition() {
        app()
        value("Stock concentration (C₁)", "1")
        value("Target concentration (C₂)", "200")
        value("Final solution volume (V₂)", "50")
        val edit = field("Target concentration (C₂)").fetchSemanticsNode()
            .config[SemanticsActions.SetText].action!!
        val calculate = compose.onNodeWithText("Calculate").fetchSemanticsNode()
            .config[SemanticsActions.OnClick].action!!
        compose.runOnIdle {
            edit(AnnotatedString("1001"))
            calculate()
        }
        compose.onNodeWithText("Target concentration cannot exceed the stock concentration.").assertExists()
        compose.onNodeWithTag("Result card: Stock to transfer").assertDoesNotExist()
        compose.runOnIdle {
            edit(AnnotatedString("200"))
            calculate()
        }
        compose.onNodeWithText("10 mL")
            .assertExists()
    }

    @Test fun focusedKeyboardSwitchPreservesTextAndDoneCopiesRoundedZeroContext() {
        app()
        click("RPD")
        value("Original result", "100")
        compose.onNodeWithContentDescription("Use full keyboard for signs and exponents")
            .assertIsDisplayed().performClick()
        expect("Original result", "100")
        field("Original result").assertIsFocused().performTextReplacement("-1e2")
        field("Original result").performImeAction()
        field("Replicate result").assertIsFocused().performTextReplacement("-100.004")
        compose.onNodeWithContentDescription("Use numeric keyboard").performClick()
        expect("Replicate result", "-100.004")
        compose.onNodeWithContentDescription("Calculate now").assertIsDisplayed().performClick()
        val text = "0.00% (positive before rounding)"
        compose.onNodeWithText(text).assertIsDisplayed()
        compose.onNodeWithContentDescription("Calculate now").assertDoesNotExist()
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Test", "Before"))
        compose.onNodeWithContentDescription("Copy Relative Percent Difference").performScrollTo().performClick()
        compose.waitUntil { clipboard.primaryClip?.getItemAt(0)?.text?.toString() == text }
    }

    @Test fun exactDilutionWarningSurvivesCopyAndRestoration() {
        val restoration = StateRestorationTester(compose)
        app(restoration)
        value("Stock concentration (C₁)", "1")
        value("Target concentration (C₂)", "999.99999")
        value("Final solution volume (V₂)", "1.234567")
        click("Calculate")
        val text = "Rounding would hide the dilution. Use these exact volumes. " +
            "Transfer 1.23456698765433 mL of stock and make up to 1.234567 mL final solution volume."
        compose.onNodeWithText("1.23456698765433 mL").assertExists()
        compose.onNodeWithText("Rounding would hide the dilution.", substring = true).assertExists()
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithText("1.23456698765433 mL").assertExists()
        compose.onNodeWithText("Rounding would hide the dilution.", substring = true).assertExists()
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Test", "Before"))
        compose.onNodeWithContentDescription("Copy Stock to transfer").performScrollTo().performClick()
        compose.waitUntil { clipboard.primaryClip?.getItemAt(0)?.text?.toString() ==
            "Stock: 1 PPM · Target: 999.99999 PPB\n$text" }
    }

    private fun msValues() {
        value("Unspiked sample concentration", "5")
        value("Sample dilution factor", "10")
        value("Added spike concentration", "50")
        value("Measured MS concentration", "55")
        value("Measured MSD concentration", "50")
    }
    private fun textFitsAndScreenshot(name: String) {
        compose.waitForIdle()
        compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult),
            useUnmergedTree = true).fetchSemanticsNodes().forEach { node ->
            val layouts = mutableListOf<TextLayoutResult>()
            node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
            layouts.forEach { layout ->
                assertFalse("Clipped text: ${layout.layoutInput.text}", layout.multiParagraph.didExceedMaxLines ||
                    (0 until layout.lineCount).any { line ->
                        layout.getLineLeft(line) < -1f || layout.getLineRight(line) > layout.size.width + 1f ||
                            layout.getLineBottom(line) > layout.size.height + 1f
                    })
            }
        }
        val directory = File(context.getExternalFilesDir(null), "concentration-units").apply { mkdirs() }
        val density = checkNotNull(renderedDensity)
        File(directory, "viewport.txt").writeText("Width=" +
            "${compose.onAllNodes(isRoot()).fetchSemanticsNodes().maxOf { it.size.width } / density.density}dp; fontScale=${density.fontScale}")
        if (captureScreenshotsEnabled()) File(directory, "$name.png").outputStream().use {
            instrumentation.uiAutomation.takeScreenshot().compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    @Test fun dilutionCompatibleChangesPreserveQuantityClearResultsAndRestore() {
        val restoration = StateRestorationTester(compose)
        app(restoration)
        value("Stock concentration (C₁)", "10")
        value("Target concentration (C₂)", "200")
        value("Final solution volume (V₂)", "50")
        click("Calculate")
        select("Unit for Stock concentration (C₁)", "PPB (parts per billion)")
        expect("Stock concentration (C₁)", "10000")
        compose.onNodeWithTag("Result card: Stock to transfer").assertDoesNotExist()
        compose.onNodeWithText("Calculation Steps").assertDoesNotExist()
        select("Unit for Target concentration (C₂)", "PPM (parts per million)")
        expect("Target concentration (C₂)", "0.2")
        click("RPD")
        click("Dilution")
        restoration.emulateSavedInstanceStateRestore()
        expect("Stock concentration (C₁)", "10000")
        expect("Target concentration (C₂)", "0.2")
        click("Calculate")
        compose.onNodeWithText("1 mL").assertExists()
    }

    @Test fun dilutionFamilyResetIsExplicitRestorableAndKeepsVolumeErrors() {
        val restoration = StateRestorationTester(compose)
        app(restoration)
        value("Stock concentration (C₁)", "10")
        value("Target concentration (C₂)", "200")
        value("Final solution volume (V₂)", "0")
        click("Calculate")
        select("Unit for Stock concentration (C₁)", "mg/L (milligrams per liter)")
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithText("Clear values and change units?").assertExists()
        compose.onNodeWithText("Cancel").performClick()
        expect("Stock concentration (C₁)", "10")
        select("Unit for Stock concentration (C₁)", "mg/L (milligrams per liter)")
        textFitsAndScreenshot("dilution-family-reset")
        compose.onNodeWithText("Clear and change").performClick()
        expect("Stock concentration (C₁)", "")
        expect("Target concentration (C₂)", "")
        expect("Final solution volume (V₂)", "0")
        compose.onNodeWithText("Final solution volume must be greater than zero.").assertExists()
        select("Unit for Target concentration (C₂)", "µg/L (micrograms per liter)")
        value("Stock concentration (C₁)", "10")
        value("Target concentration (C₂)", "200")
        value("Final solution volume (V₂)", "50")
        click("Calculate")
        textFitsAndScreenshot("dilution-mass-result")
        val instruction = "Transfer 1 mL of stock and make up to 50 mL final solution volume."
        compose.onNodeWithText("1 mL").assertExists()
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        compose.runOnIdle { clipboard.setPrimaryClip(ClipData.newPlainText("Test", "Before")) }
        compose.onNodeWithContentDescription("Copy Stock to transfer").performScrollTo().performClick()
        compose.waitUntil { clipboard.primaryClip?.getItemAt(0)?.text?.toString() ==
            "Stock: 10 mg/L · Target: 200 µg/L\n$instruction" }
        click("Calculation Steps")
        compose.onNodeWithText("Divide and cancel µg/L", substring = true).assertExists()
    }

    @Test fun dilutionInvalidInputBlocksUnitChangeAndKeepsUnrelatedErrors() {
        app()
        value("Stock concentration (C₁)", "bad")
        value("Target concentration (C₂)", "200")
        click("Calculate")
        select("Unit for Stock concentration (C₁)", "PPB (parts per billion)")
        expect("Stock concentration (C₁)", "bad")
        compose.onNodeWithContentDescription("Unit for Stock concentration (C₁)").assertTextContains("PPM")
        compose.onNodeWithText("Units unchanged.", substring = true).assertExists()
        compose.onNodeWithText("Enter the final solution volume.").assertExists()
        value("Stock concentration (C₁)", "10")
        select("Unit for Stock concentration (C₁)", "PPB (parts per billion)")
        expect("Stock concentration (C₁)", "10000")
        compose.onNodeWithText("Enter the final solution volume.").assertExists()
    }

    @Test fun sharedMsMsdUnitConvertsAllConcentrationsAndNextSampleKeepsPreparation() {
        val restoration = StateRestorationTester(compose)
        app(restoration)
        click("MS/MSD")
        msValues()
        click("Calculate")
        select("Shared concentration unit", "PPM (parts per million)")
        expect("Unspiked sample concentration", "0.005")
        expect("Added spike concentration", "0.05")
        expect("Measured MS concentration", "0.055")
        expect("Measured MSD concentration", "0.05")
        expect("Sample dilution factor", "10")
        compose.onAllNodesWithContentDescription("Unit for", substring = true).assertCountEquals(0)
        compose.onNodeWithTag("Result card: Dilution-corrected sample concentration").assertDoesNotExist()
        click("Dilution")
        click("MS/MSD")
        restoration.emulateSavedInstanceStateRestore()
        expect("Measured MS concentration", "0.055")
        compose.onNodeWithContentDescription("Shared concentration unit").assertTextContains("PPM")
        click("Calculate")
        compose.onNodeWithText("0.05 PPM").assertExists()
        compose.onNodeWithText("100.00%").assertExists()
        compose.onNodeWithText("90.00%").assertExists()
        compose.onNodeWithText("9.52%").assertExists()
        click("Next sample")
        expect("Unspiked sample concentration", "")
        expect("Measured MS concentration", "")
        expect("Measured MSD concentration", "")
        expect("Added spike concentration", "0.05")
        expect("Sample dilution factor", "10")
        click("Clear all")
        expect("Added spike concentration", "")
        expect("Sample dilution factor", "1")
        compose.onNodeWithContentDescription("Shared concentration unit").assertTextContains("PPB")
    }

    @Test fun sharedMsMsdConversionIsAtomicForInvalidFieldsAndPreservesBlankAndFactorErrors() {
        app()
        click("MS/MSD")
        value("Sample dilution factor", "0")
        value("Added spike concentration", "50")
        value("Measured MS concentration", "bad")
        value("Measured MSD concentration", "50")
        click("Calculate")
        select("Shared concentration unit", "PPM (parts per million)")
        expect("Added spike concentration", "50")
        expect("Measured MS concentration", "bad")
        expect("Measured MSD concentration", "50")
        compose.onNodeWithContentDescription("Shared concentration unit").assertTextContains("PPB")
        compose.onNodeWithText("Units unchanged.", substring = true).assertExists()
        value("Measured MS concentration", "55")
        select("Shared concentration unit", "PPM (parts per million)")
        expect("Unspiked sample concentration", "")
        expect("Added spike concentration", "0.05")
        expect("Measured MS concentration", "0.055")
        expect("Measured MSD concentration", "0.05")
        compose.onNodeWithText("The sample dilution factor must be greater than zero.").assertExists()
        compose.onNodeWithText("Enter the unspiked sample concentration.").assertExists()
        select("Shared concentration unit", "mg/L (milligrams per liter)")
        compose.onNodeWithText("Clear and change").performClick()
        expect("Added spike concentration", "")
        expect("Sample dilution factor", "0")
        compose.onNodeWithText("The sample dilution factor must be greater than zero.").assertExists()
    }

    @Test fun msMsdMassUnitsCopyRestoreAndRequireReentryAcrossFamilies() {
        val restoration = StateRestorationTester(compose)
        app(restoration)
        click("MS/MSD")
        msValues()
        click("Calculate")
        select("Shared concentration unit", "µg/L (micrograms per liter)")
        compose.onNodeWithText("Cancel").performClick()
        compose.onNodeWithText("50 PPB").assertExists()
        select("Shared concentration unit", "µg/L (micrograms per liter)")
        textFitsAndScreenshot("ms-family-reset")
        compose.onNodeWithText("Clear and change").performClick()
        listOf("Unspiked sample concentration", "Added spike concentration", "Measured MS concentration", "Measured MSD concentration")
            .forEach { expect(it, "") }
        expect("Sample dilution factor", "10")
        msValues()
        select("Shared concentration unit", "mg/L (milligrams per liter)")
        click("Calculate")
        compose.onNodeWithText("0.05 mg/L").assertExists()
        textFitsAndScreenshot("ms-mass-result")
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        compose.runOnIdle { clipboard.setPrimaryClip(ClipData.newPlainText("Test", "Before")) }
        compose.onNodeWithContentDescription("Copy Dilution-corrected sample concentration").performScrollTo().performClick()
        compose.waitUntil { clipboard.primaryClip?.getItemAt(0)?.text?.toString() == "0.05 mg/L" }
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithText("0.05 mg/L").assertExists()
        compose.onNodeWithText("Assumes spiking after dilution", substring = true).performScrollTo().assertExists()
        textFitsAndScreenshot("ms-mass-basis-guidance")
        select("Shared concentration unit", "µg/L (micrograms per liter)")
        compose.onNodeWithText("0.05 mg/L").assertDoesNotExist()
        click("Calculate")
        compose.onNodeWithText("50 µg/L").assertExists()
    }

    @Test fun oldAndNewPresetsLoadWithoutReinterpretingUnitsAndPreserveUnavailableRecords() {
        val old = "1|old|Legacy|MS_MSD|10|50|PPB"
        val future = "2|future|Future|MS_MSD|1|50|PPB"
        preferences.edit().putStringSet("v1_MS_MSD", setOf(old, future)).commit()
        app()
        click("MS/MSD")
        click("Presets")
        compose.onNodeWithText("Legacy").performClick()
        expect("Added spike concentration", "50")
        compose.onNodeWithContentDescription("Shared concentration unit").assertTextContains("PPB")
        msValues()
        select("Shared concentration unit", "mg/L (milligrams per liter)")
        compose.onNodeWithText("Clear and change").performClick()
        value("Added spike concentration", "0.05")
        click("Presets")
        compose.onNodeWithText("Save preset").performClick()
        field("Preset name").performTextInput("Mass daily")
        compose.onNodeWithText("Save").performClick()
        compose.waitUntil { store.load(PresetKind.MS_MSD).presets.size == 2 }
        compose.waitUntil { compose.onAllNodesWithText("Preset name").fetchSemanticsNodes().isEmpty() }
        click("Clear all")
        click("Presets")
        compose.onNodeWithText("Mass daily").performClick()
        expect("Added spike concentration", "0.05")
        expect("Sample dilution factor", "10")
        expect("Unspiked sample concentration", "")
        compose.onNodeWithContentDescription("Shared concentration unit").assertTextContains("mg/L")
        assertTrue(preferences.getStringSet("v1_MS_MSD", emptySet())!!.containsAll(setOf(old, future)))
        assertTrue(store.load(PresetKind.MS_MSD) is PresetLoadResult.PartiallyAvailable)
    }

    @Test fun twoSwapsBeforeRecompositionRestoreTheOriginalQuantityAndUnits() {
        app()
        click("Convert")
        value("Value to convert", "2")
        click("Calculate")
        compose.onNodeWithText("2000 µg").assertExists()

        val swap = compose.onNodeWithContentDescription("Swap units").fetchSemanticsNode()
            .config[SemanticsActions.OnClick].action!!
        // Separate performClick calls would wait for recomposition between taps.
        compose.runOnIdle {
            swap()
            swap()
        }

        expect("Value to convert", "2")
        compose.onNodeWithContentDescription("Starting unit").assertTextContains("milligrams (mg)")
        compose.onNodeWithContentDescription("Destination unit").assertTextContains("micrograms (µg)")
        compose.onNodeWithTag("Result card: Converted result").assertDoesNotExist()
        compose.onNodeWithText("Calculation Steps").assertDoesNotExist()
    }

    @Test fun swapThenCalculateBeforeRecompositionUsesSwappedUnitsForResultStepsAndCopy() {
        app()
        click("Convert")
        value("Value to convert", "2")
        val swap = compose.onNodeWithContentDescription("Swap units").fetchSemanticsNode()
            .config[SemanticsActions.OnClick].action!!
        val calculate = compose.onNodeWithText("Calculate").fetchSemanticsNode()
            .config[SemanticsActions.OnClick].action!!
        compose.runOnIdle {
            swap()
            calculate()
        }

        expect("Value to convert", "2000")
        compose.onNodeWithContentDescription("Starting unit").assertTextContains("micrograms (µg)")
        compose.onNodeWithContentDescription("Destination unit").assertTextContains("milligrams (mg)")
        compose.onNodeWithText("2 mg").assertExists()
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Test", "Before"))
        compose.onNodeWithContentDescription("Copy Converted result").performScrollTo().performClick()
        compose.waitUntil { clipboard.primaryClip?.getItemAt(0)?.text?.toString() == "2 mg" }
        click("Calculation Steps")
        compose.onNodeWithText("Conversion factor: 1 µg = 0.001 mg.", substring = true).assertExists()
        compose.onNodeWithText("Result = 2 mg.", substring = true).assertExists()
    }

    @Test fun newConcentrationAndMassUnitsKeepQuantitiesAcrossRestoration() {
        val restore = StateRestorationTester(compose)
        app(restore)
        click("Molarity")
        value("Target molarity", "0.0025")
        value("Final solution volume", "100")
        value("Molar mass", "58.44")
        select("Unit for Target molarity", "mM (0.001 mol/L)")
        expect("Target molarity", "2.5")
        click("Calculate")
        compose.onNodeWithText("0.014610 g").assertExists()
        select("Mass unit", "mg")
        compose.onNodeWithText("14.610 mg").assertExists()
        restore.emulateSavedInstanceStateRestore()
        compose.onNodeWithText("14.610 mg").assertExists()
        select("Unit for Target molarity", "µM (0.000001 mol/L)")
        expect("Target molarity", "2500")
        compose.onNodeWithText("14.610 mg").assertDoesNotExist()
        click("Dilution")
        select("Unit for Stock concentration (C₁)", "µg/L (micrograms per liter)")
        value("Stock concentration (C₁)", "1")
        value("Target concentration (C₂)", "0.1")
        select("Unit for Target concentration (C₂)", "ng/L (nanograms per liter)")
        expect("Target concentration (C₂)", "100")
        value("Final solution volume (V₂)", "50")
        click("Calculate")
        compose.onNodeWithText("5 mL").assertExists()
    }

    @Test fun molarityAndConverterPreserveQuantitiesAndRejectInvalidUnitChanges() {
        app()
        click("Molarity")
        value("Target molarity", "0.02")
        value("Final solution volume", "250")
        value("Molar mass", "58.44")
        click("Calculate")
        select("Unit for Final solution volume", "L")
        expect("Final solution volume", "0.25")
        compose.onNodeWithText("0.29220 g").assertDoesNotExist()
        click("Calculate")
        compose.onNodeWithText("0.29220 g").assertExists()
        value("Final solution volume", "bad")
        select("Unit for Final solution volume", "mL")
        expect("Final solution volume", "bad")
        compose.onNodeWithContentDescription("Unit for Final solution volume").assertTextContains("L")
        click("Convert")
        value("Value to convert", "2")
        click("Calculate")
        select("Starting unit", "grams (g)")
        expect("Value to convert", "0.002")
        compose.onNodeWithText("2000 µg").assertDoesNotExist()
        compose.onNodeWithContentDescription("Swap units").performScrollTo().performClick()
        expect("Value to convert", "2000")
        click("Calculate")
        compose.onNodeWithText("0.002 g").assertExists()
        value("Value to convert", "bad")
        click("Calculate")
        compose.onNodeWithContentDescription("Swap units").performScrollTo().performClick()
        expect("Value to convert", "bad")
        compose.onNodeWithContentDescription("Starting unit").assertTextContains("micrograms (µg)")
        select("Destination unit", "milligrams (mg)")
        compose.onNodeWithText("Enter a valid number", substring = true).assertExists()
        select("Category", "Volume")
        compose.onNodeWithText("Cancel").performClick()
        expect("Value to convert", "bad")
        select("Category", "Volume")
        compose.onNodeWithText("Clear and change").performClick()
        expect("Value to convert", "")
        compose.onNodeWithText("Enter a valid number", substring = true).assertDoesNotExist()
    }
}
