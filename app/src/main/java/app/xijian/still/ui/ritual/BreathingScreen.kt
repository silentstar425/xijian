package app.xijian.still.ui.ritual

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOutCubic
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import app.xijian.still.ui.components.XijianTextButton
import app.xijian.still.ui.theme.LocalReduceMotion
import app.xijian.still.ui.theme.XijianTheme

@Composable
fun BreathingScreen(
    cycles: Int = 3,
    onSkip: () -> Unit,
    onFinished: () -> Unit,
) {
    val colors = XijianTheme.colors
    val typography = XijianTheme.type
    val reduce = LocalReduceMotion.current
    val scale = remember { Animatable(0.62f) }
    val halo = remember { Animatable(0.4f) }
    var label by remember { mutableStateOf("准备") }
    var cycleIndex by remember { mutableIntStateOf(0) }

    LaunchedEffect(reduce) {
        val inMs = if (reduce) 1600 else 4000
        val holdMs = if (reduce) 700 else 1600
        val outMs = if (reduce) 1800 else 5000
        repeat(cycles) { i ->
            cycleIndex = i + 1
            label = "吸气"
            scale.animateTo(1f, tween(inMs, easing = EaseInOutCubic))
            halo.animateTo(1f, tween(inMs, easing = EaseInOutCubic))
            label = "停留"
            scale.animateTo(1.04f, tween(holdMs, easing = EaseInOutCubic))
            label = "呼气"
            scale.animateTo(0.62f, tween(outMs, easing = EaseInOutCubic))
            halo.animateTo(0.4f, tween(outMs, easing = EaseInOutCubic))
        }
        onFinished()
    }

    Box(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        XijianTextButton("跳过", onSkip, modifier = Modifier.align(Alignment.TopEnd).padding(8.dp))
        Column(
            Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.size(320.dp), contentAlignment = Alignment.Center) {
                val ringColor = colors.primary
                Canvas(Modifier.size(320.dp)) {
                    val r = size.minDimension / 2f * scale.value * 0.52f
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(
                                colors.glow.copy(alpha = 0.45f * halo.value),
                                colors.highlight.copy(alpha = 0.12f * halo.value),
                                androidx.compose.ui.graphics.Color.Transparent,
                            ),
                        ),
                        radius = r * 1.55f,
                    )
                    drawCircle(ringColor.copy(alpha = 0.16f), radius = r)
                    drawCircle(ringColor, radius = r, style = Stroke(width = 3.5.dp.toPx()))
                    // quiet outer echo
                    drawCircle(
                        ringColor.copy(alpha = 0.12f * halo.value),
                        radius = r * (1.18f + 0.08f * halo.value),
                        style = Stroke(width = 1.5.dp.toPx()),
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    AnimatedContent(
                        targetState = label,
                        transitionSpec = { fadeIn(tween(280)) togetherWith fadeOut(tween(220)) },
                        label = "breathLabel",
                    ) { text ->
                        Text(text, style = typography.display, color = colors.onBackground)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("第 $cycleIndex / $cycles 次", style = typography.caption, color = colors.onBackgroundMuted)
                }
            }
        }
        Text(
            "先把呼吸放慢，再走进这段时间",
            style = typography.body,
            color = colors.onBackgroundMuted,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 36.dp),
        )
    }
}
