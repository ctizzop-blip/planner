package com.planner.feature.calculator.engine

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/** Binary operators with their display symbols. × and ÷ bind tighter than + and −. */
enum class BinaryOp(val symbol: String, val multiplicative: Boolean) {
    Add("+", false),
    Subtract("−", false),
    Multiply("×", true),
    Divide("÷", true),
}

/** Every key on the calculator (and its hardware-keyboard equivalents). */
sealed interface CalcKey {
    data class Digit(val value: Int) : CalcKey {
        init { require(value in 0..9) }
    }
    data object Decimal : CalcKey
    data class Operator(val op: BinaryOp) : CalcKey
    data object Equals : CalcKey
    data object Percent : CalcKey
    data object SquareRoot : CalcKey
    data object Reciprocal : CalcKey
    data object Negate : CalcKey
    data object Backspace : CalcKey
    data object ClearEntry : CalcKey
    data object Clear : CalcKey
    data object MemoryClear : CalcKey
    data object MemoryRecall : CalcKey
    data object MemoryStore : CalcKey
    data object MemoryAdd : CalcKey
    data object MemorySubtract : CalcKey
}

enum class CalcError { DivideByZero, Undefined, InvalidInput, Overflow }

/** What the current number in the display represents. */
enum class EntryMode {
    /** The user is typing digits into [CalcState.entryText]; backspace edits it. */
    Typing,
    /** The value is a result (from =, √, MR...). Typing a digit replaces it. */
    Result,
    /** An operator was just pressed; the display shows the running value until the next operand. */
    AwaitingOperand,
}

sealed interface Token {
    /** A number in the pending expression; [label] is shown instead of the value (e.g. "√(9)"). */
    data class Num(val value: BigDecimal, val label: String? = null) : Token
    data class Op(val op: BinaryOp) : Token
}

data class CalcState(
    /** Pending expression: Num, Op, Num, Op, ... always ending with an Op (or empty). */
    val tokens: List<Token> = emptyList(),
    /** The number on the display at full precision. */
    val value: BigDecimal = BigDecimal.ZERO,
    /** Raw typed text while [mode] is [EntryMode.Typing], e.g. "-12.50". */
    val entryText: String = "0",
    /** Label for [value] when it came from a function (√, 1/x, negate), shown in the expression line. */
    val entryLabel: String? = null,
    val mode: EntryMode = EntryMode.Result,
    val memory: BigDecimal? = null,
    /** Last operator/operand applied by "=", used when "=" is pressed again. */
    val lastOp: BinaryOp? = null,
    val lastOperand: BigDecimal? = null,
    val error: CalcError? = null,
) {
    val hasMemory: Boolean get() = memory != null
}

private class CalcException(val error: CalcError) : Exception()

/**
 * Pure calculator logic with standard order of operations, using [BigDecimal].
 * [reduce] is a pure function of (state, key) → state, so it is trivial to test and to keep in a ViewModel.
 */
object CalculatorEngine {
    /** Maximum digits the user can type (like the Win7 calculator). */
    const val MAX_INPUT_DIGITS = 16

    /** Internal precision for all arithmetic; the display rounds to 16 significant digits. */
    val MC: MathContext = MathContext.DECIMAL128

    private val OVERFLOW_LIMIT = BigDecimal.ONE.scaleByPowerOfTen(10_000)
    private val HUNDRED = BigDecimal(100)

    fun reduce(state: CalcState, key: CalcKey): CalcState = try {
        if (state.error != null) reduceInError(state, key) else reduceNormal(state, key)
    } catch (e: CalcException) {
        state.copy(tokens = emptyList(), error = e.error, mode = EntryMode.Result, entryLabel = null)
    }

    private fun reduceInError(state: CalcState, key: CalcKey): CalcState {
        val cleared = state.copy(
            tokens = emptyList(), value = BigDecimal.ZERO, entryText = "0", entryLabel = null,
            mode = EntryMode.Result, error = null, lastOp = null, lastOperand = null,
        )
        return when (key) {
            is CalcKey.Digit, CalcKey.Decimal -> reduceNormal(cleared, key)
            CalcKey.Clear, CalcKey.ClearEntry, CalcKey.Backspace -> cleared
            CalcKey.MemoryClear -> state.copy(memory = null)
            else -> state // Operators and functions are disabled until the error is cleared.
        }
    }

