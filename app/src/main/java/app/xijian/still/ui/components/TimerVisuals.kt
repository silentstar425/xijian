package app.xijian.still.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.xijian.still.domain.RunStatus
import app.xijian.still.domain.TimeUtils
import app.xijian.still.domain.TimerUiState
import app.xijian.still.ui.theme.LocalReduceMotion
import app.xijian.still.ui.theme.THEME_TIDE
import app.xijian.still.ui.theme.XijianTheme
import app.xijian.still.ui.theme.rememberAnimatedTime
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** Hard cap: motif tip may not go more than this many stroke-widths past the edge it grows from. */
private const val MAX_PROTRUSION_FACTOR = 1.5f
private const val SLOT_STEP_DEG = 10f

private enum class MotifKind { Grass, Tree, Mushroom, Spray, Dolphin, Whale }

private data class Motif(
    val kind: MotifKind,
    val angleDeg: Float,
    val inward: Boolean,
    val heightFrac: Float,
    val lean: Float,
    val variant: Int,
    val slot: Int,
)

@Composable
fun TimerRing(
    state: TimerUiState,
    modifier: Modifier = Modifier,
    ringSize: Dp = 308.dp,
    stroke: Dp = 9.dp,
) {
    val colors = XijianTheme.colors
    val typography = XijianTheme.type
    val reduceMotion = LocalReduceMotion.current
    val world = colors.worldId
    val target = if (state.isCountUp) {
        (state.elapsedMillis / (60f * 60f * 1_000f)).coerceIn(0f, 1f)
    } else {
        state.progress
    }
    val progress by animateFloatAsState(
        targetValue = target,
        animationSpec = if (reduceMotion) {
            tween(180)
        } else {
            tween(480, easing = FastOutSlowInEasing)
        },
        label = "ring",
    )
    val pulse = remember { Animatable(0.2f) }
    val pop = remember { Animatable(1f) }
    LaunchedEffect(state.status, reduceMotion) {
        if (reduceMotion) {
            pulse.snapTo(if (state.status == RunStatus.RUNNING) 0.55f else 0.2f)
            pop.snapTo(1f)
            return@LaunchedEffect
        }
        if (state.status == RunStatus.RUNNING) {
            pop.snapTo(0.94f)
            pop.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 320f))
            while (true) {
                pulse.animateTo(1f, tween(2800))
                pulse.animateTo(0.22f, tween(2800))
            }
        } else if (state.status == RunStatus.COMPLETED) {
            pulse.animateTo(1f, tween(420))
            pop.animateTo(1.03f, spring(dampingRatio = 0.6f, stiffness = 220f))
            pop.animateTo(1f, spring(dampingRatio = 0.7f, stiffness = 200f))
        } else {
            pulse.animateTo(0.2f, tween(400))
            pop.animateTo(1f, tween(300))
        }
    }
    val animateDecor = !reduceMotion && state.status == RunStatus.RUNNING
    val time = rememberAnimatedTime(enabled = animateDecor)
    val seconds = time.value
    val hours = state.displayMillis >= 3_600_000L
    Box(
        modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = pop.value
                scaleY = pop.value
            },
        contentAlignment = Alignment.Center,
    ) {
        val clockSp = (ringSize.value * 0.234f).coerceIn(36f, 72f)
        val hoursSp = (clockSp * 0.80f).coerceIn(32f, 58f)
        Canvas(Modifier.size(ringSize)) {
            val sw = stroke.toPx()
            val maxProt = sw * MAX_PROTRUSION_FACTOR
            val pad = maxProt + sw + 8.dp.toPx()
            val radius = (size.minDimension - pad * 2f) / 2f
            val breath = pulse.value
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        colors.glow.copy(alpha = 0.22f + breath * 0.18f),
                        colors.highlight.copy(alpha = 0.08f * breath),
                        Color.Transparent,
                    ),
                ),
                radius = radius + 28.dp.toPx() + breath * 10.dp.toPx(),
                center = center,
            )
            // Track and progress share one path radius and one stroke width.
            // Compose Stroke is centered on that path, so their inner and outer
            // edges coincide; the completed arc fills the track rather than
            // sitting inset toward the clock.
            drawCircle(
                color = colors.outline,
                radius = radius,
                style = Stroke(width = sw),
            )
            val sweep = (progress * 360f).coerceIn(0f, 360f)
            val start = -90f
            if (sweep > 0.15f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            colors.primary.copy(alpha = 0.65f),
                            colors.primary,
                            colors.secondary.copy(alpha = 0.95f),
                            colors.highlight.copy(alpha = 0.9f),
                            colors.primary,
                        ),
                        center = center,
                    ),
                    startAngle = start,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2f, radius * 2f),
                    style = Stroke(width = sw, cap = StrokeCap.Round),
                )
                val fontPx = (if (hours) hoursSp else clockSp).sp.toPx()
                val textHalfW = fontPx * (if (hours) 1.82f else 1.38f) + 8.dp.toPx()
                val textUp = fontPx * 0.45f + 8.dp.toPx()
                val textDown = fontPx * 0.45f + 28.dp.toPx()
                val planned = state.plannedMillis.coerceAtLeast(1L)
                val elapsedForGrow = if (state.isCountUp) {
                    state.elapsedMillis
                } else {
                    (progress * planned).toLong()
                }
                drawRingMotifs(
                    world = world,
                    start = start,
                    sweep = sweep,
                    radius = radius,
                    stroke = sw,
                    maxProt = maxProt,
                    seconds = seconds,
                    animate = animateDecor,
                    elapsedMillis = elapsedForGrow,
                    plannedMillis = if (state.isCountUp) 3_600_000L else planned,
                    textHalfW = textHalfW,
                    textUp = textUp,
                    textDown = textDown,
                    primary = colors.primary,
                    secondary = colors.secondary,
                    soft = colors.primarySoft,
                    highlight = colors.highlight,
                )
                val endAng = Math.toRadians((start + sweep).toDouble())
                val ex = center.x + radius * cos(endAng).toFloat()
                val ey = center.y + radius * sin(endAng).toFloat()
                drawCircle(colors.highlight.copy(alpha = 0.35f * breath + 0.18f), 6.dp.toPx(), Offset(ex, ey))
                drawCircle(colors.primary, 3.5.dp.toPx(), Offset(ex, ey))
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = TimeUtils.formatClock(state.displayMillis),
                style = typography.timer.copy(fontSize = if (hours) hoursSp.sp else clockSp.sp),
                color = colors.onBackground,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = state.phase.label,
                style = typography.label,
                color = colors.onBackgroundMuted,
            )
        }
    }
}

