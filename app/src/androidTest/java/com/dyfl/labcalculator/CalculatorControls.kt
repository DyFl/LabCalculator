package com.dyfl.labcalculator

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.dyfl.labcalculator.ui.CalculatorTab

/** Fixed destinations and the action dock must already be inside the viewport. */
internal fun ComposeTestRule.tapCalculatorControl(text: String) = when {
    CalculatorTab.entries.any { it.title == text } -> onNodeWithTag("Tab: $text").assertIsDisplayed()
    text == "Calculate" -> onNodeWithText(text).assertIsDisplayed()
    else -> onNodeWithText(text).performScrollTo()
}.performClick()
