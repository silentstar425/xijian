package app.xijian.still.ui.session

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.xijian.still.domain.Achievements
import app.xijian.still.domain.CompletedSession
import app.xijian.still.domain.TimeUtils
import app.xijian.still.ui.components.BreathMarkCrescent
import app.xijian.still.ui.components.QuietTextAction
import app.xijian.still.ui.components.XijianPrimaryButton
import app.xijian.still.ui.components.XijianRadiusSmall
import app.xijian.still.ui.components.XijianSecondaryButton
import app.xijian.still.ui.components.XijianSheet
import app.xijian.still.ui.theme.LocalReduceMotion
import app.xijian.still.ui.theme.XijianTheme

@Composable
fun SessionEndScreen(
    session: CompletedSession,
    onSaveNote: (String) -> Unit,
    onPrimary: () -> Unit,
    onSecondary: () -> Unit,
    primaryLabel: String,
    secondaryLabel: String?,
) {
    val colors = XijianTheme.colors
    val typography = XijianTheme.type
    val reduce = LocalReduceMotion.current
    var note by remember { mutableStateOf("") }
    var showNote by remember { mutableStateOf(false) }
    val enter = remember { Animatable(if (reduce) 1f else 0f) }
    LaunchedEffect(reduce) {
        if (!reduce && enter.value < 1f) {
            enter.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = 180f))
        }
    }

    fun leave(action: () -> Unit) {
        if (note.isNotBlank()) onSaveNote(note.trim())
        action()
    }

    // The note sheet is a Dialog and consumes back itself. This only leaves the results.
    BackHandler(enabled = !showNote) { leave(onPrimary) }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 28.dp, vertical = 16.dp),
    ) {
        val compact = maxHeight < 640.dp
        val topGap = if (compact) 16.dp else 36.dp
        val afterMark = if (compact) 16.dp else 28.dp
        val mark = if (compact) 56.dp else 72.dp
        Column(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = enter.value
                    val s = 0.92f + 0.08f * enter.value
                    scaleX = s
                    scaleY = s
                    translationY = (1f - enter.value) * 36f
                },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
        Spacer(Modifier.height(topGap))
        BreathMarkCrescent(mark, colors.primary)
        Spacer(Modifier.height(afterMark))
        Text(
            if (session.completed) "这段时间，你收获得很好。" else "已经走过的，都算数。",
            style = typography.display,
            color = colors.onBackground,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            TimeUtils.formatDurationZh(session.durationMillis),
            style = typography.title,
            color = colors.primary,
        )
        if (session.intention.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(session.intention, style = typography.body, color = colors.onBackgroundMuted, textAlign = TextAlign.Center)
        }
        if (session.unlockedKeys.isNotEmpty()) {
            Spacer(Modifier.height(18.dp))
            val names = session.unlockedKeys.mapNotNull { k -> Achievements.all.find { it.key == k }?.title }
            if (names.isNotEmpty()) {
                Text("点亮印记  ·  " + names.joinToString("、"), style = typography.caption, color = colors.primary)
            }
        }
        Spacer(Modifier.weight(1f))
        QuietTextAction(
            text = if (note.isBlank()) "写下备注" else note.trim(),
            onClick = { showNote = true },
            emphasized = note.isNotBlank(),
            modifier = Modifier.widthIn(max = 280.dp),
        )
        Spacer(Modifier.height(16.dp))
        XijianPrimaryButton(
            primaryLabel,
            onClick = { leave(onPrimary) },
        )
        if (secondaryLabel != null) {
            Spacer(Modifier.height(10.dp))
            XijianSecondaryButton(
                secondaryLabel,
                onClick = { leave(onSecondary) },
            )
        }
        Spacer(Modifier.height(12.dp))
        }
    }

    if (showNote) {
        NoteSheet(
            initial = note,
            onConfirm = { text ->
                note = text
                if (text.isNotBlank()) onSaveNote(text) else onSaveNote("")
            },
            onDismiss = { showNote = false },
        )
    }
}

@Composable
private fun NoteSheet(
    initial: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var draft by remember { mutableStateOf(initial) }
    val typography = XijianTheme.type
    val colors = XijianTheme.colors
    XijianSheet(
        onDismiss = onDismiss,
        title = "写下备注",
        subtitle = "留下一句给这段时间，可选。",
        confirmLabel = "完成",
        onConfirm = { onConfirm(draft.trim()) },
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .clip(XijianRadiusSmall)
                .background(colors.surfaceHigh)
                .padding(16.dp)
                .height(96.dp),
        ) {
            if (draft.isBlank()) {
                Text("想写下的句子…", style = typography.body, color = colors.onBackgroundMuted)
            }
            BasicTextField(
                value = draft,
                onValueChange = { if (it.length <= 140) draft = it },
                textStyle = typography.body.copy(color = colors.onBackground),
                cursorBrush = SolidColor(colors.primary),
                modifier = Modifier.fillMaxSize(),
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "${draft.length} / 140",
            style = typography.caption,
            color = colors.onBackgroundMuted,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.End,
        )
        if (draft.isNotBlank()) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                QuietTextAction("清除") { draft = "" }
            }
        }
    }
}