@Composable
fun TimerMinimal(
    state: TimerUiState,
    modifier: Modifier = Modifier,
) {
    val colors = XijianTheme.colors
    val typography = XijianTheme.type
    val reduceMotion = LocalReduceMotion.current
    val world = colors.worldId
    val target = if (state.isCountUp) {
        (state.elapsedMillis / (60f * 60f * 1_000f)).coerceIn(0f, 1f)
    } else {
        state.progress
    }
    val progress by animateFloatAsState(
        targetValue = target,
        animationSpec = tween(if (reduceMotion) 180 else 480, easing = FastOutSlowInEasing),
        label = "line",
    )
    val animateDecor = !reduceMotion && state.status == RunStatus.RUNNING
    val time = rememberAnimatedTime(enabled = animateDecor)
    val seconds = time.value
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = state.phase.label,
            style = typography.label,
            color = colors.onBackgroundMuted,
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = TimeUtils.formatClock(state.displayMillis),
            style = typography.timer,
            color = colors.onBackground,
        )
        Spacer(Modifier.height(22.dp))
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(36.dp),
        ) {
            val sw = 5.dp.toPx()
            val maxProt = sw * MAX_PROTRUSION_FACTOR
            val y = size.height / 2f
            val x0 = 8.dp.toPx()
            val x1 = size.width - 8.dp.toPx()
            // Same y, same stroke width as the progress fill — one shared bar.
            drawLine(colors.outline, Offset(x0, y), Offset(x1, y), sw, StrokeCap.Round)
            val end = x0 + (x1 - x0) * progress.coerceIn(0f, 1f)
            if (end - x0 > 1f) {
                drawLine(colors.primary, Offset(x0, y), Offset(end, y), sw, StrokeCap.Round)
                val planned = if (state.isCountUp) 3_600_000L else state.plannedMillis.coerceAtLeast(1L)
                val elapsedForGrow = if (state.isCountUp) state.elapsedMillis else (progress * planned).toLong()
                drawLinearMotifs(
                    world = world,
                    x0 = x0,
                    end = end,
                    y = y,
                    stroke = sw,
                    maxProt = maxProt,
                    seconds = seconds,
                    animate = animateDecor,
                    elapsedMillis = elapsedForGrow,
                    plannedMillis = planned,
                    primary = colors.primary,
                    secondary = colors.secondary,
                    soft = colors.primarySoft,
                    highlight = colors.highlight,
                )
            }
        }
    }
}