    private fun reduceNormal(s: CalcState, key: CalcKey): CalcState = when (key) {
        is CalcKey.Digit -> typeDigit(s, key.value)
        CalcKey.Decimal -> typeDecimal(s)
        is CalcKey.Operator -> pressOperator(s, key.op)
        CalcKey.Equals -> pressEquals(s)
        CalcKey.Percent -> percent(s)
        CalcKey.SquareRoot -> unary(s, label = "√(${labelOf(s)})") { sqrt(it) }
        CalcKey.Reciprocal -> unary(s, label = "1/(${labelOf(s)})") {
            if (it.signum() == 0) throw CalcException(CalcError.DivideByZero)
            BigDecimal.ONE.divide(it, MC)
        }
        CalcKey.Negate -> negate(s)
        CalcKey.Backspace -> backspace(s)
        CalcKey.ClearEntry -> s.copy(value = BigDecimal.ZERO, entryText = "0", entryLabel = null, mode = EntryMode.Typing)
        CalcKey.Clear -> CalcState(memory = s.memory)
        CalcKey.MemoryClear -> s.copy(memory = null)
        CalcKey.MemoryRecall -> s.memory?.let { m ->
            s.copy(value = m, entryLabel = null, mode = EntryMode.Result)
        } ?: s
        CalcKey.MemoryStore -> s.copy(memory = s.value, mode = settle(s.mode))
        CalcKey.MemoryAdd -> s.copy(memory = checked((s.memory ?: BigDecimal.ZERO).add(s.value, MC)), mode = settle(s.mode))
        CalcKey.MemorySubtract -> s.copy(memory = checked((s.memory ?: BigDecimal.ZERO).subtract(s.value, MC)), mode = settle(s.mode))
    }

    /** After a memory store the typed number is finished: the next digit starts a new number. */
    private fun settle(mode: EntryMode) = if (mode == EntryMode.Typing) EntryMode.Result else mode

    // ------------------------------------------------------------------ typing

    private fun typeDigit(s: CalcState, d: Int): CalcState {
        if (s.mode != EntryMode.Typing) return startTyping(s, d.toString())
        val text = s.entryText
        val digits = text.count { it.isDigit() }
        if (digits >= MAX_INPUT_DIGITS) return s
        val newText = when (text) {
            "0" -> d.toString()
            "-0" -> "-$d"
            else -> text + d
        }
        return s.copy(entryText = newText, value = BigDecimal(newText))
    }

    private fun typeDecimal(s: CalcState): CalcState {
        if (s.mode != EntryMode.Typing) return startTyping(s, "0.")
        if ('.' in s.entryText) return s
        return s.copy(entryText = s.entryText + ".")
    }

    private fun startTyping(s: CalcState, text: String): CalcState {
        // A digit after "=" starts a fresh calculation (the pending expression is already empty).
        return s.copy(entryText = text, value = BigDecimal(text.trimEnd('.')), entryLabel = null, mode = EntryMode.Typing)
    }

    private fun backspace(s: CalcState): CalcState {
        if (s.mode != EntryMode.Typing) return s
        var text = s.entryText.dropLast(1)
        if (text.isEmpty() || text == "-" || text == "-0") text = "0"
        return s.copy(entryText = text, value = BigDecimal(text.trimEnd('.')))
    }

    private fun negate(s: CalcState): CalcState {
        if (s.mode == EntryMode.Typing) {
            val text = s.entryText
            if (text == "0" || text == "0.") return s
            val newText = if (text.startsWith("-")) text.drop(1) else "-$text"
            return s.copy(entryText = newText, value = BigDecimal(newText.trimEnd('.')))
        }
        return unary(s, label = "negate(${labelOf(s)})") { it.negate() }
    }

    // ------------------------------------------------------------------ operators

