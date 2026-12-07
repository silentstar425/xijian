package app.xijian.still.ui.insights

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.xijian.still.domain.AchievementDef
import app.xijian.still.domain.Achievements
import app.xijian.still.domain.InsightSnapshot
import app.xijian.still.domain.TimeUtils
import app.xijian.still.ui.components.EmptyState
import app.xijian.still.ui.components.GoalRing
import app.xijian.still.ui.components.Heatmap
import app.xijian.still.ui.components.ScreenHeader
import app.xijian.still.ui.components.WeekBars
import app.xijian.still.ui.components.XijianCard
import app.xijian.still.ui.components.XijianChip
import app.xijian.still.ui.theme.tabChromePadding
import app.xijian.still.ui.theme.XijianTheme

@Composable
fun InsightsScreen(
    insights: InsightSnapshot,
    unlocked: Set<String>,
) {
    val colors = XijianTheme.colors
    val typography = XijianTheme.type
    var range by remember { mutableStateOf("today") }
    val millis = when (range) {
        "week" -> insights.weekMillis
        "month" -> insights.monthMillis
        else -> insights.todayMillis
    }
    val caption = when (range) {
        "week" -> "本周"
        "month" -> "本月"
        else -> "今日"
    }
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .tabChromePadding(),
    ) {
        ScreenHeader(title = "回顾", subtitle = if (insights.streak > 0) "已连续 ${insights.streak} 天" else "从今天开始，也很好")
        Row(
            Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            XijianChip("今日", range == "today", { range = "today" })
            XijianChip("本周", range == "week", { range = "week" })
            XijianChip("本月", range == "month", { range = "month" })
        }
        if (insights.totalMillis <= 0L && insights.recent.isEmpty()) {
            EmptyState(
                title = "还没有记录",
                body = "完成第一次专注后，这里会点亮第一格。不必急。",
            )
        } else {
            Column(Modifier.padding(horizontal = 24.dp)) {
                Text(caption, style = typography.caption, color = colors.onBackgroundMuted)
                Spacer(Modifier.height(4.dp))
                Text(TimeUtils.formatDurationZh(millis), style = typography.display, color = colors.onBackground)
                Spacer(Modifier.height(20.dp))
                val goalProgress = if (insights.todayGoalMillis <= 0L) 0f
                else (insights.todayMillis.toFloat() / insights.todayGoalMillis).coerceIn(0f, 1f)
                GoalRing(
                    progress = goalProgress,
                    label = if (goalProgress >= 1f) "今日目标已达成" else "今日目标",
                    caption = "${TimeUtils.formatDurationShort(insights.todayMillis)} / ${TimeUtils.formatDurationShort(insights.todayGoalMillis)}",
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = if (insights.bestStreak > 0) "最长连续 ${insights.bestStreak} 天" else "连续记录会在这里慢慢长出来",
                    style = typography.caption,
                    color = colors.onBackgroundMuted,
                )
                Spacer(Modifier.height(28.dp))
                Text("本周节奏", style = typography.label, color = colors.onBackgroundMuted)
                Spacer(Modifier.height(12.dp))
                WeekBars(insights.weekDaily, insights.todayGoalMillis)
                Spacer(Modifier.height(28.dp))
                Heatmap(insights.heatmap)
                Spacer(Modifier.height(28.dp))
                Text("印记", style = typography.label, color = colors.onBackgroundMuted)
                Spacer(Modifier.height(12.dp))
                Achievements.all.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        row.forEach { def ->
                            AchievementChip(def, def.key in unlocked, Modifier.weight(1f))
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(10.dp))
                }
                Spacer(Modifier.height(12.dp))
                Text("最近的时段", style = typography.label, color = colors.onBackgroundMuted)
                Spacer(Modifier.height(12.dp))
                insights.recent.take(12).forEach { rec ->
                    XijianCard(Modifier.padding(bottom = 10.dp)) {
                        Row(Modifier.fillMaxWidth()) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    rec.phase.label + if (rec.completed) "" else " · 未完成",
                                    style = typography.bodyStrong,
                                    color = colors.onBackground,
                                )
                                val note = rec.intention ?: rec.note
                                val sub = buildString {
                                    append(TimeUtils.clockOf(rec.startedAt))
                                    append("  ·  ")
                                    append(TimeUtils.formatDurationShort(rec.durationMillis))
                                    if (!note.isNullOrBlank()) {
                                        append("  ·  ")
                                        append(note)
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(sub, style = typography.caption, color = colors.onBackgroundMuted)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AchievementChip(def: AchievementDef, unlocked: Boolean, modifier: Modifier = Modifier) {
    val colors = XijianTheme.colors
    XijianCard(modifier.fillMaxWidth()) {
        Text(
            def.title,
            style = XijianTheme.type.titleSmall,
            color = if (unlocked) colors.primary else colors.onBackgroundMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            def.subtitle,
            style = XijianTheme.type.caption,
            color = colors.onBackgroundMuted,
            modifier = Modifier.fillMaxWidth(),
        )
        if (unlocked) {
            Spacer(Modifier.height(8.dp))
            Text("已点亮", style = XijianTheme.type.caption, color = colors.primary)
        }
    }
}

