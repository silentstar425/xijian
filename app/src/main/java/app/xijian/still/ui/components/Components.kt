package app.xijian.still.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.xijian.still.ui.theme.XijianTheme

val XijianRadius = RoundedCornerShape(32.dp)
val XijianRadiusSmall = RoundedCornerShape(22.dp)

@Composable
fun Pressable(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    role: Role = Role.Button,
    content: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val reduce = app.xijian.still.ui.theme.LocalReduceMotion.current
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = if (reduce) tween(80) else spring(dampingRatio = 0.48f, stiffness = 380f),
        label = "press",
    )
    Box(
        modifier = modifier
            .scale(scale)
            .clip(XijianRadius)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = role,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
fun XijianPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = XijianTheme.colors
    Pressable(onClick = onClick, modifier = modifier, enabled = enabled) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .background(if (enabled) colors.primary else colors.surfaceHigh, XijianRadius)
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = text,
                style = XijianTheme.type.bodyStrong,
                color = if (enabled) colors.onPrimary else colors.onBackgroundMuted,
            )
        }
    }
}

@Composable
fun XijianSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    danger: Boolean = false,
) {
    val colors = XijianTheme.colors
    val stroke = if (danger) colors.danger.copy(alpha = 0.5f) else colors.outline
    val fg = if (danger) colors.danger else colors.onBackground
    Pressable(onClick = onClick, modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .border(1.dp, stroke, XijianRadius)
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = text, style = XijianTheme.type.bodyStrong, color = fg)
        }
    }
}

@Composable
fun XijianTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = XijianTheme.colors.onBackgroundMuted,
) {
    Pressable(onClick = onClick, modifier = modifier) {
        Text(
            text = text,
            style = XijianTheme.type.body,
            color = color,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        )
    }
}

@Composable
fun XijianChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = XijianTheme.colors
    Pressable(onClick = onClick) {
        Box(
            modifier = Modifier
                .height(40.dp)
                .background(
                    if (selected) colors.primary else colors.surfaceHigh,
                    CircleShape,
                )
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = text,
                style = XijianTheme.type.label,
                color = if (selected) colors.onPrimary else colors.onBackgroundMuted,
            )
        }
    }
}

@Composable
fun XijianCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val colors = XijianTheme.colors
    val boxMod = modifier
        .clip(XijianRadiusSmall)
        .background(colors.surface)
        .border(1.dp, colors.outline, XijianRadiusSmall)
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
        .padding(20.dp)
    Column(boxMod) { content() }
}

@Composable
fun XijianDialog(
    onDismiss: () -> Unit,
    title: String,
    body: String? = null,
    confirmLabel: String,
    cancelLabel: String? = "取消",
    danger: Boolean = false,
    closeOnConfirm: Boolean = true,
    onConfirm: () -> Unit,
    extra: @Composable (() -> Unit)? = null,
) {
    val colors = XijianTheme.colors
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 28.dp)
                .widthIn(max = 400.dp)
                .fillMaxWidth()
                .clip(XijianRadius)
                .background(colors.surface)
                .border(1.dp, colors.outline, XijianRadius)
                .padding(28.dp),
        ) {
            Text(title, style = XijianTheme.type.title, color = colors.onBackground)
            if (!body.isNullOrBlank()) {
                Spacer(Modifier.height(12.dp))
                Text(body, style = XijianTheme.type.body, color = colors.onBackgroundMuted)
            }
            if (extra != null) {
                Spacer(Modifier.height(16.dp))
                extra()
            }
            Spacer(Modifier.height(24.dp))
            XijianPrimaryButton(
                text = confirmLabel,
                onClick = {
                    onConfirm()
                    if (closeOnConfirm) onDismiss()
                },
            )
            if (cancelLabel != null) {
                Spacer(Modifier.height(10.dp))
                XijianSecondaryButton(
                    text = cancelLabel,
                    onClick = onDismiss,
                    danger = danger,
                )
            }
        }
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = XijianTheme.type.label,
        color = XijianTheme.colors.onBackgroundMuted,
        modifier = modifier.padding(bottom = 8.dp),
    )
}

@Composable
fun SettingsRow(
    title: String,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    trailing: @Composable (RowScope.() -> Unit)? = null,
) {
    val colors = XijianTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(XijianRadiusSmall)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = 14.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = XijianTheme.type.bodyStrong, color = colors.onBackground)
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(subtitle, style = XijianTheme.type.caption, color = colors.onBackgroundMuted)
            }
        }
        if (trailing != null) trailing()
    }
}

@Composable
fun XijianToggle(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val colors = XijianTheme.colors
    val fraction by animateFloatAsState(if (checked) 1f else 0f, label = "toggle")
    Box(
        modifier = Modifier
            .size(width = 48.dp, height = 28.dp)
            .clip(CircleShape)
            .background(if (checked) colors.primary else colors.surfaceHighest)
            .clickable { onCheckedChange(!checked) }
            .padding(3.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            Modifier
                .padding(start = (20.dp * fraction))
                .size(22.dp)
                .clip(CircleShape)
                .background(if (checked) colors.onPrimary else colors.onBackgroundMuted),
        )
    }
}

