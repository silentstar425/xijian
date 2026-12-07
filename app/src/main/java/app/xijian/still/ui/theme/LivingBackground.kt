package app.xijian.still.ui.theme

import androidx.compose.animation.core.EaseInOutCubic
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun LivingBackdrop(
    themeId: String,
    colors: XijianColors,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val world = migrateThemeId(themeId)
    var shown by remember { mutableStateOf(world) }
    var incoming by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(world) {
        if (world != shown) {
            incoming = world
            kotlinx.coroutines.delay(880)
            shown = world
            incoming = null
        }
    }
    val incomingAlpha by animateFloatAsState(
        targetValue = if (incoming != null) 1f else 0f,
        animationSpec = tween(880, easing = EaseInOutCubic),
        label = "worldCross",
    )
    val time = rememberAnimatedTime(enabled = !reduceMotion)
    val seconds = time.value
    Canvas(modifier.fillMaxSize()) {
        paintWorld(shown, colorsForFallback(shown, colors), colors, seconds, reduceMotion, 1f)
        val next = incoming
        if (next != null && incomingAlpha > 0.01f) {
            paintWorld(next, colorsForFallback(next, colors), colors, seconds, reduceMotion, incomingAlpha)
        }
    }
}

private fun colorsForFallback(world: String, current: XijianColors): XijianColors {
    if (current.worldId == world) return current
    val option = ThemeCatalog.find { it.id == world } ?: ThemeCatalog.first()
    return if (current.isDark) option.dark else option.light
}

@Composable
fun rememberAnimatedTime(enabled: Boolean): State<Float> {
    val t = remember { mutableFloatStateOf(0f) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(enabled, lifecycle) {
        if (!enabled) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var last = 0L
            while (true) {
                withFrameNanos { now ->
                    if (last != 0L) {
                        val dt = ((now - last) / 1_000_000_000f).coerceIn(0f, 0.05f)
                        t.floatValue += dt
                    }
                    last = now
                }
            }
        }
    }
    return t
}

private fun DrawScope.paintWorld(
    world: String,
    palette: XijianColors,
    live: XijianColors,
    time: Float,
    reduceMotion: Boolean,
    alpha: Float,
) {
    val colors = if (live.worldId == world) live else palette
    val t = if (reduceMotion) 0f else time
    if (world == THEME_TIDE) {
        drawTide(colors, t, alpha)
    } else {
        drawGrove(colors, t, alpha)
    }
}

private fun DrawScope.drawGrove(c: XijianColors, t: Float, alpha: Float) {
    fun Color.a(x: Float) = copy(alpha = this.alpha * x * alpha)
    drawRect(
        brush = Brush.verticalGradient(
            listOf(c.atmosphereTop.a(1f), c.atmosphereMid.a(1f), c.atmosphereBottom.a(1f)),
        ),
    )
    // morning sun glow, upper right, gentle breath
    val breath = 0.72f + 0.28f * (0.5f + 0.5f * sin(t * 0.55f))
    val sun = Offset(size.width * 0.82f, size.height * 0.16f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(c.highlight.a(0.55f * breath), c.glow.a(0.18f * breath), Color.Transparent),
            center = sun,
            radius = size.minDimension * 0.62f,
        ),
        radius = size.minDimension * 0.62f,
        center = sun,
    )
    // center breathing wash behind the timer
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(c.glow.a(0.22f * breath), Color.Transparent),
            center = Offset(size.width / 2f, size.height * 0.42f),
            radius = size.minDimension * 0.48f,
        ),
        radius = size.minDimension * 0.48f,
        center = Offset(size.width / 2f, size.height * 0.42f),
    )
    // drifting mist bands
    for (i in 0 until 3) {
        val y = size.height * (0.28f + i * 0.22f) + sin(t * 0.18f + i) * 18f
        drawOval(
            color = c.highlight.a(0.07f + i * 0.02f),
            topLeft = Offset(-size.width * 0.15f + sin(t * 0.12f + i * 1.3f) * 40f, y),
            size = Size(size.width * 1.3f, 90f + i * 16f),
        )
    }
    // slow swaying leaves — silhouettes only, not a growing-tree metaphor
    val leafColor = c.primary.a(0.11f)
    for (i in 0 until 6) {
        val px = size.width * (0.08f + (i * 0.17f) % 0.86f)
        val baseY = size.height * (0.18f + ((i * 37) % 60) / 100f)
        val sway = sin(t * (0.22f + i * 0.03f) + i) * 10f
        val rot = sway * 1.6f + i * 18f
        val len = 28f + (i % 3) * 8f
        rotate(rot, Offset(px + sway, baseY)) {
            drawLeaf(Offset(px + sway, baseY), len, leafColor)
        }
    }
    // rising motes / pollen / dust of light
    for (i in 0 until 20) {
        val seed = i * 17.13f
        val speed = 8f + (i % 5) * 5f
        val x = size.width * ((0.06f + (sin(seed) * 0.5f + 0.5f) * 0.88f).toFloat()) +
            sin(t * (0.3f + i * 0.02f) + seed) * 18f
        val span = size.height + 120f
        val y = span - ((t * speed * 8f + seed * 40f) % span)
        val r = 1.6f + (i % 4) * 0.9f
        val a = 0.12f + 0.18f * (0.5f + 0.5f * sin(t * 0.8f + seed))
        drawCircle(c.highlight.a(a), r, Offset(x, y))
        if (i % 4 == 0) {
            drawCircle(c.primarySoft.a(a * 0.7f), r * 0.7f, Offset(x + 6f, y + 10f))
        }
    }
}

