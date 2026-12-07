package app.xijian.still.ui.ambient

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import app.xijian.still.domain.AmbientCatalog
import app.xijian.still.domain.AmbientCategory
import app.xijian.still.ui.components.GlyphClose
import app.xijian.still.ui.components.XijianChip
import app.xijian.still.ui.components.XijianRadiusSmall
import app.xijian.still.ui.theme.XijianTheme

@Composable
fun AmbientScreen(
    volumes: Map<String, Float>,
    picks: Map<String, String>,
    playing: Boolean,
    sessionActive: Boolean,
    onBack: () -> Unit,
    onVolume: (String, Float) -> Unit,
    onPick: (String) -> Unit,
    onPreview: () -> Unit,
    onStop: () -> Unit,
) {
    val colors = XijianTheme.colors
    val typography = XijianTheme.type
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(bottom = 24.dp),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceHigh)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) { GlyphClose(colors.onBackground) }
            Spacer(Modifier.size(12.dp))
            Column(Modifier.weight(1f)) {
                Text("环境音", style = typography.title, color = colors.onBackground)
                Text("按类别挑选，也可多层叠加。全部在本地。", style = typography.caption, color = colors.onBackgroundMuted)
            }
        }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
        ) {
            AmbientCatalog.categories.forEach { category ->
                CategoryCard(
                    category = category,
                    volumes = volumes,
                    picks = picks,
                    onVolume = onVolume,
                    onPick = onPick,
                )
                Spacer(Modifier.height(12.dp))
            }
            Spacer(Modifier.height(8.dp))
            Text(
                if (sessionActive) "专注进行时，选中的声音会一直陪着你，循环时会把首尾轻轻接上。"
                else if (playing) "正在试听。开始专注后，这些声音会一起留下。"
                else "先选一条，再拉动音量即可试听。不同类别可以叠在一起，比如细雨配柔棕。",
                style = typography.caption,
                color = colors.onBackgroundMuted,
            )
            if (!sessionActive && volumes.values.any { it > 0.01f }) {
                Spacer(Modifier.height(12.dp))
                Text(
                    if (playing) "停止试听" else "试听",
                    style = typography.bodyStrong,
                    color = colors.primary,
                    modifier = Modifier.clickable { if (playing) onStop() else onPreview() },
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryCard(
    category: AmbientCategory,
    volumes: Map<String, Float>,
    picks: Map<String, String>,
    onVolume: (String, Float) -> Unit,
    onPick: (String) -> Unit,
) {
    val colors = XijianTheme.colors
    val typography = XijianTheme.type
    val selected = AmbientCatalog.selectedTrackId(volumes, picks, category)
    val vol = AmbientCatalog.categoryVolume(volumes, category)
    val on = vol > 0.01f
    Column(
        Modifier
            .fillMaxWidth()
            .clip(XijianRadiusSmall)
            .background(if (on) colors.surfaceHigh else colors.surface)
            .border(1.dp, if (on) colors.primary.copy(alpha = 0.45f) else colors.outline, XijianRadiusSmall)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(category.title, style = typography.bodyStrong, color = colors.onBackground, modifier = Modifier.weight(1f))
            Text(
                if (!on) "关" else "${(vol * 100).toInt()}%",
                style = typography.caption,
                color = colors.onBackgroundMuted,
            )
        }
        val current = category.tracks.find { it.id == selected }
        if (current != null) {
            Text(
                if (on) "正在使用 · ${current.title}" else current.title,
                style = typography.caption,
                color = if (on) colors.primary else colors.onBackgroundMuted,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        Slider(
            value = vol,
            onValueChange = { onVolume(selected, it) },
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(
                thumbColor = colors.primary,
                activeTrackColor = colors.primary,
                inactiveTrackColor = colors.surfaceHighest,
            ),
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            category.tracks.forEach { track ->
                XijianChip(
                    text = track.title,
                    selected = track.id == selected,
                    onClick = { onPick(track.id) },
                )
            }
        }
    }
}
