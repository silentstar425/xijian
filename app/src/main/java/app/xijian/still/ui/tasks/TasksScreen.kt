package app.xijian.still.ui.tasks

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import app.xijian.still.domain.TaskItem
import app.xijian.still.domain.TimeUtils
import app.xijian.still.ui.components.EmptyState
import app.xijian.still.ui.components.GlyphCheck
import app.xijian.still.ui.components.GlyphPlay
import app.xijian.still.ui.components.GlyphPlus
import app.xijian.still.ui.components.ScreenHeader
import app.xijian.still.ui.components.XijianCard
import app.xijian.still.ui.components.XijianChip
import app.xijian.still.ui.components.XijianDialog
import app.xijian.still.ui.components.XijianRadiusSmall
import app.xijian.still.ui.theme.rememberTabChromePadding
import app.xijian.still.ui.components.Pressable
import app.xijian.still.ui.theme.Nunito
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import app.xijian.still.ui.theme.XijianTheme

val TaskTags = listOf("工作", "学习", "生活", "创作", "健康", "其他")

@Composable
fun TasksScreen(
    tasks: List<TaskItem>,
    todayFocusMillis: Long,
    sessionActive: Boolean,
    onAdd: (title: String, tag: String, estimated: Int) -> Unit,
    onToggle: (TaskItem, Boolean) -> Unit,
    onDelete: (TaskItem) -> Unit,
    onStart: (TaskItem) -> Unit,
) {
    val colors = XijianTheme.colors
    val typography = XijianTheme.type
    var showAdd by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<TaskItem?>(null) }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        ScreenHeader(
            title = "今日",
            subtitle = "已专注 ${TimeUtils.formatDurationZh(todayFocusMillis)}",
            action = {
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(colors.primary)
                        .clickable { showAdd = true },
                    contentAlignment = Alignment.Center,
                ) { GlyphPlus(colors.onPrimary) }
            },
        )
        if (tasks.isEmpty()) {
            EmptyState(
                title = "还没有安排",
                body = "先写下此刻最想完成的一件事。它会安静地等你。",
                modifier = Modifier.weight(1f),
            )
        } else {
            LazyColumn(
                Modifier
                    .weight(1f)
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item { Spacer(Modifier.height(4.dp)) }
                items(tasks, key = { it.id }) { task ->
                    TaskCard(
                        task = task,
                        sessionActive = sessionActive,
                        onToggle = { onToggle(task, !task.isDone) },
                        onStart = { onStart(task) },
                        onLongPressDelete = { pendingDelete = task },
                    )
                }
                item { Spacer(Modifier.height(rememberTabChromePadding())) }
            }
        }
    }

    if (showAdd) {
        AddTaskDialog(onDismiss = { showAdd = false }, onConfirm = onAdd)
    }
    pendingDelete?.let { task ->
        XijianDialog(
            onDismiss = { pendingDelete = null },
            title = "要放下这件事吗？",
            body = "「${task.title}」会从今日列表中移除。",
            confirmLabel = "移除",
            cancelLabel = "留着",
            danger = true,
            onConfirm = { onDelete(task) },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TaskCard(
    task: TaskItem,
    sessionActive: Boolean,
    onToggle: () -> Unit,
    onStart: () -> Unit,
    onLongPressDelete: () -> Unit,
) {
    val colors = XijianTheme.colors
    val typography = XijianTheme.type
    Box(
        Modifier.combinedClickable(onClick = {}, onLongClick = onLongPressDelete),
    ) {
        XijianCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .border(1.dp, if (task.isDone) colors.primary else colors.outline, CircleShape)
                        .background(if (task.isDone) colors.primary else androidx.compose.ui.graphics.Color.Transparent)
                        .clickable(onClick = onToggle),
                    contentAlignment = Alignment.Center,
                ) {
                    if (task.isDone) GlyphCheck(colors.onPrimary)
                }
                Column(
                    Modifier
                        .weight(1f)
                        .padding(horizontal = 14.dp),
                ) {
                    Text(
                        text = task.title,
                        style = typography.bodyStrong,
                        color = if (task.isDone) colors.onBackgroundMuted else colors.onBackground,
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(task.tag, style = typography.caption, color = colors.primary)
                        Spacer(Modifier.size(10.dp))
                        SessionPips(task.estimatedSessions, task.completedSessions)
                        if (task.focusMillis >= 60_000L) {
                            Spacer(Modifier.size(10.dp))
                            Text(
                                TimeUtils.formatDurationShort(task.focusMillis),
                                style = typography.caption,
                                color = colors.onBackgroundMuted,
                            )
                        }
                    }
                }
                if (!task.isDone && !sessionActive) {
                    Box(
                        Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceHigh)
                            .clickable(onClick = onStart),
                        contentAlignment = Alignment.Center,
                    ) { GlyphPlay(colors.primary) }
                }
            }
        }
    }
}

