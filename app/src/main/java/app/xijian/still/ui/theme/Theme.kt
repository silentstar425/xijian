package app.xijian.still.ui.theme

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.EaseInOutCubic
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val ThemeTween = tween<Color>(durationMillis = 860, easing = EaseInOutCubic)

@Composable
private fun anim(target: Color, label: String): Color {
    val v by animateColorAsState(targetValue = target, animationSpec = ThemeTween, label = label)
    return v
}

@Composable
private fun animatePalette(target: XijianColors): XijianColors = target.copy(
    background = anim(target.background, "bg"),
    surface = anim(target.surface, "surface"),
    surfaceHigh = anim(target.surfaceHigh, "surfaceHigh"),
    surfaceHighest = anim(target.surfaceHighest, "surfaceHighest"),
    primary = anim(target.primary, "primary"),
    primarySoft = anim(target.primarySoft, "primarySoft"),
    secondary = anim(target.secondary, "secondary"),
    onBackground = anim(target.onBackground, "onBg"),
    onBackgroundMuted = anim(target.onBackgroundMuted, "muted"),
    onPrimary = anim(target.onPrimary, "onPrimary"),
    outline = anim(target.outline, "outline"),
    overlay = anim(target.overlay, "overlay"),
    danger = anim(target.danger, "danger"),
    success = anim(target.success, "success"),
    glow = anim(target.glow, "glow"),
    atmosphereTop = anim(target.atmosphereTop, "atmTop"),
    atmosphereMid = anim(target.atmosphereMid, "atmMid"),
    atmosphereBottom = anim(target.atmosphereBottom, "atmBot"),
    highlight = anim(target.highlight, "highlight"),
)

@Composable
fun XijianTheme(
    themeId: String = THEME_GROVE,
    darkMode: String = "light",
    reduceMotion: Boolean = false,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val dark = when (darkMode) {
        "light" -> false
        "dark" -> true
        else -> systemDark
    }
    val world = migrateThemeId(themeId)
    val target = resolveColors(world, dark)
    val colors = if (reduceMotion) target else animatePalette(target)
    val typography = rememberXijianType()
    val scheme: ColorScheme = if (dark) {
        darkColorScheme(
            primary = colors.primary,
            onPrimary = colors.onPrimary,
            secondary = colors.secondary,
            background = colors.background,
            onBackground = colors.onBackground,
            surface = colors.surface,
            onSurface = colors.onBackground,
            outline = colors.outline,
            error = colors.danger,
        )
    } else {
        lightColorScheme(
            primary = colors.primary,
            onPrimary = colors.onPrimary,
            secondary = colors.secondary,
            background = colors.background,
            onBackground = colors.onBackground,
            surface = colors.surface,
            onSurface = colors.onBackground,
            outline = colors.outline,
            error = colors.danger,
        )
    }
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            window.statusBarColor = android.graphics.Color.TRANSPARENT
            window.navigationBarColor = android.graphics.Color.TRANSPARENT
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
        }
    }
    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(
            LocalXijianColors provides colors,
            LocalXijianType provides typography,
            LocalXijianDark provides dark,
            LocalReduceMotion provides reduceMotion,
            LocalThemeId provides world,
        ) {
            Box(Modifier.fillMaxSize()) {
                LivingBackdrop(themeId = world, colors = colors, reduceMotion = reduceMotion)
                content()
            }
        }
    }
}

object XijianTheme {
    val colors: XijianColors
        @Composable get() = LocalXijianColors.current
    val type: XijianType
        @Composable get() = LocalXijianType.current
    val reduceMotion: Boolean
        @Composable get() = LocalReduceMotion.current
    val themeId: String
        @Composable get() = LocalThemeId.current
}