    private fun pressOperator(s: CalcState, op: BinaryOp): CalcState {
        val tokens: List<Token> = if (s.mode == EntryMode.AwaitingOperand && s.tokens.isNotEmpty()) {
            // Two operators in a row: the newer one replaces the older.
            s.tokens.dropLast(1) + Token.Op(op)
        } else {
            s.tokens + Token.Num(s.value, s.entryLabel) + Token.Op(op)
        }
        val numbersOnly = tokens.dropLast(1)
        val running = if (op.multiplicative) evaluate(trailingTerm(numbersOnly)) else evaluate(numbersOnly)
        return s.copy(
            tokens = tokens,
            value = running,
            entryLabel = null,
            mode = EntryMode.AwaitingOperand,
        )
    }

    private fun pressEquals(s: CalcState): CalcState {
        if (s.tokens.isNotEmpty()) {
            val lastOp = (s.tokens.last() as Token.Op).op
            val full = s.tokens + Token.Num(s.value)
            val result = evaluate(full)
            return s.copy(
                tokens = emptyList(), value = result, entryLabel = null, mode = EntryMode.Result,
                lastOp = lastOp, lastOperand = s.value,
            )
        }
        val op = s.lastOp ?: return s.copy(mode = EntryMode.Result)
        val operand = s.lastOperand ?: return s.copy(mode = EntryMode.Result)
        return s.copy(value = apply(s.value, op, operand), entryLabel = null, mode = EntryMode.Result)
    }

    /**
     * x + y% → y% of x (x is everything before the + or −); with × or ÷, y% → y/100.
     * With no pending operation the result is 0, as on the classic Windows calculator.
     */
    private fun percent(s: CalcState): CalcState {
        val result = if (s.tokens.isEmpty()) {
            BigDecimal.ZERO
        } else {
            val lastOp = (s.tokens.last() as Token.Op).op
            if (lastOp.multiplicative) {
                s.value.divide(HUNDRED, MC)
            } else {
                val base = evaluate(s.tokens.dropLast(1))
                base.multiply(s.value, MC).divide(HUNDRED, MC)
            }
        }
        return s.copy(value = checked(result), entryLabel = null, mode = EntryMode.Result)
    }

    private inline fun unary(s: CalcState, label: String, f: (BigDecimal) -> BigDecimal): CalcState =
        s.copy(value = checked(f(s.value)), entryLabel = label, mode = EntryMode.Result)

    private fun labelOf(s: CalcState): String = s.entryLabel ?: CalcFormat.plain(s.value)

    // ------------------------------------------------------------------ evaluation

    /** The run of × / ÷ at the end of [numbersOnly] (which alternates Num, Op, ..., Num). */
    private fun trailingTerm(numbersOnly: List<Token>): List<Token> {
        var start = numbersOnly.size - 1
        while (start >= 2) {
            val op = (numbersOnly[start - 1] as Token.Op).op
            if (!op.multiplicative) break
            start -= 2
        }
        return numbersOnly.subList(start, numbersOnly.size)
    }

    /** Evaluates Num (Op Num)* with × ÷ before + −, left to right within each level. */
    internal fun evaluate(tokens: List<Token>): BigDecimal {
        require(tokens.isNotEmpty() && tokens.size % 2 == 1) { "Malformed expression: $tokens" }
        // Pass 1: fold multiplicative runs into terms.
        val terms = mutableListOf<BigDecimal>()
        val signs = mutableListOf<BinaryOp>()
        var current = (tokens[0] as Token.Num).value
        var i = 1
        while (i < tokens.size) {
            val op = (tokens[i] as Token.Op).op
            val rhs = (tokens[i + 1] as Token.Num).value
            if (op.multiplicative) {
                current = apply(current, op, rhs)
            } else {
                terms += current
                signs += op
                current = rhs
            }
            i += 2
        }
        terms += current
        // Pass 2: add and subtract.
        var result = terms[0]
        for (k in signs.indices) result = apply(result, signs[k], terms[k + 1])
        return result
    }

