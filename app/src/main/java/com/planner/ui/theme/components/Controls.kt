package com.planner.ui.theme.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.planner.R
import com.planner.ui.theme.AeroShapes
import com.planner.ui.theme.AeroTheme
import com.planner.ui.theme.icons.AeroIcons
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

// ---------------------------------------------------------------- Checkbox / Radio

/** Win7-style checkbox: small sunken box that lights blue when pressed, dark blue check mark. */
@Composable
fun AeroCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    enabled: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Row(
        modifier
            .toggleable(checked, interaction, indication = null, enabled = enabled, role = Role.Checkbox, onValueChange = onCheckedChange)
            .defaultMinSize(minWidth = 40.dp, minHeight = 40.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CheckboxGlyph(checked, pressed, enabled)
        if (label != null) {
            Spacer(Modifier.width(8.dp))
            Text(label, color = if (enabled) AeroTheme.colors.text else AeroTheme.colors.textDisabled)
        }
    }
}

@Composable
private fun CheckboxGlyph(checked: Boolean, pressed: Boolean, enabled: Boolean) {
    val colors = AeroTheme.colors
    val hot by animateFloatAsState(if (pressed) 1f else 0f, tween(if (pressed) 50 else 200), label = "cbHot")
    val check by animateFloatAsState(if (checked) 1f else 0f, tween(120), label = "cbCheck")
    Canvas(Modifier.size(18.dp)) {
        val px = density
        val border = when {
            !enabled -> colors.textDisabled
            hot > 0f -> androidx.compose.ui.graphics.lerp(colors.paneBorder, colors.accent, hot)
            else -> Color(0xFF8E8F8F)
        }
        drawRect(colors.inputBackground)
        val innerTop = androidx.compose.ui.graphics.lerp(if (colors.isDark) Color(0xFF3A3A3A) else Color(0xFFDCDCDC), Color(0xFFDEF4FF), hot)
        val innerBottom = androidx.compose.ui.graphics.lerp(if (colors.isDark) Color(0xFF252525) else Color(0xFFFBFBFB), Color(0xFFB1DFFD), hot)
        drawRect(
            Brush.linearGradient(listOf(innerTop, innerBottom), Offset.Zero, Offset(size.width, size.height)),
            topLeft = Offset(3 * px, 3 * px),
            size = Size(size.width - 6 * px, size.height - 6 * px),
        )
        drawRect(border, topLeft = Offset(px / 2, px / 2), size = Size(size.width - px, size.height - px), style = Stroke(px))
        if (check > 0f) {
            val p = Path().apply {
                moveTo(size.width * 0.22f, size.height * 0.52f)
                lineTo(size.width * 0.42f, size.height * 0.72f)
                lineTo(size.width * 0.80f, size.height * 0.26f)
            }
            drawPath(
                p,
                (if (enabled) colors.checkMark else colors.textDisabled).copy(alpha = check),
                style = Stroke(2.4f * px, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
    }
}

/** Win7-style radio button with a glossy blue dot. */
@Composable
fun AeroRadioButton(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = AeroTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val hot by animateFloatAsState(if (pressed) 1f else 0f, tween(if (pressed) 50 else 200), label = "rbHot")
    val dot by animateFloatAsState(if (selected) 1f else 0f, tween(140), label = "rbDot")
    Row(
        modifier
            .selectable(selected, interaction, indication = null, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .defaultMinSize(minHeight = 40.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(18.dp)) {
            val r = size.minDimension / 2
            val px = density
            drawCircle(colors.inputBackground, r)
            drawCircle(
                Brush.linearGradient(
                    listOf(
                        androidx.compose.ui.graphics.lerp(if (colors.isDark) Color(0xFF3A3A3A) else Color(0xFFDCDCDC), Color(0xFFDEF4FF), hot),
                        androidx.compose.ui.graphics.lerp(if (colors.isDark) Color(0xFF252525) else Color(0xFFFBFBFB), Color(0xFFB1DFFD), hot),
                    ),
                ),
                r - 2.5f * px,
            )
            drawCircle(
                androidx.compose.ui.graphics.lerp(Color(0xFF8E8F8F), colors.accent, hot),
                r - px / 2,
                style = Stroke(px),
            )
            if (dot > 0f) {
                drawCircle(
                    Brush.radialGradient(
                        listOf(Color(0xFFB9E8FB).copy(alpha = dot), Color(0xFF2A7AB5).copy(alpha = dot), Color(0xFF14456E).copy(alpha = dot)),
                        center = Offset(center.x - r * 0.2f, center.y - r * 0.25f),
                        radius = r * 0.65f,
                    ),
                    r * 0.45f,
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Text(label, color = if (enabled) colors.text else colors.textDisabled)
    }
}

// ---------------------------------------------------------------- Slider

/** Win7-style trackbar: a thin sunken groove and a glossy pointer-shaped thumb. */
@Composable
fun AeroSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    enabled: Boolean = true,
    contentDescription: String? = null,
) {
    val colors = AeroTheme.colors
    var widthPx by remember { mutableFloatStateOf(0f) }
    var dragging by remember { mutableStateOf(false) }
    val onChange by rememberUpdatedState(onValueChange)
    val hot by animateFloatAsState(if (dragging) 1f else 0f, tween(150), label = "sliderHot")
    val thumbHalf = 7f

    fun snap(raw: Float): Float {
        val clamped = raw.coerceIn(valueRange.start, valueRange.endInclusive)
        if (steps <= 0) return clamped
        val span = valueRange.endInclusive - valueRange.start
        val step = span / (steps + 1)
        return valueRange.start + ((clamped - valueRange.start) / step).roundToInt() * step
    }

    fun valueAt(x: Float, density: Float): Float {
        val pad = thumbHalf * density
        val usable = (widthPx - 2 * pad).coerceAtLeast(1f)
        val frac = ((x - pad) / usable).coerceIn(0f, 1f)
        return snap(valueRange.start + frac * (valueRange.endInclusive - valueRange.start))
    }

    Box(
        modifier
            .fillMaxWidth()
            .height(40.dp)
            .onSizeChanged { widthPx = it.width.toFloat() }
            .semantics {
                if (contentDescription != null) this.contentDescription = contentDescription
                progressBarRangeInfo = ProgressBarRangeInfo(value, valueRange, steps)
                if (enabled) setProgress { target -> onChange(snap(target)); true }
            }
            .then(
                if (!enabled) Modifier else Modifier
                    .pointerInput(valueRange, steps) {
                        detectTapGestures(onTap = { onChange(valueAt(it.x, density)) })
                    }
                    .pointerInput(valueRange, steps) {
                        detectHorizontalDragGestures(
                            onDragStart = { dragging = true; onChange(valueAt(it.x, density)) },
                            onDragEnd = { dragging = false },
                            onDragCancel = { dragging = false },
                            onHorizontalDrag = { change, _ -> change.consume(); onChange(valueAt(change.position.x, density)) },
                        )
                    },
            )
            .drawBehind {
                val px = density
                val pad = thumbHalf * px
                val cy = size.height / 2
                // Groove
                drawRoundRect(
                    if (colors.isDark) Color(0xFF1A1A1A) else Color(0xFFE7EAEA),
                    topLeft = Offset(pad, cy - 2 * px), size = Size(size.width - 2 * pad, 4 * px),
                    cornerRadius = CornerRadius(px),
                )
                drawRoundRect(
                    if (colors.isDark) Color(0xFF555555) else Color(0xFFB0B0B0),
                    topLeft = Offset(pad, cy - 2 * px), size = Size(size.width - 2 * pad, 4 * px),
                    cornerRadius = CornerRadius(px), style = Stroke(px),
                )
                // Ticks
                if (steps > 0) {
                    for (i in 0..steps + 1) {
                        val x = pad + (size.width - 2 * pad) * i / (steps + 1)
                        drawLine(colors.textSecondary, Offset(x, cy + 10 * px), Offset(x, cy + 14 * px), px)
                    }
                }
                // Thumb: rectangle with a pointed bottom
                val frac = ((value - valueRange.start) / (valueRange.endInclusive - valueRange.start)).coerceIn(0f, 1f)
                val x = pad + (size.width - 2 * pad) * frac
                val top = cy - 10 * px
                val thumb = Path().apply {
                    moveTo(x - thumbHalf * px, top + 2 * px)
                    quadraticTo(x - thumbHalf * px, top, x - thumbHalf * px + 2 * px, top)
                    lineTo(x + thumbHalf * px - 2 * px, top)
                    quadraticTo(x + thumbHalf * px, top, x + thumbHalf * px, top + 2 * px)
                    lineTo(x + thumbHalf * px, cy + 4 * px)
                    lineTo(x, cy + 10 * px)
                    lineTo(x - thumbHalf * px, cy + 4 * px)
                    close()
                }
                val gc = colors.buttonNormal.lerpTo(colors.buttonHotBlue, hot)
                drawPath(thumb, Brush.verticalGradient(listOf(gc.top1, gc.top2, gc.bottom1, gc.bottom2), startY = top, endY = cy + 10 * px))
                drawPath(thumb, if (enabled) gc.border else colors.textDisabled, style = Stroke(px))
            },
    )
}

// ---------------------------------------------------------------- Tab control

/** Raised tabs; the selected tab is white/glossy, taller, and joins the pane below. */
@Composable
fun AeroTabControl(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val colors = AeroTheme.colors
    Column(modifier) {
        Row(Modifier.padding(start = 4.dp), verticalAlignment = Alignment.Bottom) {
            tabs.forEachIndexed { index, label ->
                val selected = index == selectedIndex
                val interaction = remember { MutableInteractionSource() }
                val pressed by interaction.collectIsPressedAsState()
                val hot by animateFloatAsState(if (pressed) 1f else 0f, tween(if (pressed) 50 else 200), label = "tabHot")
                Box(
                    Modifier
                        .padding(end = 2.dp)
                        .selectable(selected, interaction, indication = null, role = Role.Tab, onClick = { onSelect(index) })
                        .heightIn(min = if (selected) 40.dp else 36.dp)
                        .drawBehind {
                            val px = density
                            val c = if (selected) {
                                colors.buttonNormal.copy(
                                    top1 = colors.contentPane, top2 = colors.contentPane,
                                    bottom1 = colors.contentPane, bottom2 = colors.contentPane,
                                )
                            } else colors.buttonNormal.lerpTo(colors.buttonHotBlue, hot)
                            val path = Path().apply {
                                moveTo(0f, size.height + px)
                                lineTo(0f, 3 * px)
                                quadraticTo(0f, 0f, 3 * px, 0f)
                                lineTo(size.width - 3 * px, 0f)
                                quadraticTo(size.width, 0f, size.width, 3 * px)
                                lineTo(size.width, size.height + px)
                            }
                            drawPath(path, Brush.verticalGradient(listOf(c.top1, c.top2, c.bottom1, c.bottom2)))
                            if (selected) {
                                drawRect(Color(0xFFFFC64A), topLeft = Offset(px, px), size = Size(size.width - 2 * px, 2 * px))
                            }
                            drawPath(path, colors.paneBorder, style = Stroke(px))
                        }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(label, style = if (selected) AeroTheme.typography.bodyStrong else AeroTheme.typography.body)
                }
            }
        }
        Box(
            Modifier
                .fillMaxWidth()
                .border(1.dp, colors.paneBorder)
                .background(colors.contentPane)
                .padding(12.dp),
        ) { content() }
    }
}

// ---------------------------------------------------------------- Combo box

/** A drop-down list (combo box): looks like a glossy button with an arrow; opens an Aero list. */
@Composable
fun <T> AeroComboBox(
    items: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    itemLabel: (T) -> String,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    var expanded by remember { mutableStateOf(false) }
    var anchorSize by remember { mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }
    Box(modifier.onSizeChanged { anchorSize = it }) {
        GlossyButton(
            onClick = { expanded = true },
            modifier = Modifier
                .fillMaxWidth()
                .semantics {
                    if (contentDescription != null) this.contentDescription = contentDescription
                    stateDescription = itemLabel(selected)
                },
            contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        ) {
            Text(itemLabel(selected), modifier = Modifier.weight(1f), maxLines = 1)
            Icon(AeroIcons.ChevronDown, contentDescription = null, modifier = Modifier.size(16.dp))
        }
        AeroDropDownList(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            items = items,
            selected = selected,
            itemLabel = itemLabel,
            onSelect = { expanded = false; onSelect(it) },
            anchorSize = anchorSize,
        )
    }
}

// ---------------------------------------------------------------- Spinner / text box

/**
 * Spinner (numeric up/down): a white text box with two small glossy arrow buttons. Holding an
 * arrow auto-repeats. [format] renders the value (e.g. zero-padded minutes).
 */
@Composable
fun AeroSpinner(
    value: Int,
    onValueChange: (Int) -> Unit,
    range: IntRange,
    modifier: Modifier = Modifier,
    wrap: Boolean = false,
    format: (Int) -> String = { it.toString() },
    contentDescription: String? = null,
) {
    val colors = AeroTheme.colors
    val current by rememberUpdatedState(value)
    val change by rememberUpdatedState(onValueChange)
    fun step(delta: Int) {
        var next = current + delta
        if (next > range.last) next = if (wrap) range.first else range.last
        if (next < range.first) next = if (wrap) range.last else range.first
        if (next != current) change(next)
    }
    Row(
        modifier
            .border(1.dp, colors.inputBorder, AeroShapes.Small)
            .background(colors.inputBackground, AeroShapes.Small)
            .semantics(mergeDescendants = true) {
                if (contentDescription != null) this.contentDescription = contentDescription
                stateDescription = format(value)
                progressBarRangeInfo = ProgressBarRangeInfo(value.toFloat(), range.first.toFloat()..range.last.toFloat(), range.last - range.first - 1)
                setProgress { t -> change(t.roundToInt().coerceIn(range)); true }
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            format(value),
            textAlign = TextAlign.End,
            modifier = Modifier.widthIn(min = 40.dp).padding(horizontal = 8.dp),
        )
        Column(Modifier.width(28.dp)) {
            SpinnerArrow(up = true, onStep = { step(+1) }, description = stringResource(R.string.cd_increase))
            SpinnerArrow(up = false, onStep = { step(-1) }, description = stringResource(R.string.cd_decrease))
        }
    }
}

@Composable
private fun SpinnerArrow(up: Boolean, onStep: () -> Unit, description: String) {
    val colors = AeroTheme.colors
    var pressed by remember { mutableStateOf(false) }
    val current by rememberUpdatedState(onStep)
    val scope = rememberCoroutineScope()
    val hot by animateFloatAsState(if (pressed) 1f else 0f, tween(if (pressed) 40 else 180), label = "spinHot")
    Box(
        Modifier
            .fillMaxWidth()
            .height(22.dp)
            .semantics { this.contentDescription = description; role(Role.Button) }
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        current()
                        val repeater = scope.launch {
                            delay(400)
                            while (true) { current(); delay(70) }
                        }
                        tryAwaitRelease()
                        repeater.cancel()
                        pressed = false
                    },
                )
            }
            .drawBehind { drawGlossBody(colors.buttonNormal.lerpTo(colors.buttonHotBlue, hot), 2.dp.toPx()) },
        contentAlignment = Alignment.Center,
    ) {
        Icon(if (up) AeroIcons.TriangleUp else AeroIcons.TriangleDown, null, Modifier.size(12.dp), tint = colors.text)
    }
}

private fun androidx.compose.ui.semantics.SemanticsPropertyReceiver.role(r: Role) {
    this[androidx.compose.ui.semantics.SemanticsProperties.Role] = r
}

/** Win7 single-line/multi-line text box. */
@Composable
fun AeroTextField(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    keyboardType: KeyboardType = KeyboardType.Text,
    contentDescription: String? = null,
) {
    val colors = AeroTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    BasicTextField(
        state = state,
        lineLimits = if (singleLine) TextFieldLineLimits.SingleLine else TextFieldLineLimits.MultiLine(minHeightInLines = minLines),
        textStyle = AeroTheme.typography.body,
        cursorBrush = SolidColor(colors.text),
        interactionSource = interaction,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        modifier = modifier.semantics { if (contentDescription != null) this.contentDescription = contentDescription },
        decorator = { inner ->
            Box(
                Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 40.dp)
                    .background(colors.inputBackground, AeroShapes.Small)
                    .border(1.dp, if (focused) colors.inputBorderFocused else colors.inputBorder, AeroShapes.Small)
                    .padding(horizontal = 8.dp, vertical = 9.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (state.text.isEmpty() && placeholder != null) {
                    Text(placeholder, color = colors.textSecondary)
                }
                inner()
            }
        },
    )
}

/** Spinner-style time picker: hour and minute spinners that wrap around. */
@Composable
fun AeroTimeSpinner(
    time: java.time.LocalTime,
    onTimeChange: (java.time.LocalTime) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        AeroSpinner(
            value = time.hour,
            onValueChange = { onTimeChange(time.withHour(it)) },
            range = 0..23,
            wrap = true,
            format = { "%02d".format(it) },
            contentDescription = stringResource(R.string.cd_hour),
        )
        Text(":", modifier = Modifier.padding(horizontal = 4.dp), style = AeroTheme.typography.bodyStrong)
        AeroSpinner(
            value = time.minute,
            onValueChange = { onTimeChange(time.withMinute(it)) },
            range = 0..59,
            wrap = true,
            format = { "%02d".format(it) },
            contentDescription = stringResource(R.string.cd_minute),
        )
    }
}