private fun DrawScope.drawRingMotifs(
    world: String,
    start: Float,
    sweep: Float,
    radius: Float,
    stroke: Float,
    maxProt: Float,
    seconds: Float,
    animate: Boolean,
    elapsedMillis: Long,
    plannedMillis: Long,
    textHalfW: Float,
    textUp: Float,
    textDown: Float,
    primary: Color,
    secondary: Color,
    soft: Color,
    highlight: Color,
) {
    val outerEdge = radius + stroke / 2f
    val innerEdge = radius - stroke / 2f
    val motifs = motifsAlong(world, start, sweep)
    val planned = plannedMillis.coerceAtLeast(1L)
    for (m in motifs) {
        val coveredAt = (((m.angleDeg - start + 360f) % 360f) / 360f) * planned
        val grow = if (!animate) {
            1f
        } else {
            easeOut(((elapsedMillis - coveredAt).toFloat() / 720f).coerceIn(0f, 1f))
        }
        if (grow <= 0.02f) continue
        val cap = if (m.inward) {
            inwardBudget(m.angleDeg, innerEdge, maxProt, textHalfW, textUp, textDown)
        } else {
            maxProt
        }
        if (cap <= 0.4f) continue
        var h = cap * m.heightFrac * grow
        if (animate) {
            // Subtle breathe, then hard-clamp so overshoot cannot break the cap.
            h *= (1f + 0.08f * sin(seconds * 1.4f + m.slot * 0.7f))
        }
        h = h.coerceIn(0f, cap)
        val edge = if (m.inward) innerEdge else outerEdge
        val origin = polar(center, edge, m.angleDeg)
        drawMotif(
            kind = m.kind,
            origin = origin,
            angleDeg = m.angleDeg,
            inward = m.inward,
            height = h,
            lean = m.lean,
            variant = m.variant,
            seconds = if (animate) seconds else 0f,
            primary = primary,
            secondary = secondary,
            soft = soft,
            highlight = highlight,
        )
    }
}

private fun DrawScope.drawLinearMotifs(
    world: String,
    x0: Float,
    end: Float,
    y: Float,
    stroke: Float,
    maxProt: Float,
    seconds: Float,
    animate: Boolean,
    elapsedMillis: Long,
    plannedMillis: Long,
    primary: Color,
    secondary: Color,
    soft: Color,
    highlight: Color,
) {
    val length = (end - x0).coerceAtLeast(0f)
    if (length < 8f) return
    val step = 36.dp.toPx()
    val count = (length / step).toInt().coerceAtMost(20)
    val planned = plannedMillis.coerceAtLeast(1L)
    val fakeSweep = (count + 1) * SLOT_STEP_DEG
    val motifs = motifsAlong(world, 0f, fakeSweep)
    for (m in motifs) {
        val t = ((m.angleDeg / fakeSweep).coerceIn(0f, 1f))
        val x = x0 + t * length
        if (x > end - 4f) continue
        val coveredAt = (t * planned)
        val grow = if (!animate) 1f else easeOut(((elapsedMillis - coveredAt).toFloat() / 720f).coerceIn(0f, 1f))
        if (grow <= 0.02f) continue
        var h = maxProt * m.heightFrac * grow
        if (animate) h *= (1f + 0.08f * sin(seconds * 1.4f + m.slot * 0.7f))
        h = h.coerceIn(0f, maxProt)
        val origin = Offset(x, y + if (m.inward) stroke / 2f else -stroke / 2f)
        // Map linear "up" to angle -90 (outward above the line) or 90 (below).
        val ang = if (m.inward) 90f else -90f
        drawMotif(
            kind = m.kind,
            origin = origin,
            angleDeg = ang,
            inward = false, // growth dir already encoded in ang
            height = h,
            lean = m.lean,
            variant = m.variant,
            seconds = if (animate) seconds else 0f,
            primary = primary,
            secondary = secondary,
            soft = soft,
            highlight = highlight,
        )
    }
}

