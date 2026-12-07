package app.xijian.still.ui.theme

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class HeightBand { Compact, Regular, Tall }

/**
 * Height-adaptive metrics for 息间, derived from the available column height
 * (typically the screen below the status / cutout inset).
 *
 * Compact / regular / tall bands scale the wheel and ring and tighten padding.
 * The start CTA and tab bar stay in a sticky footer. Scroll is only enabled
 * when even the compact layout cannot fit.
 */
data class HeightAdapt(
    val band: HeightBand,
    val tabReserve: Dp,
    val headerPaddingV: Dp,
    val modePaddingV: Dp,
    val sectionGap: Dp,
    val footerGap: Dp,
    val wheelItemHeight: Dp,
    val wheelVisible: Int,
    val ringSize: Dp,
    val ringStroke: Dp,
    val needsScroll: Boolean,
) {
    val wheelHeight: Dp get() = wheelItemHeight * wheelVisible
}

@Composable
fun rememberTabChromePadding(): Dp {
    val nav = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    // Tab pill (~52) + 14.dp inset below it in MainShell + a comfortable gap above.
    return nav + 14.dp + 52.dp + 20.dp
}

@Composable
fun Modifier.tabChromePadding(): Modifier {
    val pad = rememberTabChromePadding()
    return this.then(Modifier.padding(bottom = pad))
}

@Composable
fun rememberHeightAdapt(availableHeight: Dp, footerExtra: Dp = 0.dp): HeightAdapt {
    val nav = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    return remember(availableHeight, nav, footerExtra) {
        computeHeightAdapt(availableHeight, nav, footerExtra)
    }
}

fun computeHeightAdapt(availableHeight: Dp, navBottom: Dp, footerExtra: Dp = 0.dp): HeightAdapt {
    // MainShell: navigationBars + 14.dp under the pill + ~52.dp pill height.
    val tabChrome = navBottom + 14.dp + 52.dp
    // Probe the band with a compact-sized air gap so short screens stay compact.
    val probeGap = 16.dp
    // Primary CTA 56 + gaps + ambient ~48, plus extra rows (pause/abandon) when running.
    val footer = 124.dp + footerExtra
    val heroBudget = (availableHeight - tabChrome - probeGap - footer).coerceAtLeast(0.dp)
    val band = when {
        heroBudget < 400.dp -> HeightBand.Compact
        heroBudget < 500.dp -> HeightBand.Regular
        else -> HeightBand.Tall
    }
    // Gap between the sticky footer (CTA / ambient) and the tab bar.
    val tabGap = when (band) {
        HeightBand.Compact -> 16.dp
        HeightBand.Regular -> 24.dp
        HeightBand.Tall -> 28.dp
    }
    val tabReserve = tabChrome + tabGap
    val headerChrome = when (band) {
        HeightBand.Compact -> 56.dp + 40.dp + 40.dp
        HeightBand.Regular -> 64.dp + 48.dp + 44.dp
        HeightBand.Tall -> 72.dp + 56.dp + 48.dp
    }
    val gaps = when (band) {
        HeightBand.Compact -> 8.dp
        HeightBand.Regular -> 12.dp
        HeightBand.Tall -> 16.dp
    }
    // Use the real tabReserve (band-sized gap), not the compact probe, for sizing.
    val forHero = (availableHeight - tabReserve - footer - headerChrome - gaps).coerceAtLeast(160.dp)
    val wheelVisible = if (band == HeightBand.Compact) 3 else 5
    val wheelItem = when (band) {
        HeightBand.Compact -> (forHero / wheelVisible).coerceIn(36.dp, 44.dp)
        HeightBand.Regular -> (forHero / wheelVisible).coerceIn(40.dp, 46.dp)
        HeightBand.Tall -> 48.dp
    }
    val ringSize = forHero.coerceIn(188.dp, 308.dp)
    val ringStroke = if (ringSize < 220.dp) 7.dp else 9.dp
    val minPacked = headerChrome + 160.dp + gaps + footer + tabReserve
    return HeightAdapt(
        band = band,
        tabReserve = tabReserve,
        headerPaddingV = when (band) {
            HeightBand.Compact -> 8.dp
            HeightBand.Regular -> 10.dp
            HeightBand.Tall -> 12.dp
        },
        modePaddingV = when (band) {
            HeightBand.Compact -> 4.dp
            HeightBand.Regular -> 6.dp
            HeightBand.Tall -> 8.dp
        },
        sectionGap = gaps,
        footerGap = if (band == HeightBand.Compact) 10.dp else 12.dp,
        wheelItemHeight = wheelItem,
        wheelVisible = wheelVisible,
        ringSize = ringSize,
        ringStroke = ringStroke,
        needsScroll = availableHeight < minPacked,
    )
}
