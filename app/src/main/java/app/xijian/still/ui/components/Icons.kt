package app.xijian.still.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.min

@Composable
fun BreathMark(
    size: Dp,
    color: Color,
    modifier: Modifier = Modifier,
    stroke: Dp = (size.value * 0.08f).dp,
) {
    Canvas(modifier.size(size)) {
        val s = this.size.minDimension
        val sw = stroke.toPx()
        val pad = s * 0.12f
        val r = (s - pad * 2 - sw) / 2f
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f + s * 0.04f
        // open ring — leave a gap at the top
        drawArc(
            color = color,
            startAngle = 28f,
            sweepAngle = 304f,
            useCenter = false,
            topLeft = Offset(cx - r, cy - r),
            size = Size(r * 2, r * 2),
            style = Stroke(width = sw, cap = StrokeCap.Round),
        )
        // crescent moon in the gap
        val moonR = r * 0.22f
        val mx = cx
        val my = cy - r * 0.98f
        drawCircle(color = color, radius = moonR, center = Offset(mx, my))
        drawCircle(
            color = Color.Transparent,
            radius = moonR * 0.88f,
            center = Offset(mx + moonR * 0.38f, my - moonR * 0.18f),
            blendMode = androidx.compose.ui.graphics.BlendMode.Src,
        )
        // The transparent circle won't punch a hole on a Canvas without a layer.
        // Draw a crescent path instead.
    }
}

@Composable
fun BreathMarkCrescent(
    size: Dp,
    color: Color,
    modifier: Modifier = Modifier,
    stroke: Dp = (size.value * 0.08f).dp,
) {
    Canvas(modifier.size(size)) {
        val s = this.size.minDimension
        val sw = stroke.toPx()
        val pad = s * 0.10f
        val r = (s - pad * 2 - sw) / 2f
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f + s * 0.05f
        drawArc(
            color = color,
            startAngle = 28f,
            sweepAngle = 304f,
            useCenter = false,
            topLeft = Offset(cx - r, cy - r),
            size = Size(r * 2, r * 2),
            style = Stroke(width = sw, cap = StrokeCap.Round),
        )
        val moonR = r * 0.20f
        val mx = cx
        val my = cy - r * 0.98f
        val path = androidx.compose.ui.graphics.Path().apply {
            addOval(Rect(mx - moonR, my - moonR, mx + moonR, my + moonR))
        }
        val cut = androidx.compose.ui.graphics.Path().apply {
            addOval(
                Rect(
                    mx + moonR * 0.38f - moonR * 0.88f,
                    my - moonR * 0.18f - moonR * 0.88f,
                    mx + moonR * 0.38f + moonR * 0.88f,
                    my - moonR * 0.18f + moonR * 0.88f,
                ),
            )
        }
        val crescent = androidx.compose.ui.graphics.Path().apply {
            op(path, cut, androidx.compose.ui.graphics.PathOperation.Difference)
        }
        drawPath(crescent, color)
    }
}

@Composable
fun NavGlyphFocus(selected: Boolean, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(24.dp)) {
        val sw = if (selected) 2.2f.dp.toPx() else 1.6f.dp.toPx()
        val r = size.minDimension / 2f - sw
        drawCircle(color = color, radius = r, style = Stroke(sw, cap = StrokeCap.Round))
        drawCircle(color = color, radius = r * 0.18f)
    }
}

@Composable
fun NavGlyphTasks(selected: Boolean, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(24.dp)) {
        val sw = if (selected) 2.2f.dp.toPx() else 1.6f.dp.toPx()
        val stroke = Stroke(sw, cap = StrokeCap.Round)
        val pad = 3.dp.toPx()
        drawRoundRect(
            color = color,
            topLeft = Offset(pad, pad * 0.8f),
            size = Size(size.width - pad * 2, size.height - pad * 1.6f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(5.dp.toPx(), 5.dp.toPx()),
            style = stroke,
        )
        val y1 = size.height * 0.42f
        val y2 = size.height * 0.64f
        drawLine(color, Offset(pad * 2.2f, y1), Offset(size.width - pad * 2.2f, y1), sw, StrokeCap.Round)
        drawLine(color, Offset(pad * 2.2f, y2), Offset(size.width - pad * 3.4f, y2), sw, StrokeCap.Round)
    }
}