@Composable
private fun SessionPips(estimated: Int, done: Int) {
    val colors = XijianTheme.colors
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        repeat(estimated.coerceIn(1, 8)) { i ->
            Box(
                Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(if (i < done) colors.primary else colors.surfaceHighest),
            )
        }
    }
}

@Composable
private fun AddTaskDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, Int) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var tag by remember { mutableStateOf(TaskTags.first()) }
    var estimated by remember { mutableIntStateOf(1) }
    var titleError by remember { mutableStateOf(false) }
    val colors = XijianTheme.colors
    XijianDialog(
        onDismiss = onDismiss,
        title = "写下这件事",
        confirmLabel = "放进今日",
        cancelLabel = "取消",
        closeOnConfirm = false,
        onConfirm = {
            if (title.isBlank()) {
                titleError = true
            } else {
                onConfirm(title.trim(), tag, estimated)
                onDismiss()
            }
        },
        extra = {
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(XijianRadiusSmall)
                    .background(colors.surfaceHigh)
                    .then(
                        if (titleError) Modifier.border(1.dp, colors.danger.copy(alpha = 0.55f), XijianRadiusSmall)
                        else Modifier,
                    )
                    .padding(16.dp),
            ) {
                if (title.isEmpty()) {
                    Text("一件就好，不必写得很长", style = XijianTheme.type.body, color = colors.onBackgroundMuted)
                }
                BasicTextField(
                    value = title,
                    onValueChange = {
                        if (it.length <= 40) {
                            title = it
                            if (it.isNotBlank()) titleError = false
                        }
                    },
                    textStyle = XijianTheme.type.body.copy(color = colors.onBackground),
                    cursorBrush = SolidColor(colors.primary),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (titleError) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "请先写下事项名称",
                    style = XijianTheme.type.caption,
                    color = colors.danger,
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                TaskTags.take(3).forEach { t ->
                    XijianChip(t, tag == t, { tag = t })
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TaskTags.drop(3).forEach { t ->
                    XijianChip(t, tag == t, { tag = t })
                }
            }
            Spacer(Modifier.height(14.dp))
            Text("时段数", style = XijianTheme.type.caption, color = colors.onBackgroundMuted)
            Spacer(Modifier.height(8.dp))
            SessionCountPicker(value = estimated, onChange = { estimated = it })
        },
    )
}

@Composable
private fun SessionCountPicker(
    value: Int,
    onChange: (Int) -> Unit,
    range: IntRange = 1..6,
) {
    val colors = XijianTheme.colors
    // Equal-width cells so a six-across row cannot squeeze "6" into a sliver.
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        range.forEach { n ->
            val selected = value == n
            Pressable(onClick = { onChange(n) }, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                        .clip(CircleShape)
                        .background(if (selected) colors.primary else colors.surfaceHigh),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "$n",
                        style = XijianTheme.type.label.copy(
                            fontFamily = Nunito,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = if (selected) colors.onPrimary else colors.onBackground,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