private fun DrawScope.drawLeaf(origin: Offset, length: Float, color: Color) {
    val path = Path()
    val w = length * 0.38f
    path.moveTo(origin.x, origin.y)
    path.cubicTo(
        origin.x + w, origin.y - length * 0.25f,
        origin.x + w, origin.y - length * 0.7f,
        origin.x, origin.y - length,
    )
    path.cubicTo(
        origin.x - w, origin.y - length * 0.7f,
        origin.x - w, origin.y - length * 0.25f,
        origin.x, origin.y,
    )
    drawPath(path, color)
}

private fun DrawScope.drawTide(c: XijianColors, t: Float, alpha: Float) {
    fun Color.a(x: Float) = copy(alpha = this.alpha * x * alpha)
    drawRect(
        brush = Brush.verticalGradient(
            listOf(c.atmosphereTop.a(1f), c.atmosphereMid.a(1f), c.atmosphereBottom.a(1f)),
        ),
    )
    val breath = 0.75f + 0.25f * (0.5f + 0.5f * sin(t * 0.45f))
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(c.glow.a(0.28f * breath), c.highlight.a(0.08f), Color.Transparent),
            center = Offset(size.width * 0.5f, size.height * 0.38f),
            radius = size.minDimension * 0.55f,
        ),
        radius = size.minDimension * 0.55f,
        center = Offset(size.width * 0.5f, size.height * 0.38f),
    )
    // caustic-like sine bands
    val path = Path()
    for (band in 0 until 5) {
        path.reset()
        val amp = 10f + band * 5f
        val yBase = size.height * (0.22f + band * 0.14f)
        val freq = 1.4f + band * 0.35f
        val phase = t * (0.28f + band * 0.07f) + band * 0.8f
        val steps = 28
        for (i in 0..steps) {
            val x = size.width * i / steps.toFloat()
            val y = yBase + sin(i / steps.toFloat() * freq * 2f * PI.toFloat() + phase) * amp
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path,
            color = c.highlight.a(0.14f - band * 0.015f),
            style = Stroke(width = 3.2f - band * 0.25f, cap = StrokeCap.Round),
        )
        // a second, slightly offset current
        path.reset()
        for (i in 0..steps) {
            val x = size.width * i / steps.toFloat()
            val y = yBase + 16f + sin(i / steps.toFloat() * freq * 2f * PI.toFloat() + phase + 1.1f) * (amp * 0.7f)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path,
            color = c.primarySoft.a(0.10f),
            style = Stroke(width = 2.2f, cap = StrokeCap.Round),
        )
    }
    // drifting caustic spots
    for (i in 0 until 8) {
        val cx = size.width * (0.12f + (i * 0.11f) % 0.8f) + sin(t * 0.25f + i) * 36f
        val cy = size.height * (0.25f + (i % 4) * 0.16f) + cos(t * 0.2f + i * 0.7f) * 22f
        val rx = 70f + (i % 3) * 24f
        val ry = 22f + (i % 2) * 8f
        drawOval(
            color = c.highlight.a(0.08f + 0.05f * (0.5f + 0.5f * sin(t * 0.7f + i))),
            topLeft = Offset(cx - rx, cy - ry),
            size = Size(rx * 2f, ry * 2f),
        )
    }
    // slow expanding ripples from a wandering origin
    val ox = size.width * 0.62f + sin(t * 0.15f) * size.width * 0.08f
    val oy = size.height * 0.48f + cos(t * 0.12f) * 30f
    for (i in 0 until 3) {
        val r = ((t * 28f + i * 48f) % 160f) + 20f
        val fade = 1f - (r / 180f)
        drawCircle(
            color = c.primary.a(0.10f * fade),
            radius = r,
            center = Offset(ox, oy),
            style = Stroke(width = 1.6f),
        )
    }
}