private fun motifsAlong(world: String, start: Float, sweep: Float): List<Motif> {
    if (sweep <= 0.5f) return emptyList()
    val tide = world == THEME_TIDE
    val salt = if (tide) 29 else 17
    val out = ArrayList<Motif>(8)
    val slots = (sweep / SLOT_STEP_DEG).toInt().coerceAtLeast(0)
    for (i in 0 until slots) {
        val ang = start + (i + 0.5f) * SLOT_STEP_DEG
        if (ang - start > sweep) break
        val roll = slotUnit(i, salt)
        val kind = pickKind(tide, roll) ?: continue
        val inward = slotUnit(i, salt + 91) < 0.46f
        val heightFrac = when (kind) {
            MotifKind.Grass, MotifKind.Spray -> 0.55f + 0.30f * slotUnit(i, salt + 3)
            MotifKind.Mushroom, MotifKind.Dolphin -> 0.70f + 0.22f * slotUnit(i, salt + 3)
            MotifKind.Tree, MotifKind.Whale -> 0.82f + 0.18f * slotUnit(i, salt + 3)
        }
        val lean = (slotUnit(i, salt + 11) - 0.5f) * 1.4f
        val variant = (slotUnit(i, salt + 19) * 3f).toInt().coerceIn(0, 2)
        out += Motif(kind, ang, inward, heightFrac.coerceIn(0.45f, 1f), lean.coerceIn(-0.8f, 0.8f), variant, i)
    }
    return out
}

/**
 * Modest, uneven probabilities. Most slots stay empty so the ring remains clean.
 * Common: grass / spray. Rare: tree, mushroom, dolphin. Rarest: whale.
 */
private fun pickKind(tide: Boolean, roll: Float): MotifKind? {
    return if (tide) {
        when {
            roll < 0.12f -> MotifKind.Spray
            roll < 0.16f -> MotifKind.Dolphin
            roll < 0.178f -> MotifKind.Whale
            else -> null
        }
    } else {
        when {
            roll < 0.12f -> MotifKind.Grass
            roll < 0.165f -> MotifKind.Mushroom
            roll < 0.195f -> MotifKind.Tree
            else -> null
        }
    }
}

private fun inwardBudget(
    angleDeg: Float,
    innerEdge: Float,
    maxProt: Float,
    textHalfW: Float,
    textUp: Float,
    textDown: Float,
): Float {
    val rad = Math.toRadians(angleDeg.toDouble())
    val cosA = cos(rad).toFloat()
    val sinA = sin(rad).toFloat()
    val c = abs(cosA)
    val s = abs(sinA)
    val rHoriz = if (c < 1e-4f) Float.POSITIVE_INFINITY else textHalfW / c
    val rVert = when {
        s < 1e-4f -> Float.POSITIVE_INFINITY
        sinA > 0f -> textDown / s
        else -> textUp / s
    }
    val rExit = min(rHoriz, rVert)
    // Tip stays at r >= rExit, growing inward from innerEdge, and never past maxProt.
    return (innerEdge - rExit).coerceIn(0f, maxProt)
}