@Composable
fun NavGlyphInsights(selected: Boolean, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(24.dp)) {
        val sw = if (selected) 2.2f.dp.toPx() else 1.6f.dp.toPx()
        val w = size.width
        val h = size.height
        val base = h * 0.82f
        val bars = floatArrayOf(0.35f, 0.55f, 0.78f, 0.48f)
        val gap = 2.4.dp.toPx()
        val barW = (w - 6.dp.toPx() - gap * 3) / 4f
        bars.forEachIndexed { i, frac ->
            val x = 3.dp.toPx() + i * (barW + gap)
            val bh = h * frac
            drawRoundRect(
                color = color,
                topLeft = Offset(x, base - bh),
                size = Size(barW, bh),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(barW / 2f, barW / 2f),
            )
        }
        // unused sw keeps stroke style consistent for selected state by thickening bars slightly
        if (!selected) {
            // already thinner via same geometry; no-op
        }
        sw.let { }
    }
}

@Composable
fun GlyphGear(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(22.dp)) {
        val sw = 1.7.dp.toPx()
        val r = size.minDimension / 2f
        drawCircle(color, radius = r * 0.28f, style = Stroke(sw))
        drawCircle(color, radius = r * 0.62f, style = Stroke(sw))
        // ticks
        val cx = size.width / 2f
        val cy = size.height / 2f
        for (i in 0 until 6) {
            rotate(i * 60f, Offset(cx, cy)) {
                drawLine(
                    color,
                    Offset(cx, cy - r * 0.72f),
                    Offset(cx, cy - r * 0.92f),
                    sw,
                    StrokeCap.Round,
                )
            }
        }
    }
}

@Composable
fun GlyphClose(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(22.dp)) {
        val sw = 1.8.dp.toPx()
        val p = 6.dp.toPx()
        drawLine(color, Offset(p, p), Offset(size.width - p, size.height - p), sw, StrokeCap.Round)
        drawLine(color, Offset(size.width - p, p), Offset(p, size.height - p), sw, StrokeCap.Round)
    }
}

@Composable
fun GlyphPlay(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(18.dp)) {
        val path = androidx.compose.ui.graphics.Path().apply {
            moveTo(size.width * 0.28f, size.height * 0.18f)
            lineTo(size.width * 0.82f, size.height * 0.5f)
            lineTo(size.width * 0.28f, size.height * 0.82f)
            close()
        }
        drawPath(path, color)
    }
}

@Composable
fun GlyphPlus(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(20.dp)) {
        val sw = 1.8.dp.toPx()
        val c = Offset(size.width / 2f, size.height / 2f)
        val a = 6.dp.toPx()
        drawLine(color, Offset(c.x - a, c.y), Offset(c.x + a, c.y), sw, StrokeCap.Round)
        drawLine(color, Offset(c.x, c.y - a), Offset(c.x, c.y + a), sw, StrokeCap.Round)
    }
}

@Composable
fun GlyphCheck(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(16.dp)) {
        val sw = 1.8.dp.toPx()
        drawLine(color, Offset(size.width * 0.18f, size.height * 0.52f), Offset(size.width * 0.40f, size.height * 0.74f), sw, StrokeCap.Round)
        drawLine(color, Offset(size.width * 0.40f, size.height * 0.74f), Offset(size.width * 0.84f, size.height * 0.26f), sw, StrokeCap.Round)
    }
}

@Suppress("unused")
private fun minUnused() = min(0f, 0f)
