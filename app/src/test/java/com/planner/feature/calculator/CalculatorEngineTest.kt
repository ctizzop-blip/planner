package com.planner.feature.calculator

import com.planner.feature.calculator.engine.BinaryOp
import com.planner.feature.calculator.engine.CalcError
import com.planner.feature.calculator.engine.CalcFormat
import com.planner.feature.calculator.engine.CalcKey
import com.planner.feature.calculator.engine.CalcState
import com.planner.feature.calculator.engine.CalculatorEngine
import com.planner.feature.calculator.engine.EntryMode
import com.planner.feature.calculator.engine.Token
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculatorEngineTest {

    /** Types a key sequence like "2+3*4=" (also: r=√, i=1/x, n=±, b=backspace, e=CE, c=C, %). */
    private fun run(keys: String, start: CalcState = CalcState()): CalcState =
        keys.fold(start) { s, ch -> CalculatorEngine.reduce(s, key(ch)) }

    private fun key(ch: Char): CalcKey = when (ch) {
        in '0'..'9' -> CalcKey.Digit(ch - '0')
        '.' -> CalcKey.Decimal
        '+' -> CalcKey.Operator(BinaryOp.Add)
        '-' -> CalcKey.Operator(BinaryOp.Subtract)
        '*' -> CalcKey.Operator(BinaryOp.Multiply)
        '/' -> CalcKey.Operator(BinaryOp.Divide)
        '=' -> CalcKey.Equals
        '%' -> CalcKey.Percent
        'r' -> CalcKey.SquareRoot
        'i' -> CalcKey.Reciprocal
        'n' -> CalcKey.Negate
        'b' -> CalcKey.Backspace
        'e' -> CalcKey.ClearEntry
        'c' -> CalcKey.Clear
        else -> error("unknown key $ch")
    }

    private fun shown(s: CalcState): String =
        if (s.mode == EntryMode.Typing) CalcFormat.formatTyping(s.entryText, '.', ',')
        else CalcFormat.format(s.value, '.', ',')

    private fun assertShows(expected: String, keys: String) = assertEquals(keys, expected, shown(run(keys)))

    // ---- order of operations

    @Test fun multiplicationBeforeAddition() = assertShows("14", "2+3*4=")
    @Test fun divisionBeforeSubtraction() = assertShows("7", "10-6/2=")
    @Test fun leftToRightWithinLevel() = assertShows("2", "8/2/2=")
    @Test fun longMixedExpression() = assertShows("-5", "1+2*3-4*5/2-2=")
    @Test fun runningValueShowsTrailingTerm() {
        assertShows("3", "2+3*")      // can't add yet: shows the pending product term
        assertShows("12", "2+3*4*")   // 3×4
        assertShows("14", "2+3*4+")   // whole expression collapses on +
    }

    @Test fun operatorReplacementUsesLatest() {
        assertShows("6", "2+*3=")
        assertShows("-1", "2*-3=")
    }

    // ---- equals behaviour

    @Test fun repeatedEqualsRepeatsLastOperation() {
        assertShows("56", "2+3*4==")
        assertShows("11", "5+2===")
        assertShows("4", "16/2==")
    }

    @Test fun equalsWithoutOperandUsesDisplayedValue() = assertShows("4", "2+=")

    @Test fun digitAfterEqualsStartsFreshButKeepsRepeat() {
        val s = run("2+3=7")
        assertEquals("7", shown(s))
        assertEquals("10", shown(run("=", s)))
    }

    @Test fun operatorAfterEqualsContinuesFromResult() = assertShows("10", "2+3=*2=")

    // ---- errors

    @Test fun divideByZero() {
        val s = run("5/0=")
        assertEquals(CalcError.DivideByZero, s.error)
        assertEquals(CalcError.Undefined, run("0/0=").error)
        assertEquals(CalcError.DivideByZero, run("0i").error)
        assertEquals(CalcError.InvalidInput, run("9nr").error)
    }

    @Test fun divideByZeroDetectedWhenChaining() = assertEquals(CalcError.DivideByZero, run("5/0+").error)

    @Test fun errorBlocksOperatorsUntilCleared() {
        val err = run("5/0=")
        assertEquals(CalcError.DivideByZero, run("+", err).error)
        val afterDigit = run("7", err)
        assertNull(afterDigit.error)
        assertEquals("7", shown(afterDigit))
        assertNull(run("c", err).error)
        assertNull(run("e", err).error)
    }

    // ---- editing keys

    @Test fun backspaceEditsTypedNumberOnly() {
        assertShows("12", "123b")
        assertShows("0", "5b")
        assertShows("0", "5nb")
        assertShows("5", "2+3=b") // results can't be edited
    }

    @Test fun clearEntryKeepsPendingExpression() = assertShows("7", "2+9e5=")

    @Test fun clearResetsEverythingButMemory() {
        val s = run("5", CalcState()).let { CalculatorEngine.reduce(it, CalcKey.MemoryStore) }
        val cleared = run("+3c", s)
        assertTrue(cleared.tokens.isEmpty())
        assertEquals("0", shown(cleared))
        assertTrue(cleared.hasMemory)
    }

    @Test fun decimalInput() {
        assertShows("0.", ".")
        assertShows("1.5", "1..5")
        assertShows("0.3", ".1+.2=")
    }

    @Test fun negate() {
        assertShows("-12", "12n")
        assertShows("12", "12nn")
        assertShows("-5", "2+3=n")
        assertShows("0", "n")
    }

    @Test fun inputLimitedTo16Digits() = assertShows("1,234,567,890,123,456", "12345678901234567")

    // ---- functions

    @Test fun squareRootAndReciprocal() {
        assertShows("3", "9r")
        assertShows("1.414213562373095", "2r")
        assertShows("0.25", "4i")
        assertShows("5", "2+9r=")
    }

    @Test fun functionLabelsAppearInExpression() {
        val s = run("2+9r")
        assertEquals("√(9)", s.entryLabel)
        val chained = run("+", s)
        assertEquals("√(9)", (chained.tokens[2] as Token.Num).label)
        assertEquals("√(√(16))", run("16rr").entryLabel)
    }

    @Test fun percent() {
        assertShows("10", "200+5%")       // 5% of 200
        assertShows("210", "200+5%=")
        assertShows("0.05", "200*5%")     // with × it's 5/100
        assertShows("10", "200*5%=")
        assertShows("0", "50%")           // no pending operation
    }

    // ---- precision

    @Test fun noFloatingPointErrors() {
        assertShows("0.3", ".1+.2=")
        assertShows("1", "1/3*3=")
        assertShows("0.0000001", ".0000001*1=")
        assertShows("4.35", "4.35*100/100=")
    }

    @Test fun largeNumbersUseScientificNotation() {
        assertShows("1.e+20", "10000000000*10000000000=")
        assertShows("1.e-20", "1/10000000000/10000000000=")
    }

    @Test fun overflowIsAnError() {
        // Squaring repeatedly passes the 1e10000 limit after a handful of steps.
        var t = run("9999999999999999")
        repeat(20) { t = run("*=", t) }
        assertEquals(CalcError.Overflow, t.error)
    }

    // ---- memory

    @Test fun memoryFunctions() {
        var s = run("5")
        s = CalculatorEngine.reduce(s, CalcKey.MemoryStore)
        assertTrue(s.hasMemory)
        s = run("c3", s)
        s = CalculatorEngine.reduce(s, CalcKey.MemoryAdd)        // M = 8
        s = run("c2", s)
        s = CalculatorEngine.reduce(s, CalcKey.MemorySubtract)   // M = 6
        s = run("c", s)
        s = CalculatorEngine.reduce(s, CalcKey.MemoryRecall)
        assertEquals("6", shown(s))
        s = run("+1=", s)
        assertEquals("7", shown(s))
        s = CalculatorEngine.reduce(s, CalcKey.MemoryClear)
        assertFalse(s.hasMemory)
        assertEquals("7", shown(CalculatorEngine.reduce(s, CalcKey.MemoryRecall)))
    }

    @Test fun memoryStoreFinishesTypedNumber() {
        var s = run("12")
        s = CalculatorEngine.reduce(s, CalcKey.MemoryStore)
        assertEquals("3", shown(run("3", s)))
    }

    @Test fun memoryRecallAsOperand() {
        var s = CalculatorEngine.reduce(run("4"), CalcKey.MemoryStore)
        s = run("c10*", s)
        s = CalculatorEngine.reduce(s, CalcKey.MemoryRecall)
        assertEquals("40", shown(run("=", s)))
    }
}
