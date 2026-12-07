package app.xijian.still.ui.timer

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.xijian.still.domain.FocusMode
import app.xijian.still.domain.HapticKind
import app.xijian.still.domain.RunStatus
import app.xijian.still.domain.TimerUiState
import app.xijian.still.domain.performHaptic
import app.xijian.still.ui.components.GlyphGear
import app.xijian.still.ui.components.MinuteWheel
import app.xijian.still.ui.components.QuietTextAction
import app.xijian.still.ui.components.TimerMinimal
import app.xijian.still.ui.components.TimerRing
import app.xijian.still.ui.components.XijianChip
import app.xijian.still.ui.components.XijianDialog
import app.xijian.still.ui.components.XijianPrimaryButton
import app.xijian.still.ui.components.XijianSecondaryButton
import app.xijian.still.ui.components.XijianSheet
import app.xijian.still.ui.theme.XijianTheme
import app.xijian.still.ui.theme.rememberHeightAdapt

@Composable
fun TimerScreen(
    state: TimerUiState,
    timerStyle: String,
    customMinutes: Int,
    presets: List<Int>,
    ambientOn: Boolean,
    greeting: String,
    dateLabel: String,
    hapticEnabled: Boolean,
    onOpenSettings: () -> Unit,
    onOpenAmbient: () -> Unit,
    onMode: (FocusMode) -> Unit,
    onIntention: (String) -> Unit,
    onCustomMinutes: (Int) -> Unit,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onAbandon: () -> Unit,
    onExtend: (Int) -> Unit,
    onFinishCountUp: () -> Unit,
    onSettleCompleted: () -> Unit,
) {
    val colors = XijianTheme.colors
    val typography = XijianTheme.type
    val context = LocalContext.current
    var showAbandon by remember { mutableStateOf(false) }
    var showExtend by remember { mutableStateOf(false) }
    var showPresets by remember { mutableStateOf(false) }
    var showIntention by remember { mutableStateOf(false) }
    val active = state.isActive
    val idle = state.status == RunStatus.IDLE
    val completed = state.status == RunStatus.COMPLETED
    val showWheel = idle && !completed && state.mode != FocusMode.COUNT_UP
    val intentionText = state.intention.ifBlank { state.taskTitle.orEmpty() }
    val extraFooter = when {
        completed -> 0.dp
        state.status == RunStatus.RUNNING || state.status == RunStatus.PAUSED -> 66.dp
        else -> 0.dp
    }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .windowInsetsPadding(
                WindowInsets.statusBars
                    .union(WindowInsets.displayCutout)
                    .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
            ),
    ) {
        val adapt = rememberHeightAdapt(maxHeight, extraFooter)
        Column(Modifier.fillMaxSize()) {
            val scroll = rememberScrollState()
            Column(
                Modifier
                    .weight(1f, fill = true)
                    .fillMaxWidth()
                    .then(
                        if (adapt.needsScroll) Modifier.verticalScroll(scroll)
                        else Modifier,
                    ),
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = adapt.headerPaddingV),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(greeting, style = typography.title, color = colors.onBackground)
                        Spacer(Modifier.height(2.dp))
                        Text(dateLabel, style = typography.caption, color = colors.onBackgroundMuted)
                    }
                    Box(
                        Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceHigh)
                            .clickable(onClick = onOpenSettings),
                        contentAlignment = Alignment.Center,
                    ) {
                        GlyphGear(colors.onBackground)
                    }
                }

                if (!active && !completed) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = adapt.modePaddingV),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        XijianChip("倒计时", state.mode != FocusMode.COUNT_UP, { onMode(FocusMode.CUSTOM) })
                        XijianChip("正计时", state.mode == FocusMode.COUNT_UP, { onMode(FocusMode.COUNT_UP) })
                    }
                }

                if (!adapt.needsScroll) Spacer(Modifier.weight(1f))

                if (showWheel) {
                    MinuteWheel(
                        value = customMinutes.coerceIn(5, 120),
                        onValueChange = onCustomMinutes,
                        hapticEnabled = hapticEnabled,
                        itemHeight = adapt.wheelItemHeight,
                        visibleCount = adapt.wheelVisible,
                    )
                }

                if (!showWheel) {
                    if (active && intentionText.isNotBlank()) {
                        Text(
                            text = intentionText,
                            style = typography.titleSmall,
                            color = colors.onBackground,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 32.dp, vertical = adapt.sectionGap / 2),
                        )
                    }
                    AnimatedContent(
                        targetState = timerStyle,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "style",
                    ) { style ->
                        if (style == "minimal") {
                            TimerMinimal(state, Modifier.padding(horizontal = 32.dp, vertical = adapt.sectionGap))
                        } else {
                            TimerRing(
                                state,
                                Modifier,
                                ringSize = adapt.ringSize,
                                stroke = adapt.ringStroke,
                            )
                        }
                    }
                }

                if (!adapt.needsScroll) Spacer(Modifier.weight(1f))

                if (idle && !completed) {
                    QuietIdleActions(
                        showPresets = showWheel,
                        intention = intentionText,
                        onOpenPresets = { showPresets = true },
                        onOpenIntention = { showIntention = true },
                    )
                }
            }

            Column(Modifier.padding(horizontal = 28.dp)) {
                Spacer(Modifier.height(adapt.footerGap))
                when {
                    completed -> {
                        XijianPrimaryButton("回到息间", onSettleCompleted)
                    }
                    state.status == RunStatus.RUNNING && state.isCountUp -> {
                        XijianPrimaryButton("完成这段", onFinishCountUp)
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(Modifier.weight(1f)) { XijianSecondaryButton("暂停", onPause) }
                            Box(Modifier.weight(1f)) { XijianSecondaryButton("放弃", { showAbandon = true }, danger = true) }
                        }
                    }
                    state.status == RunStatus.RUNNING -> {
                        XijianPrimaryButton("暂停", onPause)
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(Modifier.weight(1f)) { XijianSecondaryButton("再延一会儿", { showExtend = true }) }
                            Box(Modifier.weight(1f)) { XijianSecondaryButton("放弃", { showAbandon = true }, danger = true) }
                        }
                    }
                    state.status == RunStatus.PAUSED -> {
                        XijianPrimaryButton("继续", onResume)
                        Spacer(Modifier.height(10.dp))
                        XijianSecondaryButton("放弃这次", { showAbandon = true }, danger = true)
                    }
                    else -> {
                        val label = if (state.mode == FocusMode.COUNT_UP) "开始正计时" else "开始专注"
                        XijianPrimaryButton(label, onStart)
                    }
                }
                Spacer(Modifier.height(adapt.footerGap))
                AmbientPill(on = ambientOn, onClick = onOpenAmbient)
            }
            Spacer(Modifier.height(adapt.tabReserve))
        }
    }

    if (showPresets) {
        PresetSheet(
            presets = presets,
            selected = customMinutes,
            onPick = { m ->
                if (hapticEnabled) performHaptic(context, HapticKind.LIGHT)
                onCustomMinutes(m)
                showPresets = false
            },
            onDismiss = { showPresets = false },
        )
    }
    if (showIntention) {
        IntentionSheet(
            initial = state.intention,
            placeholder = if (state.taskTitle != null) "来自事项 · ${state.taskTitle}" else "此刻想专注于…",
            onConfirm = { onIntention(it) },
            onDismiss = { showIntention = false },
        )
    }
    if (showAbandon) {
        XijianDialog(
            onDismiss = { showAbandon = false },
            title = "要结束这段时间吗？",
            body = "已经走过的片刻仍会被轻轻记下。下一次，随时可以再回来。",
            confirmLabel = "结束并记下",
            cancelLabel = "再待一会儿",
            danger = true,
            onConfirm = onAbandon,
        )
    }
    if (showExtend) {
        XijianDialog(
            onDismiss = { showExtend = false },
            title = "再延一会儿",
            body = "给这段专注多一点点余量。",
            confirmLabel = "延长 5 分钟",
            cancelLabel = "不用了",
            onConfirm = { onExtend(5) },
            extra = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(3, 10).forEach { m ->
                        XijianChip("+${m}分钟", false, {
                            onExtend(m)
                            showExtend = false
                        })
                    }
                }
            },
        )
    }
}

