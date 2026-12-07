package com.planner.ui.theme.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.planner.R
import com.planner.ui.theme.AeroShapes
import com.planner.ui.theme.AeroTheme
import com.planner.ui.theme.icons.AeroIcons

/**
 * Classic glossy green progress bar with a moving shimmer. Pass `null` for indeterminate
 * (a marquee block slides across).
 */
@Composable
fun GlossyProgressBar(progress: Float?, modifier: Modifier = Modifier) {
    val colors = AeroTheme.colors
    val transition = rememberInfiniteTransition(label = "progress")
    val shimmer by transition.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Restart),
        label = "shimmer",
    )
    Box(
        modifier
            .fillMaxWidth()
            .height(16.dp)
            .semantics {
                progressBarRangeInfo = if (progress == null) ProgressBarRangeInfo.Indeterminate
                else ProgressBarRangeInfo(progress.coerceIn(0f, 1f), 0f..1f)
            }
            .drawBehind {
                val px = density
                val r = CornerRadius(2 * px)
                drawRoundRect(Brush.verticalGradient(listOf(colors.progressTrackTop, colors.progressTrackBottom)), cornerRadius = r)
                drawRoundRect(colors.progressTrackBorder, cornerRadius = r, style = Stroke(px))
                val inner = 2 * px
                val fullW = size.width - 2 * inner
                val (fx, fw) = if (progress == null) {
                    val block = fullW * 0.25f
                    (inner - block + (fullW + block) * shimmer) to block
                } else inner to fullW * progress.coerceIn(0f, 1f)
                clipRect(inner, inner, size.width - inner, size.height - inner) {
                    if (fw > 0f) {
                        val h = size.height - 2 * inner
                        drawRect(
                            Brush.verticalGradient(
                                listOf(colors.progressFillTop, colors.progressFillBottom, colors.progressFillBottom, colors.progressFillTop.copy(alpha = 0.9f)),
                                startY = inner, endY = inner + h,
                            ),
                            topLeft = Offset(fx, inner), size = Size(fw, h),
                        )
                        // Top gloss.
                        drawRect(Color.White.copy(alpha = 0.35f), topLeft = Offset(fx, inner), size = Size(fw, h * 0.45f))
                        drawRect(colors.progressFillBorder, topLeft = Offset(fx, inner), size = Size(fw, h), style = Stroke(px))
                        if (progress != null) {
                            // Shimmer: a soft white band moving along the filled part.
                            val band = fullW * 0.3f
                            val bx = fx - band + (fw + band) * shimmer
                            clipRect(fx, inner, fx + fw, inner + h) {
                                drawRect(
                                    Brush.horizontalGradient(
                                        listOf(Color.Transparent, Color.White.copy(alpha = 0.55f), Color.Transparent),
                                        startX = bx, endX = bx + band,
                                    ),
                                    topLeft = Offset(bx, inner), size = Size(band, h),
                                )
                            }
                        }
                    }
                }
            },
    )
}

/**
 * Notification balloon (near the taskbar): pale gradient bubble with a tail pointing down,
 * an icon, a bold title, message text and a ✕. Tapping the body triggers [onClick].
 */
@Composable
fun NotificationBalloon(
    title: String,
    message: String,
    onClick: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    tailFraction: Float = 0.5f,
) {
    val colors = AeroTheme.colors
    val tail = 12.dp
    Box(
        modifier
            .widthIn(max = 360.dp)
            .semantics { liveRegion = LiveRegionMode.Polite }
            .drawBehind {
                val px = density
                val t = tail.toPx()
                val r = 6.dp.toPx()
                val h = size.height - t
                val tx = (size.width * tailFraction).coerceIn(r + t, size.width - r - t)
                val path = Path().apply {
                    addRoundRect(androidx.compose.ui.geometry.RoundRect(0f, 0f, size.width, h, CornerRadius(r)))
                    moveTo(tx - t * 0.7f, h - px)
                    lineTo(tx, size.height)
                    lineTo(tx + t * 0.4f, h - px)
                    close()
                }
                drawPath(path, Color.Black.copy(alpha = 0.18f), style = Stroke(4 * px))
                drawPath(path, Brush.verticalGradient(listOf(colors.balloonTop, colors.balloonBottom), endY = size.height))
                drawPath(path, colors.balloonBorder, style = Stroke(px))
            }
            .padding(bottom = tail),
    ) {
        Row(
            Modifier
                .clickable(onClick = onClick)
                .padding(start = 12.dp, top = 10.dp, bottom = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Image(AeroIcons.Bell, contentDescription = null, modifier = Modifier.size(28.dp))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = AeroTheme.typography.bodyStrong)
                Spacer(Modifier.height(2.dp))
                Text(message, style = AeroTheme.typography.body)
            }
            Box(
                Modifier
                    .size(40.dp)
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center,
            ) {
                Icon(AeroIcons.Close, stringResource(R.string.cd_close), Modifier.size(12.dp), tint = colors.textSecondary)
            }
        }
    }
}

/**
 * Information bar (pale yellow strip with an action), used for "Task deleted · Undo".
 */
@Composable
fun AeroInfoBar(
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: () -> Unit = {},
    onDismiss: (() -> Unit)? = null,
) {
    val colors = AeroTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .shadow(4.dp, AeroShapes.Small)
            .background(colors.infoBarBackground, AeroShapes.Small)
            .border(1.dp, colors.infoBarBorder, AeroShapes.Small)
            .clipToBounds()
            .semantics { liveRegion = LiveRegionMode.Polite }
            .padding(start = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(AeroIcons.InfoBalloon, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(message, modifier = Modifier.weight(1f).padding(vertical = 8.dp))
        if (actionLabel != null) AeroLink(actionLabel, onAction, Modifier.padding(horizontal = 8.dp))
        if (onDismiss != null) {
            Box(
                Modifier.defaultMinSize(40.dp, 40.dp).clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center,
            ) {
                Icon(AeroIcons.Close, stringResource(R.string.cd_close), Modifier.size(12.dp), tint = colors.textSecondary)
            }
        }
    }
}
