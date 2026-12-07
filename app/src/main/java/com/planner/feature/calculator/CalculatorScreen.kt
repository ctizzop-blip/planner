package com.planner.feature.calculator

import androidx.compose.ui.unit.Dp
import com.planner.ui.theme.LocalCompactHeight

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.utf16CodePoint
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.planner.R
import com.planner.feature.calculator.engine.BinaryOp
import com.planner.feature.calculator.engine.CalcError
import com.planner.feature.calculator.engine.CalcFormat
import com.planner.feature.calculator.engine.CalcKey
import com.planner.feature.calculator.engine.CalcState
import com.planner.feature.calculator.engine.EntryMode
import com.planner.feature.calculator.engine.Token
import com.planner.ui.shell.ScreenWindow
import com.planner.ui.theme.AeroShapes
import com.planner.ui.theme.AeroTheme
import com.planner.ui.theme.components.GlossyButton
import com.planner.ui.theme.components.HotTrack
import com.planner.ui.theme.icons.AeroIcons
import java.text.DecimalFormatSymbols

@Composable
fun CalculatorScreen(viewModel: CalculatorViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ScreenWindow(title = stringResource(R.string.tab_calculator), icon = AeroIcons.Calculator) {
        CalculatorContent(state, viewModel::onKey)
    }
}

/** Stateless calculator UI: display + keypad. Also handles a hardware keyboard. */
@Composable
fun CalculatorContent(state: CalcState, onKey: (CalcKey) -> Unit, modifier: Modifier = Modifier) {
    val colors = AeroTheme.colors
    val focus = remember { FocusRequester() }
    val body = if (colors.isDark) listOf(Color(0xFF30353C), Color(0xFF23272D)) else listOf(Color(0xFFEAF0F7), Color(0xFFC9D5E3))
    Box(
        modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(body))
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                val key = hardwareKey(event.key, event.utf16CodePoint) ?: return@onPreviewKeyEvent false
                onKey(key)
                true
            }
            .focusRequester(focus)
            .focusable(),
        contentAlignment = Alignment.TopCenter,
    ) {
        BoxWithConstraints(
            Modifier
                .widthIn(max = 460.dp)
                .fillMaxSize()
                .padding(if (LocalCompactHeight.current) 8.dp else 12.dp),
        ) {
            when {
                // Square displays and landscape: memory and edit keys move to a column beside the number pad.
                maxHeight < 460.dp && maxWidth >= maxHeight * 0.9f -> WideCalculator(state, onKey)
                // Short and narrow (split screen, huge font): fixed-height keys and scrolling.
                maxHeight < 460.dp -> Column(Modifier.verticalScroll(rememberScrollState())) {
                    CalculatorDisplay(state)
                    Spacer(Modifier.height(12.dp))
                    Keypad(onKey = onKey, compact = true, modifier = Modifier)
                }
                else -> Column(Modifier.fillMaxSize()) {
                    CalculatorDisplay(state)
                    Spacer(Modifier.height(12.dp))
                    Keypad(onKey = onKey, compact = false, modifier = Modifier.weight(1f).heightIn(max = 560.dp))
                }
            }
        }
    }
    // Focus the calculator so a hardware keyboard works right away.
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
}

// ------------------------------------------------------------------ display