@Composable
fun Hairline(modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(XijianTheme.colors.outline),
    )
}

@Composable
fun EmptyState(title: String, body: String, modifier: Modifier = Modifier) {
    val colors = XijianTheme.colors
    val reduce = app.xijian.still.ui.theme.LocalReduceMotion.current
    val pulse = remember { androidx.compose.animation.core.Animatable(1f) }
    androidx.compose.runtime.LaunchedEffect(reduce) {
        if (reduce) {
            pulse.snapTo(1f)
            return@LaunchedEffect
        }
        while (true) {
            pulse.animateTo(1.08f, tween(2200))
            pulse.animateTo(1f, tween(2200))
        }
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp, vertical = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.scale(pulse.value)) {
            BreathMarkCrescent(size = 56.dp, color = colors.primary.copy(alpha = 0.8f))
        }
        Spacer(Modifier.height(20.dp))
        Text(title, style = XijianTheme.type.titleSmall, color = colors.onBackground, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(body, style = XijianTheme.type.body, color = colors.onBackgroundMuted, textAlign = TextAlign.Center)
    }
}

@Composable
fun ScreenHeader(
    title: String,
    subtitle: String? = null,
    action: @Composable (() -> Unit)? = null,
) {
    val colors = XijianTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .padding(top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = XijianTheme.type.display, color = colors.onBackground)
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(subtitle, style = XijianTheme.type.body, color = colors.onBackgroundMuted)
            }
        }
        if (action != null) action()
    }
}

@Composable
fun WorldSwitch(
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = XijianTheme.colors
    Row(
        modifier
            .clip(CircleShape)
            .background(colors.surfaceHigh.copy(alpha = 0.92f))
            .padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        app.xijian.still.ui.theme.ThemeCatalog.forEach { opt ->
            val on = selected == opt.id
            val scale by animateFloatAsState(
                if (on) 1f else 0.98f,
                animationSpec = spring(dampingRatio = 0.55f, stiffness = 400f),
                label = "world",
            )
            Box(
                Modifier
                    .scale(scale)
                    .clip(CircleShape)
                    .background(if (on) colors.primary else androidx.compose.ui.graphics.Color.Transparent)
                    .clickable { onSelect(opt.id) }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            ) {
                Text(
                    opt.title,
                    style = XijianTheme.type.label,
                    color = if (on) colors.onPrimary else colors.onBackgroundMuted,
                )
            }
        }
    }
}


@Composable
fun QuietTextAction(
    text: String,
    modifier: Modifier = Modifier,
    emphasized: Boolean = false,
    onClick: () -> Unit,
) {
    val colors = XijianTheme.colors
    Text(
        text = text,
        style = XijianTheme.type.label,
        color = if (emphasized) colors.onBackground else colors.onBackgroundMuted,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
        modifier = modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
    )
}

/**
 * A light bottom sheet that matches 息间 surfaces (32dp top corners).
 * Reduce-motion skips the slide; scrim, back, and a confirm/close action still dismiss it.
 */
@Composable
fun XijianSheet(
    onDismiss: () -> Unit,
    title: String,
    subtitle: String? = null,
    confirmLabel: String? = null,
    onConfirm: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = XijianTheme.colors
    val typography = XijianTheme.type
    val reduce = app.xijian.still.ui.theme.LocalReduceMotion.current
    val density = LocalDensity.current
    val progress = remember { Animatable(if (reduce) 1f else 0f) }
    LaunchedEffect(reduce) {
        if (!reduce && progress.value < 1f) {
            progress.animateTo(1f, tween(durationMillis = 280, easing = FastOutSlowInEasing))
        }
    }
    val scrim = if (colors.isDark) 0.46f else 0.32f
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        val dialogView = LocalView.current
        SideEffect {
            val window = (dialogView.parent as? DialogWindowProvider)?.window ?: return@SideEffect
            WindowCompat.setDecorFitsSystemWindows(window, false)
        }
        Box(Modifier.fillMaxSize()) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = scrim * progress.value))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    ),
            )
            Column(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .graphicsLayer {
                        translationY = (1f - progress.value) * with(density) { 56.dp.toPx() }
                    }
                    .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                    .background(colors.surface)
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing
                            .union(WindowInsets.ime)
                            .only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal),
                    )
                    .padding(horizontal = 28.dp)
                    .padding(top = 12.dp, bottom = 16.dp),
            ) {
                Box(
                    Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(top = 4.dp, bottom = 16.dp)
                        .width(36.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(colors.outline),
                )
                Text(title, style = typography.title, color = colors.onBackground)
                if (!subtitle.isNullOrBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(subtitle, style = typography.caption, color = colors.onBackgroundMuted)
                }
                Spacer(Modifier.height(20.dp))
                content()
                Spacer(Modifier.height(20.dp))
                if (confirmLabel != null) {
                    XijianPrimaryButton(
                        confirmLabel,
                        onClick = {
                            onConfirm?.invoke()
                            onDismiss()
                        },
                    )
                } else {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        QuietTextAction("关闭", onClick = onDismiss)
                    }
                }
                Spacer(Modifier.height(4.dp))
            }
        }
    }
}
