package com.planner.feature.calculator

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import com.planner.R
import com.planner.feature.calculator.engine.CalcState
import com.planner.feature.calculator.engine.CalculatorEngine
import com.planner.ui.theme.AeroTheme
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class CalculatorScreenTest {
    @get:Rule val compose = createComposeRule()

    @Before
    fun setUp() {
        compose.setContent {
            AeroTheme(darkTheme = false) {
                var state by remember { mutableStateOf(CalcState()) }
                CalculatorContent(state, onKey = { state = CalculatorEngine.reduce(state, it) })
            }
        }
    }

    private fun press(vararg tags: String) = tags.forEach { compose.onNodeWithTag(it).performClick() }

    @Test
    fun followsOrderOfOperationsAndShowsPendingExpression() {
        press("key_2", "key_add", "key_3", "key_multiply")
        compose.onNodeWithTag(CalcTags.EXPRESSION).assertTextEquals("2 + 3 ×")
        press("key_4", "key_equals")
        compose.onNodeWithTag(CalcTags.RESULT).assertTextEquals("14")
        compose.onNodeWithTag(CalcTags.EXPRESSION).assertTextEquals("")
        press("key_equals")
        compose.onNodeWithTag(CalcTags.RESULT).assertTextEquals("56")
    }

    @Test
    fun showsDivideByZeroMessage() {
        press("key_5", "key_divide", "key_0", "key_equals")
        val message = InstrumentationRegistry.getInstrumentation().targetContext.getString(R.string.calc_error_divide_by_zero)
        compose.onNodeWithTag(CalcTags.RESULT).assertTextEquals(message)
        press("key_c")
        compose.onNodeWithTag(CalcTags.RESULT).assertTextEquals("0")
    }

    @Test
    fun memoryIndicatorFollowsMemory() {
        press("key_7", "key_ms")
        compose.onNodeWithTag(CalcTags.MEMORY).assertExists()
        press("key_c", "key_mr")
        compose.onNodeWithTag(CalcTags.RESULT).assertTextEquals("7")
    }
}