@Composable
private fun CalculatorDisplay(state: CalcState, modifier: Modifier = Modifier, compact: Boolean = false) {
    val colors = AeroTheme.colors
    val locale = LocalConfiguration.current.locales[0]
    val symbols = remember(locale) { DecimalFormatSymbols.getInstance(locale) }
    val dec = symbols.decimalSeparator
    val group = symbols.groupingSeparator
    val fmt: (java.math.BigDecimal) -> String = { CalcFormat.format(it, dec, group) }

    val result = when {
        state.error != null -> stringResource(state.error.messageRes())
        state.mode == EntryMode.Typing -> CalcFormat.formatTyping(state.entryText, dec, group)
        else -> fmt(state.value)
    }
    val expression = buildString {
        state.tokens.forEach { t ->
            when (t) {
                is Token.Num -> append(t.label ?: fmt(t.value))
                is Token.Op -> append(' ').append(t.op.symbol).append(' ')
            }
        }
        if (state.mode == EntryMode.Result && state.entryLabel != null) append(state.entryLabel)
    }.trim()

    val gradient = if (colors.isDark) listOf(Color(0xFF2B3139), Color(0xFF1D2228)) else listOf(Color.White, Color(0xFFE1ECF8))
    val border = if (colors.isDark) Color(0xFF5A6575) else Color(0xFF8E9FB3)
    Column(
        modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(gradient), AeroShapes.Control)
            .border(1.dp, border, AeroShapes.Control)
            .padding(horizontal = 10.dp, vertical = if (compact) 2.dp else 6.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            expression,
            style = AeroTheme.typography.small,
            textAlign = TextAlign.End,
            maxLines = 1,
            overflow = TextOverflow.StartEllipsis,
            modifier = Modifier.fillMaxWidth().testTag(CalcTags.EXPRESSION),
        )
        Row(verticalAlignment = Alignment.Bottom) {
            val memoryDescription = stringResource(R.string.calc_memory_indicator)
            Text(
                "M",
                style = AeroTheme.typography.bodyStrong,
                color = if (state.hasMemory) colors.text else Color.Transparent,
                modifier = Modifier
                    .padding(end = 8.dp, bottom = if (compact) 2.dp else 6.dp)
                    .testTag(CalcTags.MEMORY)
                    .semantics { if (state.hasMemory) contentDescription = memoryDescription else contentDescription = "" },
            )
            BasicText(
                result,
                style = AeroTheme.typography.body.copy(
                    color = colors.text,
                    textAlign = TextAlign.End,
                    fontWeight = if (state.error != null) FontWeight.Normal else FontWeight.SemiBold,
                ),
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = if (compact) 26.sp else 40.sp, stepSize = 1.sp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = if (compact) 0.dp else 52.dp)
                    .testTag(CalcTags.RESULT)
                    .semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}

@StringRes
private fun CalcError.messageRes(): Int = when (this) {
    CalcError.DivideByZero -> R.string.calc_error_divide_by_zero
    CalcError.Undefined -> R.string.calc_error_undefined
    CalcError.InvalidInput -> R.string.calc_error_invalid_input
    CalcError.Overflow -> R.string.calc_error_overflow
}

// ------------------------------------------------------------------ keypad

private data class KeySpec(
    val label: String,
    val key: CalcKey,
    val tag: String,
    @param:StringRes val description: Int? = null,
    val emphasis: Boolean = false,
)

private fun digit(n: Int) = KeySpec(n.toString(), CalcKey.Digit(n), "key_$n", emphasis = true)

@Composable
private fun Keypad(onKey: (CalcKey) -> Unit, compact: Boolean, modifier: Modifier) {
    val gap = 6.dp
    val compactRow = 48.dp
    fun ColumnScope.rowModifier(span: Int = 1): Modifier =
        if (compact) Modifier.height(compactRow * span + gap * (span - 1)) else Modifier.weight(span.toFloat())
    val rows = listOf(memoryKeys, editKeys) + numberRows
    BoxWithConstraints(modifier.fillMaxWidth()) {
        // Exact column width shared by every row, so the bottom block (tall "=", wide "0") lines up.
        val cell = (maxWidth - gap * 4) / 5
        Column(Modifier.fillMaxWidth().then(if (compact) Modifier else Modifier.fillMaxHeight()), verticalArrangement = Arrangement.spacedBy(gap)) {
            rows.forEach { row ->
                Row(rowModifier().fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                    row.forEach { spec -> CalcButton(spec, onKey, Modifier.width(cell).fillMaxHeight()) }
                }
            }
            BottomBlock(onKey, cell, gap, rowModifier(span = 2))
        }
    }
}

/**
 * Square and landscape layout: memory and edit keys in a two-column block on the left; the display
 * and the number pad on the right. Every key gets a row of the window's height instead of scrolling.
 */
@Composable
private fun WideCalculator(state: CalcState, onKey: (CalcKey) -> Unit) {
    val gap = 5.dp
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // Seven equal columns: two on the left, five on the right; five equal rows.
        val cell = (maxWidth - gap * 6) / 7
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            Column(Modifier.width(cell * 2 + gap).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(gap)) {
                (memoryKeys + editKeys).chunked(2).forEach { pair ->
                    Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                        pair.forEach { CalcButton(it, onKey, Modifier.width(cell).fillMaxHeight()) }
                    }
                }
            }
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(gap)) {
                CalculatorDisplay(state, Modifier.weight(1f), compact = true)
                numberRows.forEach { row ->
                    Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                        row.forEach { spec -> CalcButton(spec, onKey, Modifier.width(cell).fillMaxHeight()) }
                    }
                }
                BottomBlock(onKey, cell, gap, Modifier.weight(2f))
            }
        }
    }
}

@Composable
private fun BottomBlock(onKey: (CalcKey) -> Unit, cell: Dp, gap: Dp, modifier: Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
        Column(Modifier.width(cell * 4 + gap * 3).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(gap)) {
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                listOf(digit(1), digit(2), digit(3), op(BinaryOp.Subtract)).forEach {
                    CalcButton(it, onKey, Modifier.width(cell).fillMaxHeight())
                }
            }
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                CalcButton(digit(0), onKey, Modifier.width(cell * 2 + gap).fillMaxHeight())
                CalcButton(KeySpec(".", CalcKey.Decimal, "key_decimal", R.string.calc_cd_decimal, emphasis = true), onKey, Modifier.width(cell).fillMaxHeight())
                CalcButton(op(BinaryOp.Add), onKey, Modifier.width(cell).fillMaxHeight())
            }
        }
        CalcButton(KeySpec("=", CalcKey.Equals, "key_equals", R.string.calc_cd_equals), onKey, Modifier.width(cell).fillMaxHeight())
    }
}

