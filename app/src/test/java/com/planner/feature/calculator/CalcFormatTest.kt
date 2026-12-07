package com.planner.feature.calculator

import com.planner.feature.calculator.engine.CalcFormat
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal

class CalcFormatTest {
    private fun us(v: String) = CalcFormat.format(BigDecimal(v), '.', ',')

    @Test fun groupsThousands() {
        assertEquals("1,234,567.89", us("1234567.89"))
        assertEquals("-1,000", us("-1000"))
        assertEquals("999", us("999"))
    }

    @Test fun usesLocaleSeparators() {
        assertEquals("1.234.567,5", CalcFormat.format(BigDecimal("1234567.5"), ',', '.'))
        assertEquals("12 345,", CalcFormat.formatTyping("12345.", ',', ' '))
    }

    @Test fun roundsTo16SignificantDigits() {
        assertEquals("0.3333333333333333", us("0.33333333333333333333"))
        assertEquals("0.6666666666666667", us("0.66666666666666666666"))
        assertEquals("1", us("0.99999999999999999999"))
    }

    @Test fun stripsTrailingZerosFromResults() {
        assertEquals("2.5", us("2.5000"))
        assertEquals("100", us("1E+2"))
    }

    @Test fun keepsTypedTrailingZeros() = assertEquals("1.50", CalcFormat.formatTyping("1.50", '.', ','))

    @Test fun scientificForVeryLargeOrSmall() {
        assertEquals("1.234e+20", us("123400000000000000000"))
        assertEquals("9,999,999,999,999,999", us("9999999999999999"))
        assertEquals("1.e+16", us("10000000000000000"))
        assertEquals("-2.5e-17", us("-0.000000000000000025"))
    }
}