@Composable
private fun QuietIdleActions(
    showPresets: Boolean,
    intention: String,
    onOpenPresets: () -> Unit,
    onOpenIntention: () -> Unit,
) {
    val hasIntention = intention.isNotBlank()
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showPresets) {
            QuietTextAction("预设时长", onClick = onOpenPresets)
        }
        if (showPresets && hasIntention) {
            Text(
                "·",
                style = XijianTheme.type.label,
                color = XijianTheme.colors.onBackgroundMuted,
                modifier = Modifier.padding(horizontal = 2.dp),
            )
        }
        QuietTextAction(
            text = if (hasIntention) intention else "添加目标",
            onClick = onOpenIntention,
            emphasized = hasIntention,
            modifier = if (hasIntention) Modifier.widthIn(max = 220.dp) else Modifier,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PresetSheet(
    presets: List<Int>,
    selected: Int,
    onPick: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    XijianSheet(
        onDismiss = onDismiss,
        title = "预设时长",
        subtitle = null,
        confirmLabel = null,
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            presets.filter { it in 5..120 }.forEach { m ->
                XijianChip("${m}分钟", selected == m, { onPick(m) })
            }
        }
    }
}

@Composable
private fun IntentionSheet(
    initial: String,
    placeholder: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var draft by remember { mutableStateOf(initial) }
    XijianSheet(
        onDismiss = onDismiss,
        title = "专注目标",
        subtitle = "可留空，只是轻轻记一笔。",
        confirmLabel = "完成",
        onConfirm = { onConfirm(draft.trim()) },
    ) {
        IntentionField(value = draft, placeholder = placeholder, onChange = { draft = it })
        if (draft.isNotBlank()) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                QuietTextAction("清除") { draft = "" }
            }
        }
    }
}

@Composable
private fun IntentionField(value: String, placeholder: String, onChange: (String) -> Unit) {
    val colors = XijianTheme.colors
    val typography = XijianTheme.type
    Box(
        Modifier
            .fillMaxWidth()
            .clip(app.xijian.still.ui.components.XijianRadiusSmall)
            .background(colors.surfaceHigh)
            .padding(horizontal = 18.dp, vertical = 14.dp),
    ) {
        if (value.isBlank()) {
            Text(placeholder, style = typography.body, color = colors.onBackgroundMuted)
        }
        BasicTextField(
            value = value,
            onValueChange = onChange,
            textStyle = typography.body.copy(color = colors.onBackground),
            cursorBrush = SolidColor(colors.primary),
            modifier = Modifier.fillMaxWidth(),
            maxLines = 3,
        )
    }
}

@Composable
private fun AmbientPill(on: Boolean, onClick: () -> Unit) {
    val colors = XijianTheme.colors
    val typography = XijianTheme.type
    Row(
        Modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(colors.surfaceHigh)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Text(
            if (on) "环境音已开" else "环境音",
            style = typography.bodyStrong,
            color = if (on) colors.primary else colors.onBackground,
        )
    }
}