    internal fun apply(a: BigDecimal, op: BinaryOp, b: BigDecimal): BigDecimal = checked(
        when (op) {
            BinaryOp.Add -> a.add(b, MC)
            BinaryOp.Subtract -> a.subtract(b, MC)
            BinaryOp.Multiply -> a.multiply(b, MC)
            BinaryOp.Divide -> {
                if (b.signum() == 0) {
                    throw CalcException(if (a.signum() == 0) CalcError.Undefined else CalcError.DivideByZero)
                }
                a.divide(b, MC)
            }
        },
    )

    private fun checked(v: BigDecimal): BigDecimal {
        if (v.abs() >= OVERFLOW_LIMIT) throw CalcException(CalcError.Overflow)
        return v
    }

    /** Square root by Newton's method (BigDecimal.sqrt needs API 33; minSdk is 26). */
    internal fun sqrt(x: BigDecimal): BigDecimal {
        if (x.signum() < 0) throw CalcException(CalcError.InvalidInput)
        if (x.signum() == 0) return BigDecimal.ZERO
        var guess = BigDecimal(Math.sqrt(x.toDouble()).takeIf { it.isFinite() && it > 0 } ?: 1.0)
        val two = BigDecimal(2)
        repeat(100) {
            val next = guess.add(x.divide(guess, MC), MC).divide(two, MC)
            if (next.compareTo(guess) == 0) return next.round(MC)
            guess = next
        }
        return guess.round(MC)
    }
}

/** Display formatting shared by the engine (labels) and the UI. */
object CalcFormat {
    const val DISPLAY_DIGITS = 16

    /** Rounds to the 16 significant digits the display can show and removes trailing zeros. */
    fun forDisplay(v: BigDecimal): BigDecimal {
        if (v.signum() == 0) return BigDecimal.ZERO
        return v.round(MathContext(DISPLAY_DIGITS, RoundingMode.HALF_UP)).stripTrailingZeros()
    }

    /** Plain ASCII form used inside function labels, e.g. "√(12.5)". */
    fun plain(v: BigDecimal): String = format(v, '.', null)

    /**
     * Formats a result: digit grouping, locale separators, and scientific notation
     * ("1.5e+20") when the number does not fit in 16 digits.
     */
    fun format(v: BigDecimal, decimalSeparator: Char, groupingSeparator: Char?): String {
        val r = forDisplay(v)
        if (r.signum() == 0) return "0"
        val magnitude = r.precision() - r.scale() - 1 // floor(log10(|r|))
        if (magnitude >= DISPLAY_DIGITS || magnitude < -(DISPLAY_DIGITS - 1)) {
            val digits = r.unscaledValue().abs().toString().trimEnd('0').ifEmpty { "0" }
            val mantissa = digits.first() + decimalSeparator.toString() + digits.drop(1)
            val sign = if (r.signum() < 0) "-" else ""
            val expSign = if (magnitude >= 0) "+" else "-"
            return "$sign${mantissa}e$expSign${kotlin.math.abs(magnitude)}"
        }
        return group(r.toPlainString(), decimalSeparator, groupingSeparator)
    }

    /** Formats text being typed (keeps a trailing "." and trailing zeros the user typed). */
    fun formatTyping(text: String, decimalSeparator: Char, groupingSeparator: Char?): String =
        group(text, decimalSeparator, groupingSeparator)

    private fun group(plain: String, decimalSeparator: Char, groupingSeparator: Char?): String {
        val negative = plain.startsWith("-")
        val body = plain.removePrefix("-")
        val dot = body.indexOf('.')
        val intPart = if (dot >= 0) body.substring(0, dot) else body
        val fracPart = if (dot >= 0) body.substring(dot + 1) else null
        val grouped = if (groupingSeparator == null) intPart else buildString {
            intPart.forEachIndexed { i, c ->
                if (i > 0 && (intPart.length - i) % 3 == 0) append(groupingSeparator)
                append(c)
            }
        }
        return buildString {
            if (negative) append('-')
            append(grouped)
            if (fracPart != null) { append(decimalSeparator); append(fracPart) }
        }
    }
}