private fun DrawScope.drawMotif(
    kind: MotifKind,
    origin: Offset,
    angleDeg: Float,
    inward: Boolean,
    height: Float,
    lean: Float,
    variant: Int,
    seconds: Float,
    primary: Color,
    secondary: Color,
    soft: Color,
    highlight: Color,
) {
    if (height < 0.8f) return
    val rad = Math.toRadians(angleDeg.toDouble())
    var dirX = cos(rad).toFloat()
    var dirY = sin(rad).toFloat()
    if (inward) {
        dirX = -dirX
        dirY = -dirY
    }
    val tanX = -dirY
    val tanY = dirX
    val sway = if (seconds == 0f) 0f else sin(seconds * 1.8f + lean * 2f) * 0.12f
    fun pt(x: Float, y: Float): Offset {
        val sx = x + sway * y
        return Offset(origin.x + tanX * sx + dirX * y, origin.y + tanY * sx + dirY * y)
    }
    val ink = primary
    val inkSoft = primary.copy(alpha = 0.94f)
    val wash = soft.copy(alpha = 0.88f)
    val lit = highlight.copy(alpha = 0.55f)
    val rim = Stroke(width = (height * 0.055f).coerceIn(0.9f, 1.6f), cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)
    fun P(): Path = Path()
    fun fill(path: Path, color: Color, strokeAlso: Boolean = true) {
        drawPath(path, color, style = Fill)
        if (strokeAlso) drawPath(path, ink.copy(alpha = 0.55f), style = rim)
    }
    when (kind) {
        MotifKind.Grass -> {
            // Three tapered blades, filled like a small tuft of new growth.
            val specs = when (variant % 3) {
                1 -> listOf(Triple(-0.28f, 0.74f, 0.10f), Triple(0.02f, 1f, 0.12f), Triple(0.30f, 0.82f, 0.09f))
                2 -> listOf(Triple(-0.22f, 0.86f, 0.10f), Triple(0.08f, 1f, 0.12f), Triple(0.34f, 0.70f, 0.08f))
                else -> listOf(Triple(-0.32f, 0.80f, 0.10f), Triple(-0.02f, 1f, 0.13f), Triple(0.26f, 0.78f, 0.09f))
            }
            for ((i, spec) in specs.withIndex()) {
                val (tx, ty, w) = spec
                val tipX = (tx + lean * 0.12f) * height
                val tipY = ty * height
                val baseX = tx * height * 0.22f
                val half = w * height
                val path = P()
                val a = pt(baseX - half, 0f)
                val b = pt(baseX + half, 0f)
                val tip = pt(tipX, tipY)
                val midL = pt(baseX - half * 0.25f + tipX * 0.45f, tipY * 0.42f)
                val midR = pt(baseX + half * 0.25f + tipX * 0.45f, tipY * 0.42f)
                path.moveTo(a.x, a.y)
                path.quadraticTo(midL.x, midL.y, tip.x, tip.y)
                path.quadraticTo(midR.x, midR.y, b.x, b.y)
                path.close()
                fill(path, if (i == 1) inkSoft else ink.copy(alpha = 0.82f))
                if (i == 1) {
                    // Windward highlight along the tallest blade.
                    val hi = P()
                    val h0 = pt(baseX - half * 0.15f, height * 0.08f)
                    hi.moveTo(h0.x, h0.y)
                    val hm = pt(tipX * 0.55f - half * 0.2f, tipY * 0.5f)
                    hi.quadraticTo(hm.x, hm.y, tip.x, tip.y)
                    drawPath(hi, lit, style = Stroke(width = (height * 0.05f).coerceAtLeast(0.8f), cap = StrokeCap.Round))
                }
            }
        }
        MotifKind.Mushroom -> {
            val stemH = height * 0.46f
            val stemTopW = height * 0.10f
            val stemBaseW = height * 0.14f
            val stem = P()
            stem.moveTo(pt(-stemBaseW, 0f).x, pt(-stemBaseW, 0f).y)
            stem.lineTo(pt(stemBaseW, 0f).x, pt(stemBaseW, 0f).y)
            stem.cubicTo(
                pt(stemTopW, stemH * 0.45f).x, pt(stemTopW, stemH * 0.45f).y,
                pt(stemTopW, stemH * 0.75f).x, pt(stemTopW, stemH * 0.75f).y,
                pt(stemTopW * 0.85f, stemH).x, pt(stemTopW * 0.85f, stemH).y,
            )
            stem.lineTo(pt(-stemTopW * 0.85f, stemH).x, pt(-stemTopW * 0.85f, stemH).y)
            stem.cubicTo(
                pt(-stemTopW, stemH * 0.75f).x, pt(-stemTopW, stemH * 0.75f).y,
                pt(-stemTopW, stemH * 0.45f).x, pt(-stemTopW, stemH * 0.45f).y,
                pt(-stemBaseW, 0f).x, pt(-stemBaseW, 0f).y,
            )
            stem.close()
            fill(stem, wash)
            val capW = height * 0.62f
            val capY = stemH * 0.92f
            val cap = P()
            cap.moveTo(pt(-capW, capY + height * 0.06f).x, pt(-capW, capY + height * 0.06f).y)
            cap.quadraticTo(
                pt(-capW * 1.02f, height * 0.72f).x, pt(-capW * 1.02f, height * 0.72f).y,
                pt(0f, height).x, pt(0f, height).y,
            )
            cap.quadraticTo(
                pt(capW * 1.02f, height * 0.72f).x, pt(capW * 1.02f, height * 0.72f).y,
                pt(capW, capY + height * 0.06f).x, pt(capW, capY + height * 0.06f).y,
            )
            cap.quadraticTo(
                pt(0f, capY - height * 0.04f).x, pt(0f, capY - height * 0.04f).y,
                pt(-capW, capY + height * 0.06f).x, pt(-capW, capY + height * 0.06f).y,
            )
            cap.close()
            fill(cap, inkSoft)
            // Dome highlight
            val hi = P()
            hi.moveTo(pt(-capW * 0.42f, height * 0.78f).x, pt(-capW * 0.42f, height * 0.78f).y)
            hi.quadraticTo(
                pt(-capW * 0.12f, height * 0.96f).x, pt(-capW * 0.12f, height * 0.96f).y,
                pt(capW * 0.18f, height * 0.86f).x, pt(capW * 0.18f, height * 0.86f).y,
            )
            drawPath(hi, lit, style = Stroke(width = (height * 0.07f).coerceAtLeast(1f), cap = StrokeCap.Round))
            if (variant != 1) {
                drawCircle(highlight.copy(alpha = 0.45f), height * 0.045f, pt(-capW * 0.22f, height * 0.72f))
                drawCircle(highlight.copy(alpha = 0.35f), height * 0.035f, pt(capW * 0.18f, height * 0.68f))
            }
        }
        MotifKind.Tree -> {
            val trunkH = height * 0.38f
            val trunk = P()
            trunk.moveTo(pt(-height * 0.10f, 0f).x, pt(-height * 0.10f, 0f).y)
            trunk.lineTo(pt(height * 0.10f, 0f).x, pt(height * 0.10f, 0f).y)
            trunk.lineTo(pt(height * 0.045f + lean * height * 0.03f, trunkH).x, pt(height * 0.045f + lean * height * 0.03f, trunkH).y)
            trunk.lineTo(pt(-height * 0.045f + lean * height * 0.03f, trunkH).x, pt(-height * 0.045f + lean * height * 0.03f, trunkH).y)
            trunk.close()
            fill(trunk, ink.copy(alpha = 0.85f), strokeAlso = false)
            val cx = lean * height * 0.04f
            fun lobe(dx: Float, dy: Float, r: Float, color: Color) {
                val c = pt(cx + dx, dy)
                val path = P()
                path.addOval(
                    androidx.compose.ui.geometry.Rect(
                        c.x - r * 0.85f,
                        c.y - r,
                        c.x + r * 0.85f,
                        c.y + r * 0.82f,
                    ),
                )
                fill(path, color)
            }
            val canopy = height * 0.40f
            lobe(-canopy * 0.42f, trunkH + canopy * 0.42f, canopy * 0.62f, ink.copy(alpha = 0.80f))
            lobe(canopy * 0.40f, trunkH + canopy * 0.40f, canopy * 0.60f, ink.copy(alpha = 0.84f))
            lobe(0f, height - canopy * 0.42f, canopy * 0.72f, inkSoft)
            // Lit rim on the top-left of the crown.
            val hi = P()
            val h0 = pt(cx - canopy * 0.28f, height * 0.72f)
            hi.moveTo(h0.x, h0.y)
            hi.quadraticTo(
                pt(cx - canopy * 0.08f, height * 0.96f).x, pt(cx - canopy * 0.08f, height * 0.96f).y,
                pt(cx + canopy * 0.18f, height * 0.84f).x, pt(cx + canopy * 0.18f, height * 0.84f).y,
            )
            drawPath(hi, lit, style = Stroke(width = (height * 0.07f).coerceAtLeast(1f), cap = StrokeCap.Round))
        }
        MotifKind.Spray -> {
            // A small crest plus teardrop droplets, not stick-lines.
            val crest = P()
            crest.moveTo(pt(-height * 0.28f, 0f).x, pt(-height * 0.28f, 0f).y)
            crest.quadraticTo(
                pt(0f, height * 0.28f).x, pt(0f, height * 0.28f).y,
                pt(height * 0.28f, 0f).x, pt(height * 0.28f, 0f).y,
            )
            crest.quadraticTo(
                pt(0f, height * 0.10f).x, pt(0f, height * 0.10f).y,
                pt(-height * 0.28f, 0f).x, pt(-height * 0.28f, 0f).y,
            )
            crest.close()
            fill(crest, inkSoft)
            val drops = listOf(
                Triple(-0.32f + lean * 0.06f, 0.62f, 0.11f),
                Triple(0.02f + lean * 0.04f, 1.00f, 0.13f),
                Triple(0.30f + lean * 0.05f, 0.72f, 0.10f),
            )
            for ((dx, dy, r) in drops) {
                val cx = dx * height
                val cy = dy * height
                val rad = r * height
                val drop = P()
                val tip = pt(cx, cy)
                val left = pt(cx - rad, cy - rad * 0.65f)
                val right = pt(cx + rad, cy - rad * 0.65f)
                val base = pt(cx, cy - rad * 1.15f)
                drop.moveTo(tip.x, tip.y)
                drop.quadraticTo(left.x, left.y, base.x, base.y)
                drop.quadraticTo(right.x, right.y, tip.x, tip.y)
                drop.close()
                fill(drop, inkSoft, strokeAlso = false)
                drawCircle(lit, rad * 0.28f, pt(cx - rad * 0.15f, cy - rad * 0.35f))
            }
        }
        MotifKind.Dolphin -> {
            val h = height
            val body = P()
            val tail = pt(-h * 0.55f, h * 0.34f)
            body.moveTo(tail.x, tail.y)
            body.quadraticTo(pt(-h * 0.08f, h * 0.10f).x, pt(-h * 0.08f, h * 0.10f).y, pt(h * 0.62f, h * 0.32f).x, pt(h * 0.62f, h * 0.32f).y)
            body.quadraticTo(pt(h * 0.92f, h * 0.36f).x, pt(h * 0.92f, h * 0.36f).y, pt(h * 0.88f, h * 0.48f).x, pt(h * 0.88f, h * 0.48f).y)
            body.quadraticTo(pt(h * 0.70f, h * 0.60f).x, pt(h * 0.70f, h * 0.60f).y, pt(h * 0.28f, h * 0.70f).x, pt(h * 0.28f, h * 0.70f).y)
            body.quadraticTo(pt(-h * 0.02f, h * 0.96f).x, pt(-h * 0.02f, h * 0.96f).y, pt(-h * 0.32f, h * 0.62f).x, pt(-h * 0.32f, h * 0.62f).y)
            body.quadraticTo(pt(-h * 0.46f, h * 0.48f).x, pt(-h * 0.46f, h * 0.48f).y, tail.x, tail.y)
            body.close()
            fill(body, inkSoft)
            val fin = P()
            fin.moveTo(pt(h * 0.02f, h * 0.70f).x, pt(h * 0.02f, h * 0.70f).y)
            fin.quadraticTo(pt(h * 0.10f, h * 1.00f).x, pt(h * 0.10f, h * 1.00f).y, pt(h * 0.30f, h * 0.68f).x, pt(h * 0.30f, h * 0.68f).y)
            fin.close()
            fill(fin, ink)
            val fluke = P()
            fluke.moveTo(tail.x, tail.y)
            fluke.quadraticTo(pt(-h * 0.95f, h * 0.72f).x, pt(-h * 0.95f, h * 0.72f).y, pt(-h * 0.70f, h * 0.42f).x, pt(-h * 0.70f, h * 0.42f).y)
            fluke.lineTo(pt(-h * 0.62f, h * 0.34f).x, pt(-h * 0.62f, h * 0.34f).y)
            fluke.quadraticTo(pt(-h * 0.92f, h * 0.06f).x, pt(-h * 0.92f, h * 0.06f).y, tail.x, tail.y)
            fluke.close()
            fill(fluke, ink)
            drawCircle(lit, h * 0.045f, pt(h * 0.62f, h * 0.46f))
        }
        MotifKind.Whale -> {
            val h = height
            val body = P()
            val tail = pt(-h * 0.62f, h * 0.40f)
            body.moveTo(tail.x, tail.y)
            body.quadraticTo(pt(-h * 0.10f, h * 0.14f).x, pt(-h * 0.10f, h * 0.14f).y, pt(h * 0.48f, h * 0.28f).x, pt(h * 0.48f, h * 0.28f).y)
            body.quadraticTo(pt(h * 0.85f, h * 0.32f).x, pt(h * 0.85f, h * 0.32f).y, pt(h * 0.78f, h * 0.50f).x, pt(h * 0.78f, h * 0.50f).y)
            body.quadraticTo(pt(h * 0.58f, h * 0.66f).x, pt(h * 0.58f, h * 0.66f).y, pt(h * 0.12f, h * 0.72f).x, pt(h * 0.12f, h * 0.72f).y)
            body.quadraticTo(pt(-h * 0.12f, h * 0.92f).x, pt(-h * 0.12f, h * 0.92f).y, pt(-h * 0.42f, h * 0.60f).x, pt(-h * 0.42f, h * 0.60f).y)
            body.quadraticTo(pt(-h * 0.54f, h * 0.50f).x, pt(-h * 0.54f, h * 0.50f).y, tail.x, tail.y)
            body.close()
            fill(body, inkSoft)
            val fluke = P()
            fluke.moveTo(tail.x, tail.y)
            fluke.quadraticTo(pt(-h * 1.02f, h * 0.78f).x, pt(-h * 1.02f, h * 0.78f).y, pt(-h * 0.78f, h * 0.48f).x, pt(-h * 0.78f, h * 0.48f).y)
            fluke.lineTo(pt(-h * 0.70f, h * 0.40f).x, pt(-h * 0.70f, h * 0.40f).y)
            fluke.quadraticTo(pt(-h * 1.00f, h * 0.08f).x, pt(-h * 1.00f, h * 0.08f).y, tail.x, tail.y)
            fluke.close()
            fill(fluke, ink)
            // Tiny pectoral
            val arm = P()
            arm.moveTo(pt(h * 0.10f, h * 0.30f).x, pt(h * 0.10f, h * 0.30f).y)
            arm.quadraticTo(pt(h * 0.22f, h * 0.04f).x, pt(h * 0.22f, h * 0.04f).y, pt(h * 0.32f, h * 0.22f).x, pt(h * 0.32f, h * 0.22f).y)
            arm.close()
            fill(arm, ink.copy(alpha = 0.85f), strokeAlso = false)
            // Soft spout — two droplets at the crown, still within the height cap.
            drawCircle(lit, h * 0.06f, pt(h * 0.08f, h * 0.88f))
            drawCircle(highlight.copy(alpha = 0.5f), h * 0.045f, pt(h * 0.18f, h * 0.98f))
        }
    }

}

private fun polar(center: Offset, r: Float, angleDeg: Float): Offset {
    val rad = Math.toRadians(angleDeg.toDouble())
    return Offset(center.x + r * cos(rad).toFloat(), center.y + r * sin(rad).toFloat())
}

private fun easeOut(t: Float): Float {
    val u = t.coerceIn(0f, 1f)
    return 1f - (1f - u) * (1f - u)
}

/** Deterministic 0..1 hash so motifs stay put as the arc grows. */
private fun slotUnit(slot: Int, salt: Int): Float {
    // Simple LCG; keep in sync with render_screenshots.py
    val x = (((slot + 1).toLong() * 1_103_515_245L + salt.toLong() * 12_345L) and 0xFFFF_FFFFL).toInt() and 0x7FFF_FFFF
    return (x % 10_000) / 10_000f
}
