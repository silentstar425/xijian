package app.xijian.still.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class XijianColors(
    val background: Color,
    val surface: Color,
    val surfaceHigh: Color,
    val surfaceHighest: Color,
    val primary: Color,
    val primarySoft: Color,
    val secondary: Color,
    val onBackground: Color,
    val onBackgroundMuted: Color,
    val onPrimary: Color,
    val outline: Color,
    val overlay: Color,
    val danger: Color,
    val success: Color,
    val glow: Color,
    val atmosphereTop: Color,
    val atmosphereMid: Color,
    val atmosphereBottom: Color,
    val highlight: Color,
    val isDark: Boolean,
    val worldId: String,
)

data class ThemeOption(
    val id: String,
    val title: String,
    val subtitle: String,
    val dark: XijianColors,
    val light: XijianColors,
)

private fun palette(
    worldId: String,
    isDark: Boolean,
    background: Long,
    surface: Long,
    surfaceHigh: Long,
    surfaceHighest: Long,
    primary: Long,
    primarySoft: Long,
    secondary: Long,
    onBackground: Long,
    onBackgroundMuted: Long,
    onPrimary: Long,
    outline: Long,
    overlay: Long,
    danger: Long,
    success: Long,
    glow: Long,
    atmosphereTop: Long,
    atmosphereMid: Long,
    atmosphereBottom: Long,
    highlight: Long,
) = XijianColors(
    background = Color(background),
    surface = Color(surface),
    surfaceHigh = Color(surfaceHigh),
    surfaceHighest = Color(surfaceHighest),
    primary = Color(primary),
    primarySoft = Color(primarySoft),
    secondary = Color(secondary),
    onBackground = Color(onBackground),
    onBackgroundMuted = Color(onBackgroundMuted),
    onPrimary = Color(onPrimary),
    outline = Color(outline),
    overlay = Color(overlay),
    danger = Color(danger),
    success = Color(success),
    glow = Color(glow),
    atmosphereTop = Color(atmosphereTop),
    atmosphereMid = Color(atmosphereMid),
    atmosphereBottom = Color(atmosphereBottom),
    highlight = Color(highlight),
    isDark = isDark,
    worldId = worldId,
)

const val THEME_GROVE = "grove"
const val THEME_TIDE = "tide"

val ThemeCatalog: List<ThemeOption> = listOf(
    ThemeOption(
        id = THEME_GROVE,
        title = "森绿",
        subtitle = "晨光、薄雾与新叶",
        light = palette(
            worldId = THEME_GROVE,
            isDark = false,
            background = 0xFFF3F8EF,
            surface = 0xF5FBFDF8,
            surfaceHigh = 0xFFE4F0E3,
            surfaceHighest = 0xFFD2E4D2,
            primary = 0xFF3F7A55,
            primarySoft = 0xFFA8CFAF,
            secondary = 0xFFC4A35A,
            onBackground = 0xFF1E2E24,
            onBackgroundMuted = 0xFF5C7262,
            onPrimary = 0xFFF6FBF6,
            outline = 0x291E2E24,
            overlay = 0x99152618,
            danger = 0xFFB2594A,
            success = 0xFF3F7A55,
            glow = 0x66C9D96A,
            atmosphereTop = 0xFFF7FBF2,
            atmosphereMid = 0xFFE6F3E3,
            atmosphereBottom = 0xFFD0E6D3,
            highlight = 0xFFFFF6D4,
        ),
        dark = palette(
            worldId = THEME_GROVE,
            isDark = true,
            background = 0xFF1A2620,
            surface = 0xE624322B,
            surfaceHigh = 0xFF2E4137,
            surfaceHighest = 0xFF3B5246,
            primary = 0xFF9FCBAA,
            primarySoft = 0xFF5E8A6A,
            secondary = 0xFFE0C788,
            onBackground = 0xFFE8F3EB,
            onBackgroundMuted = 0xFF9BB3A3,
            onPrimary = 0xFF14201A,
            outline = 0x33E8F3EB,
            overlay = 0xCC0E1612,
            danger = 0xFFE09A8C,
            success = 0xFF9FCBAA,
            glow = 0x559FCBAA,
            atmosphereTop = 0xFF24352C,
            atmosphereMid = 0xFF1A2620,
            atmosphereBottom = 0xFF121C18,
            highlight = 0xFFE8D48A,
        ),
    ),
    ThemeOption(
        id = THEME_TIDE,
        title = "潮蓝",
        subtitle = "海水与流动的光",
        light = palette(
            worldId = THEME_TIDE,
            isDark = false,
            background = 0xFFEEF6FA,
            surface = 0xF5F7FCFE,
            surfaceHigh = 0xFFD8EEF5,
            surfaceHighest = 0xFFC3E0EC,
            primary = 0xFF2F7F9A,
            primarySoft = 0xFF8EC7D8,
            secondary = 0xFF5B9EAE,
            onBackground = 0xFF16303A,
            onBackgroundMuted = 0xFF4F6E78,
            onPrimary = 0xFFF4FBFD,
            outline = 0x2916303A,
            overlay = 0x99101F26,
            danger = 0xFFB2594A,
            success = 0xFF2F7F9A,
            glow = 0x667ED0E6,
            atmosphereTop = 0xFFEEF7FB,
            atmosphereMid = 0xFFD8EEF5,
            atmosphereBottom = 0xFFBFE3EF,
            highlight = 0xFFE8FBFF,
        ),
        dark = palette(
            worldId = THEME_TIDE,
            isDark = true,
            background = 0xFF0F1E26,
            surface = 0xE6172A34,
            surfaceHigh = 0xFF1F3844,
            surfaceHighest = 0xFF2A4A58,
            primary = 0xFF7EC9DE,
            primarySoft = 0xFF3D7A8E,
            secondary = 0xFF8EDED0,
            onBackground = 0xFFE8F4F8,
            onBackgroundMuted = 0xFF8AA8B4,
            onPrimary = 0xFF0C1A20,
            outline = 0x33E8F4F8,
            overlay = 0xCC081218,
            danger = 0xFFE09A8C,
            success = 0xFF7EC9DE,
            glow = 0x555AD0E8,
            atmosphereTop = 0xFF16303A,
            atmosphereMid = 0xFF0F1E26,
            atmosphereBottom = 0xFF0A151B,
            highlight = 0xFFB8F0FF,
        ),
    ),
)

fun migrateThemeId(id: String?): String = when (id) {
    THEME_GROVE, THEME_TIDE -> id
    "mist" -> THEME_TIDE
    else -> THEME_GROVE
}

fun resolveColors(themeId: String, dark: Boolean): XijianColors {
    val option = ThemeCatalog.find { it.id == migrateThemeId(themeId) } ?: ThemeCatalog.first()
    return if (dark) option.dark else option.light
}

val LocalXijianColors = staticCompositionLocalOf { ThemeCatalog.first().light }

val LocalXijianDark = staticCompositionLocalOf { false }

val LocalReduceMotion = staticCompositionLocalOf { false }

val LocalThemeId = staticCompositionLocalOf { THEME_GROVE }
