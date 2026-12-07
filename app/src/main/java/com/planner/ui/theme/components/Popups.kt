package com.planner.ui.theme.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.planner.ui.theme.AeroShapes
import com.planner.ui.theme.AeroTheme
import com.planner.ui.theme.icons.AeroIcons
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Places a popup relative to its anchor, flipping/clamping so it always stays on screen.
 * [offset] is relative to the anchor's top-left. [above] places it above the anchor (tooltips).
 */
class AnchoredPositionProvider(
    private val offset: IntOffset = IntOffset.Zero,
    private val above: Boolean = false,
    private val centerHorizontally: Boolean = false,
    private val gap: Int = 0,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val w = popupContentSize.width
        val h = popupContentSize.height
        var x = if (centerHorizontally) anchorBounds.center.x - w / 2 else anchorBounds.left + offset.x
        var y = if (above) anchorBounds.top - h - gap else anchorBounds.top + offset.y
        if (above && y < 0) y = anchorBounds.bottom + gap
        if (!above && y + h > windowSize.height) y = anchorBounds.top + offset.y - h
        x = x.coerceIn(0, (windowSize.width - w).coerceAtLeast(0))
        y = y.coerceIn(0, (windowSize.height - h).coerceAtLeast(0))
        return IntOffset(x, y)
    }
}

// ---------------------------------------------------------------- Context menu

sealed interface MenuEntry {
    data class Item(
        val label: String,
        val onClick: () -> Unit = {},
        val icon: ImageVector? = null,
        val enabled: Boolean = true,
        val submenu: List<MenuEntry>? = null,
    ) : MenuEntry

    data object Separator : MenuEntry
}

/**
 * Win7 context menu: pale gray body, an icon gutter with a vertical rule, blue-gradient
 * highlight, separators and ▸ submenus. Place it inside the anchor; [offset] is the touch point.
 */
@Composable
fun AeroContextMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    entries: List<MenuEntry>,
    offset: IntOffset = IntOffset.Zero,
) {
    if (!expanded) return
    Popup(
        popupPositionProvider = remember(offset) { AnchoredPositionProvider(offset) },
        onDismissRequest = onDismissRequest,
        properties = PopupProperties(focusable = true),
    ) {
        MenuPanel(entries, onDismissRequest)
    }
}

@Composable
private fun MenuPanel(entries: List<MenuEntry>, dismissAll: () -> Unit) {
    val colors = AeroTheme.colors
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) { appear.animateTo(1f, tween(130)) }
    var openSub by remember { mutableIntStateOf(-1) }
    Column(
        Modifier
            .graphicsLayer { alpha = appear.value; translationY = (1f - appear.value) * -6.dp.toPx() }
            .padding(6.dp)
            .shadow(6.dp, AeroShapes.Small)
            .background(colors.menuBackground, AeroShapes.Small)
            .border(1.dp, colors.menuBorder, AeroShapes.Small)
            .width(IntrinsicSize.Max)
            .widthIn(min = 200.dp, max = 300.dp)
            .drawBehind {
                val gutter = GutterWidth.toPx()
                drawRect(colors.menuGutter, size = androidx.compose.ui.geometry.Size(gutter, size.height))
                drawLine(colors.menuGutterLine, Offset(gutter, 2.dp.toPx()), Offset(gutter, size.height - 2.dp.toPx()), density)
                drawLine(
                    androidx.compose.ui.graphics.Color.White.copy(alpha = if (colors.isDark) 0.08f else 1f),
                    Offset(gutter + density, 2.dp.toPx()), Offset(gutter + density, size.height - 2.dp.toPx()), density,
                )
            }
            .padding(3.dp),
    ) {
        entries.forEachIndexed { index, entry ->
            when (entry) {
                MenuEntry.Separator -> Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(start = GutterWidth + 4.dp, top = 3.dp, bottom = 3.dp)
                        .height(2.dp)
                        .drawBehind {
                            drawLine(colors.menuGutterLine, Offset(0f, 0f), Offset(size.width, 0f), density)
                            drawLine(androidx.compose.ui.graphics.Color.White.copy(alpha = if (colors.isDark) 0.08f else 1f), Offset(0f, density), Offset(size.width, density), density)
                        },
                )
                is MenuEntry.Item -> Box {
                    MenuItemRow(
                        entry,
                        highlighted = openSub == index,
                        onClick = {
                            if (entry.submenu != null) openSub = if (openSub == index) -1 else index
                            else { dismissAll(); entry.onClick() }
                        },
                    )
                    if (openSub == index && entry.submenu != null) {
                        var w by remember { mutableIntStateOf(0) }
                        Box(Modifier.fillMaxWidth().onSizeChanged { w = it.width })
                        Popup(
                            popupPositionProvider = remember(w) { AnchoredPositionProvider(IntOffset(w - 8, -8)) },
                            onDismissRequest = { openSub = -1 },
                            properties = PopupProperties(focusable = true),
                        ) { MenuPanel(entry.submenu, dismissAll) }
                    }
                }
            }
        }
    }
}