private val memoryKeys = listOf(
    KeySpec("MC", CalcKey.MemoryClear, "key_mc", R.string.calc_cd_memory_clear),
    KeySpec("MR", CalcKey.MemoryRecall, "key_mr", R.string.calc_cd_memory_recall),
    KeySpec("MS", CalcKey.MemoryStore, "key_ms", R.string.calc_cd_memory_store),
    KeySpec("M+", CalcKey.MemoryAdd, "key_mplus", R.string.calc_cd_memory_add),
    KeySpec("M−", CalcKey.MemorySubtract, "key_mminus", R.string.calc_cd_memory_subtract),
)

private val editKeys = listOf(
    KeySpec("←", CalcKey.Backspace, "key_back", R.string.calc_cd_backspace),
    KeySpec("CE", CalcKey.ClearEntry, "key_ce", R.string.calc_cd_clear_entry),
    KeySpec("C", CalcKey.Clear, "key_c", R.string.calc_cd_clear),
    KeySpec("±", CalcKey.Negate, "key_negate", R.string.calc_cd_negate),
    KeySpec("√", CalcKey.SquareRoot, "key_sqrt", R.string.calc_cd_sqrt),
)

/** The 7-8-9 and 4-5-6 rows; the 1-2-3 / 0 rows with the tall "=" are [BottomBlock]. */
private val numberRows = listOf(
    listOf(digit(7), digit(8), digit(9), op(BinaryOp.Divide), KeySpec("%", CalcKey.Percent, "key_percent", R.string.calc_cd_percent)),
    listOf(digit(4), digit(5), digit(6), op(BinaryOp.Multiply), KeySpec("1/x", CalcKey.Reciprocal, "key_reciprocal", R.string.calc_cd_reciprocal)),
)

private fun op(o: BinaryOp): KeySpec = when (o) {
    BinaryOp.Add -> KeySpec("+", CalcKey.Operator(o), "key_add", R.string.calc_cd_add)
    BinaryOp.Subtract -> KeySpec("−", CalcKey.Operator(o), "key_subtract", R.string.calc_cd_subtract)
    BinaryOp.Multiply -> KeySpec("×", CalcKey.Operator(o), "key_multiply", R.string.calc_cd_multiply)
    BinaryOp.Divide -> KeySpec("÷", CalcKey.Operator(o), "key_divide", R.string.calc_cd_divide)
}

@Composable
private fun CalcButton(spec: KeySpec, onKey: (CalcKey) -> Unit, modifier: Modifier) {
    val description = spec.description?.let { stringResource(it) }
    GlossyButton(
        onClick = { onKey(spec.key) },
        hot = HotTrack.Orange,
        minHeight = 36.dp,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(2.dp),
        modifier = modifier
            .testTag(spec.tag)
            .then(if (description != null) Modifier.semantics { contentDescription = description } else Modifier),
    ) {
        Text(
            spec.label,
            style = if (spec.emphasis) AeroTheme.typography.bodyStrong.copy(fontSize = 18.sp) else AeroTheme.typography.body.copy(fontSize = 16.sp),
            maxLines = 1,
        )
    }
}

/** Hardware keyboard mapping (similar to the classic desktop calculator shortcuts). */
private fun hardwareKey(key: Key, codePoint: Int): CalcKey? {
    when (key) {
        Key.Enter, Key.NumPadEnter -> return CalcKey.Equals
        Key.Backspace -> return CalcKey.Backspace
        Key.Escape -> return CalcKey.Clear
        Key.Delete -> return CalcKey.ClearEntry
        Key.F9 -> return CalcKey.Negate
        else -> Unit
    }
    return when (val c = codePoint.toChar()) {
        in '0'..'9' -> CalcKey.Digit(c - '0')
        '.', ',' -> CalcKey.Decimal
        '+' -> CalcKey.Operator(BinaryOp.Add)
        '-' -> CalcKey.Operator(BinaryOp.Subtract)
        '*' -> CalcKey.Operator(BinaryOp.Multiply)
        '/' -> CalcKey.Operator(BinaryOp.Divide)
        '=' -> CalcKey.Equals
        '%' -> CalcKey.Percent
        '@' -> CalcKey.SquareRoot
        'r', 'R' -> CalcKey.Reciprocal
        else -> null
    }
}

object CalcTags {
    const val RESULT = "calc_result"
    const val EXPRESSION = "calc_expression"
    const val MEMORY = "calc_memory"
}

