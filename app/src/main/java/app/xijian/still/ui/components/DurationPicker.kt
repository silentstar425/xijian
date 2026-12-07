package app.xijian.still.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.xijian.still.domain.HapticKind
import app.xijian.still.domain.performHaptic
import app.xijian.still.ui.theme.XijianTheme
import kotlin.math.abs

private val WheelRange = 5..120
private val ItemHeight = 48.dp
private const val VisibleCount = 5

/**
 * A snapping vertical minute wheel, 5–120, one-minute steps.
 * Selected value sits in the middle; light tick haptics follow each snap.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MinuteWheel(
    value: Int,
    onValueChange: (Int) -> Unit,
    hapticEnabled: Boolean,
    modifier: Modifier = Modifier,
    itemHeight: Dp = ItemHeight,
    visibleCount: Int = VisibleCount,
) {
    val colors = XijianTheme.colors
    val typography = XijianTheme.type
    val context = LocalContext.current
    val values = remember { WheelRange.toList() }
    val rows = visibleCount.coerceIn(3, 7).let { if (it % 2 == 0) it + 1 else it }
    val min = WheelRange.first
    val initial = (value.coerceIn(WheelRange) - min).coerceIn(0, values.lastIndex)
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initial)
    val fling = rememberSnapFlingBehavior(lazyListState = listState)
    var lastTick by remember { mutableIntStateOf(value.coerceIn(WheelRange)) }

    // Presets and other external updates must land on the exact minute.
    // animateScrollToItem was cancelled mid-flight when the center-item
    // collector committed an intermediate value, so the wheel often stopped short.
    // Jump instantly; manual flick still uses SnapFlingBehavior below.
    LaunchedEffect(value) {
        val idx = (value.coerceIn(WheelRange) - min).coerceIn(0, values.lastIndex)
        if (listState.isScrollInProgress) return@LaunchedEffect
        if (listState.firstVisibleItemIndex != idx || listState.firstVisibleItemScrollOffset != 0) {
            listState.scrollToItem(idx)
        }
    }

    LaunchedEffect(listState) {
        snapshotFlow {
            val info = listState.layoutInfo
            val center = (info.viewportStartOffset + info.viewportEndOffset) / 2
            val nearest = info.visibleItemsInfo.minByOrNull { item ->
                abs((item.offset + item.size / 2) - center)
            }
            Triple(nearest?.index, listState.isScrollInProgress, listState.firstVisibleItemScrollOffset)
        }
            .collect { (idx, inProgress, _) ->
                val v = values.getOrNull(idx ?: return@collect) ?: return@collect
                if (v != lastTick) {
                    lastTick = v
                    if (hapticEnabled) performHaptic(context, HapticKind.LIGHT)
                }
                // Commit only once the flick has settled, so a mid-scroll
                // reading cannot cancel a programmatic jump or fight the snap.
                if (!inProgress && v != value) onValueChange(v)
            }
    }

    Box(
        modifier
            .fillMaxWidth()
            .height(itemHeight * rows),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(itemHeight)
                .clip(XijianRadiusSmall)
                .background(colors.surfaceHigh.copy(alpha = 0.72f)),
        )
        LazyColumn(
            state = listState,
            flingBehavior = fling,
            contentPadding = PaddingValues(vertical = itemHeight * (rows / 2)),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize(),
        ) {
            items(values.size, key = { values[it] }) { i ->
                val m = values[i]
                val selected = m == lastTick
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(itemHeight),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "$m",
                        style = if (selected) typography.timer.copy(fontSize = (itemHeight.value * 0.83f).sp)
                        else typography.title.copy(fontSize = (itemHeight.value * 0.42f).sp),
                        color = if (selected) colors.onBackground else colors.onBackgroundMuted.copy(alpha = 0.38f),
                    )
                }
            }
        }
        Text(
            "分钟",
            style = typography.caption,
            color = colors.onBackgroundMuted,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 36.dp),
        )
        // edge fades
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(itemHeight * 1.4f)
                .background(
                    Brush.verticalGradient(
                        listOf(colors.background, colors.background.copy(alpha = 0f)),
                    ),
                ),
        )
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(itemHeight * 1.4f)
                .background(
                    Brush.verticalGradient(
                        listOf(colors.background.copy(alpha = 0f), colors.background),
                    ),
                ),
        )
    }
}

