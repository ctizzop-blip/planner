package com.planner.ui.theme.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.planner.R
import com.planner.ui.theme.AeroShapes
import com.planner.ui.theme.AeroTheme
import com.planner.ui.theme.icons.AeroIcons
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle

/**
 * Compact month grid in the style of the Win7 taskbar calendar flyout: ◄ Month Year ► header,
 * weekday initials, today outlined in blue, the selected day filled with Explorer selection.
 */
@Composable
fun AeroMonthGrid(
    month: YearMonth,
    onMonthChange: (YearMonth) -> Unit,
    selected: LocalDate?,
    onSelect: (LocalDate) -> Unit,
    today: LocalDate,
    firstDayOfWeek: DayOfWeek,
    modifier: Modifier = Modifier,
) {
    val colors = AeroTheme.colors
    val locale = LocalConfiguration.current.locales[0]
    val title = remember(month, locale) { DateTimeFormatter.ofPattern("LLLL yyyy", locale).format(month) }
    Column(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            ArrowButton(left = true, description = stringResource(R.string.cd_previous_month)) { onMonthChange(month.minusMonths(1)) }
            Text(
                title,
                style = AeroTheme.typography.bodyStrong,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            ArrowButton(left = false, description = stringResource(R.string.cd_next_month)) { onMonthChange(month.plusMonths(1)) }
        }
        val days = remember(firstDayOfWeek) { (0..6).map { firstDayOfWeek.plus(it.toLong()) } }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
            days.forEach { d ->
                Text(
                    d.getDisplayName(TextStyle.SHORT, locale).take(2),
                    style = AeroTheme.typography.small,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        val first = month.atDay(1)
        val lead = ((first.dayOfWeek.value - firstDayOfWeek.value) + 7) % 7
        val start = first.minusDays(lead.toLong())
        val fullFormat = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale) }
        for (week in 0 until 6) {
            Row(Modifier.fillMaxWidth()) {
                for (d in 0 until 7) {
                    val date = start.plusDays((week * 7 + d).toLong())
                    val inMonth = YearMonth.from(date) == month
                    val isSelected = date == selected
                    val isToday = date == today
                    Box(
                        Modifier
                            .weight(1f)
                            .aspectRatio(1.15f)
                            .heightIn(min = 36.dp)
                            .padding(1.dp)
                            .clip(AeroShapes.Control)
                            .semantics {
                                contentDescription = fullFormat.format(date)
                                this.selected = isSelected
                            }
                            .clickable(role = Role.Button) { onSelect(date) }
                            .drawBehind {
                                val corner = 3.dp.toPx()
                                if (isSelected) drawSelection(colors.selectionTop, colors.selectionBottom, colors.selectionBorder, corner, 1f)
                                if (isToday) {
                                    drawRoundRect(
                                        colors.accent,
                                        topLeft = Offset(density, density),
                                        size = Size(size.width - 2 * density, size.height - 2 * density),
                                        cornerRadius = CornerRadius(corner),
                                        style = Stroke(1.5f * density),
                                    )
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            date.dayOfMonth.toString(),
                            color = if (inMonth) colors.text else colors.textDisabled,
                            style = if (isToday) AeroTheme.typography.bodyStrong else AeroTheme.typography.body,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ArrowButton(left: Boolean, description: String, onClick: () -> Unit) {
    GlossyButton(
        onClick = onClick,
        minHeight = 36.dp,
        minWidth = 44.dp,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(6.dp),
        modifier = Modifier.semantics { contentDescription = description },
    ) {
        Icon(if (left) AeroIcons.TriangleLeft else AeroIcons.TriangleRight, null, Modifier.size(14.dp))
    }
}

/**
 * A field that shows a date and opens a date-picker dialog when tapped.
 */
@Composable
fun AeroDateField(
    date: LocalDate,
    onDateChange: (LocalDate) -> Unit,
    today: LocalDate,
    firstDayOfWeek: DayOfWeek,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    val locale = LocalConfiguration.current.locales[0]
    val fmt = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale) }
    var open by remember { mutableStateOf(false) }
    Box(
        modifier
            .border(1.dp, AeroTheme.colors.inputBorder, AeroShapes.Small)
            .background(AeroTheme.colors.inputBackground, AeroShapes.Small)
            .clickable(role = Role.Button, onClickLabel = contentDescription) { open = true }
            .heightIn(min = 40.dp)
            .padding(horizontal = 10.dp)
            .wrapContentHeight(Alignment.CenterVertically)
            .semantics { if (contentDescription != null) this.contentDescription = contentDescription },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(fmt.format(date), modifier = Modifier.weight(1f, fill = false).padding(end = 8.dp))
            Icon(AeroIcons.ChevronDown, null, Modifier.size(16.dp), tint = AeroTheme.colors.text)
        }
    }
    if (open) {
        var month by remember { mutableStateOf(YearMonth.from(date)) }
        var pick by remember { mutableStateOf(date) }
        AeroDialog(
            title = stringResource(R.string.date_picker_title),
            onDismissRequest = { open = false },
            buttons = listOf(
                DialogButton(stringResource(R.string.ok), { onDateChange(pick); open = false }, isDefault = true),
                DialogButton(stringResource(R.string.cancel), { open = false }),
            ),
        ) {
            AeroMonthGrid(
                month = month,
                onMonthChange = { month = it },
                selected = pick,
                onSelect = { pick = it; month = YearMonth.from(it) },
                today = today,
                firstDayOfWeek = firstDayOfWeek,
            )
        }
    }
}