private val GutterWidth = 32.dp

@Composable
private fun MenuItemRow(item: MenuEntry.Item, highlighted: Boolean, onClick: () -> Unit) {
    val colors = AeroTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val lit = (pressed || highlighted) && item.enabled
    Row(
        Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 40.dp)
            .clickable(interaction, indication = null, enabled = item.enabled, role = Role.Button, onClick = onClick)
            .drawBehind {
                if (lit) drawSelection(colors.hoverTop, colors.selectionBottom, colors.selectionBorder, 3.dp.toPx(), 1f)
            }
            .padding(end = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(GutterWidth), contentAlignment = Alignment.Center) {
            if (item.icon != null) {
                Icon(item.icon, null, Modifier.size(16.dp), tint = if (item.enabled) colors.accent else colors.textDisabled)
            }
        }
        Spacer(Modifier.width(8.dp))
        Text(
            item.label,
            color = if (item.enabled) colors.text else colors.textDisabled,
            modifier = Modifier.weight(1f),
            maxLines = 1,
        )
        if (item.submenu != null) {
            Icon(AeroIcons.TriangleRight, null, Modifier.size(12.dp), tint = colors.text)
        }
    }
}

// ---------------------------------------------------------------- Drop-down list (combo popup)

@Composable
internal fun <T> AeroDropDownList(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    items: List<T>,
    selected: T,
    itemLabel: (T) -> String,
    onSelect: (T) -> Unit,
    anchorSize: IntSize,
) {
    if (!expanded) return
    val colors = AeroTheme.colors
    val density = LocalDensity.current
    val minWidthPx = anchorSize.width.toFloat()
    Popup(
        popupPositionProvider = remember(anchorSize) { AnchoredPositionProvider(IntOffset(0, anchorSize.height)) },
        onDismissRequest = onDismissRequest,
        properties = PopupProperties(focusable = true),
    ) {
        Column(
            Modifier
                .widthIn(min = with(density) { minWidthPx.toDp() })
                .heightIn(max = 320.dp)
                .shadow(4.dp)
                .background(colors.contentPane)
                .border(1.dp, colors.menuBorder)
                .verticalScroll(rememberScrollState())
                .padding(1.dp),
        ) {
            items.forEach { item ->
                val isSel = item == selected
                Text(
                    itemLabel(item),
                    color = if (isSel) colors.listSolidSelectionText else colors.text,
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectable(isSel, role = Role.RadioButton, onClick = { onSelect(item) })
                        .background(if (isSel) colors.listSolidSelection else androidx.compose.ui.graphics.Color.Transparent)
                        .defaultMinSize(minHeight = 40.dp)
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                )
            }
        }
    }
}

// ---------------------------------------------------------------- Tooltip

/**
 * Shows a Win7 tooltip (gray-to-white gradient, thin border, small shadow) above [content]
 * after a long press, without stealing the press from [content].
 */
@Composable
fun AeroTooltipBox(
    text: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    var visible by remember { mutableStateOf(false) }
    Box(
        modifier.pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val released = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                    waitForUpOrCancellation(PointerEventPass.Initial)
                }
                if (released == null) {
                    visible = true
                    waitForUpOrCancellation(PointerEventPass.Initial)
                }
            }
        },
        propagateMinConstraints = true,
    ) {
        content()
        if (visible) {
            LaunchedEffect(Unit) { delay(1800); visible = false }
            Popup(
                popupPositionProvider = remember { AnchoredPositionProvider(above = true, centerHorizontally = true, gap = 12) },
                onDismissRequest = { visible = false },
            ) { AeroTooltip(text) }
        }
    }
}

@Composable
fun AeroTooltip(text: String, modifier: Modifier = Modifier) {
    val colors = AeroTheme.colors
    Text(
        text,
        style = AeroTheme.typography.small.copy(color = colors.text),
        modifier = modifier
            .padding(4.dp)
            .shadow(3.dp, AeroShapes.Small)
            .background(Brush.verticalGradient(listOf(colors.tooltipTop, colors.tooltipBottom)), AeroShapes.Small)
            .border(1.dp, colors.tooltipBorder, AeroShapes.Small)
            .padding(horizontal = 8.dp, vertical = 4.dp),
    )
}

