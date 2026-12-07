package app.xijian.still.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import app.xijian.still.domain.DayInsight
import app.xijian.still.domain.TimeUtils
import app.xijian.still.ui.theme.XijianTheme
import java.time.LocalDate
import kotlin.math.max

@Composable
fun WeekBars(
    days: List<DayInsight>,
    goalMillis: Long,
    modifier: Modifier = Modifier,
) {
    val colors = XijianTheme.colors
    val typography = XijianTheme.type
    val maxMillis = max(days.maxOfOrNull { it.focusMillis } ?: 0L, goalMillis).coerceAtLeast(1L)
    val grow = remember { Animatable(0f) }
    LaunchedEffect(days) {
        grow.snapTo(0f)
        grow.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
    }
    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(132.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            days.forEach { day ->
                val frac = (day.focusMillis.toFloat() / maxMillis).coerceIn(0f, 1f)
                Column(
                    Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height((104.dp * frac * grow.value).coerceAtLeast(if (day.focusMillis > 0) 6.dp * grow.value else 3.dp))
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (day.focusMillis > 0) colors.primary else colors.surfaceHighest),
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            days.forEach { day ->
                val date = runCatching { LocalDate.parse(day.dayKey) }.getOrNull()
                Text(
                    text = date?.let { TimeUtils.weekLabel(it) } ?: "",
                    style = typography.caption,
                    color = colors.onBackgroundMuted,
                    modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
    }
}

@Composable
fun Heatmap(
    days: List<DayInsight>,
    modifier: Modifier = Modifier,
) {
    val colors = XijianTheme.colors
    val typography = XijianTheme.type
    val max = (days.maxOfOrNull { it.focusMillis } ?: 0L).coerceAtLeast(1L)
    val byKey = days.associateBy { it.dayKey }
    val today = LocalDate.now()
    val start = days.firstOrNull()?.dayKey?.let { LocalDate.parse(it) }
        ?: today.minusWeeks(17)
    // align to Monday
    val gridStart = start.minusDays((start.dayOfWeek.value - 1).toLong())
    val weeks = 18
    Column(modifier.fillMaxWidth()) {
        Text("专注热力", style = typography.label, color = colors.onBackgroundMuted)
        Spacer(Modifier.height(12.dp))
        Canvas(
            Modifier
                .fillMaxWidth()
                .aspectRatio(18f / 7f * 1.15f),
        ) {
            val gap = 3.dp.toPx()
            val cell = (size.width - gap * (weeks - 1)) / weeks
            for (w in 0 until weeks) {
                for (d in 0 until 7) {
                    val date = gridStart.plusWeeks(w.toLong()).plusDays(d.toLong())
                    if (date.isAfter(today)) continue
                    val millis = byKey[TimeUtils.dayKey(date)]?.focusMillis ?: 0L
                    val t = (millis.toFloat() / max).coerceIn(0f, 1f)
                    val col = when {
                        millis <= 0L -> colors.surfaceHighest
                        t < 0.25f -> colors.primary.copy(alpha = 0.35f)
                        t < 0.5f -> colors.primary.copy(alpha = 0.55f)
                        t < 0.75f -> colors.primary.copy(alpha = 0.78f)
                        else -> colors.primary
                    }
                    val x = w * (cell + gap)
                    val y = d * (cell + gap)
                    drawRoundRect(
                        color = col,
                        topLeft = Offset(x, y),
                        size = Size(cell, cell),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                    )
                }
            }
        }
    }
}

@Composable
fun GoalRing(
    progress: Float,
    label: String,
    caption: String,
    modifier: Modifier = Modifier,
) {
    val colors = XijianTheme.colors
    val typography = XijianTheme.type
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(72.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(72.dp)) {
                val sw = 6.dp.toPx()
                val pad = sw
                val d = size.minDimension - pad * 2
                val tl = Offset((size.width - d) / 2f, (size.height - d) / 2f)
                drawArc(
                    color = colors.outline,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = tl,
                    size = Size(d, d),
                    style = Stroke(sw, cap = StrokeCap.Round),
                )
                drawArc(
                    color = colors.primary,
                    startAngle = -90f,
                    sweepAngle = 360f * progress.coerceIn(0f, 1f),
                    useCenter = false,
                    topLeft = tl,
                    size = Size(d, d),
                    style = Stroke(sw, cap = StrokeCap.Round),
                )
            }
        }
        Column(Modifier.padding(start = 16.dp)) {
            Text(label, style = typography.titleSmall, color = colors.onBackground)
            Spacer(Modifier.height(2.dp))
            Text(caption, style = typography.caption, color = colors.onBackgroundMuted)
        }
    }
}
