package app.xijian.still.ui.settings

import android.net.Uri
import app.xijian.still.BuildConfig
import app.xijian.still.update.ApkDownloader
import app.xijian.still.update.DownloadException
import app.xijian.still.update.UpdateCheckResult
import app.xijian.still.update.UpdateChecker
import app.xijian.still.update.UpdateConfig
import app.xijian.still.update.UpdateFailure
import app.xijian.still.update.UpdateInstaller
import app.xijian.still.update.UpdateManifest
import app.xijian.still.update.UpdateMessages
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import app.xijian.still.data.backup.BackupExportSummary
import app.xijian.still.data.backup.BackupFormatException
import app.xijian.still.data.backup.BackupMergeResult
import app.xijian.still.data.backup.BackupPreview
import app.xijian.still.data.backup.suggestedBackupFileName
import app.xijian.still.data.prefs.AppSettings
import app.xijian.still.domain.TimeUtils
import app.xijian.still.ui.components.BreathMarkCrescent
import app.xijian.still.ui.components.GlyphClose
import app.xijian.still.ui.components.Hairline
import app.xijian.still.ui.components.SettingsRow
import app.xijian.still.ui.components.XijianChip
import app.xijian.still.ui.components.XijianDialog
import app.xijian.still.ui.components.XijianToggle
import app.xijian.still.ui.theme.ThemeCatalog
import app.xijian.still.ui.theme.XijianTheme
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun SettingsScreen(
    settings: AppSettings,
    onBack: () -> Unit,
    onUpdate: ((AppSettings) -> AppSettings) -> Unit,
    onOpenLicenses: () -> Unit,
    onExportTo: suspend (Uri) -> Result<BackupExportSummary>,
    onImportPreview: suspend (Uri) -> Result<BackupPreview>,
    onImportConfirm: suspend (BackupPreview) -> Result<BackupMergeResult>,
) {
    val colors = XijianTheme.colors
    val typography = XijianTheme.type
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var busy by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<BackupNotice?>(null) }
    var importPreview by remember { mutableStateOf<BackupPreview?>(null) }
    var updateBusy by remember { mutableStateOf(false) }
    var pendingUpdate by remember { mutableStateOf<UpdateManifest?>(null) }
    var pendingApk by remember { mutableStateOf<java.io.File?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri == null) {
            notice = BackupNotice(
                title = "已取消导出",
                body = "没有写入文件。需要时再回来即可。",
            )
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            busy = true
            val result = onExportTo(uri)
            busy = false
            result.fold(
                onSuccess = { summary ->
                    notice = BackupNotice(
                        title = "备份已保存",
                        body = exportSuccessBody(summary),
                    )
                },
                onFailure = { e ->
                    notice = BackupNotice(
                        title = "导出没有完成",
                        body = e.message?.takeIf { it.isNotBlank() } ?: "写入失败，请换一个位置再试。",
                    )
                },
            )
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) {
            notice = BackupNotice(
                title = "已取消导入",
                body = "没有读取文件。",
            )
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            busy = true
            val result = onImportPreview(uri)
            busy = false
            result.fold(
                onSuccess = { preview -> importPreview = preview },
                onFailure = { e ->
                    val msg = when (e) {
                        is BackupFormatException -> e.message
                        else -> e.message
                    }
                    notice = BackupNotice(
                        title = "无法导入",
                        body = msg?.takeIf { it.isNotBlank() } ?: "文件无法识别，或已损坏。",
                    )
                },
            )
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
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
            Text("设置", style = typography.title, color = colors.onBackground)
        }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 48.dp),
        ) {
            Section("感官")
            SettingsRow("结束提示音", "专注结束时，有一声很轻的铃") {
                XijianToggle(settings.chimeEnabled && settings.soundEnabled) { v ->
                    onUpdate { it.copy(chimeEnabled = v, soundEnabled = if (v) true else it.soundEnabled) }
                }
            }
            SettingsRow("触感", "开始、暂停与完成时给予轻触反馈") {
                XijianToggle(settings.hapticEnabled) { v -> onUpdate { it.copy(hapticEnabled = v) } }
            }
            SettingsRow("减少动效", "背景与过渡会更安静，适合敏感或想省电的时候") {
                XijianToggle(settings.reduceMotion) { v -> onUpdate { it.copy(reduceMotion = v) } }
            }
            Hairline(Modifier.padding(vertical = 16.dp))
            Section("外观")
            Text("世界", style = typography.caption, color = colors.onBackgroundMuted)
            Spacer(Modifier.height(6.dp))
            Text(
                "在森绿的晨光与潮蓝的流水之间切换。过渡本身也是一段动画，只会在这里更改。",
                style = typography.caption,
                color = colors.onBackgroundMuted,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))
            ThemePicker(settings.themeId) { id -> onUpdate { it.copy(themeId = id) } }
            Spacer(Modifier.height(16.dp))
            Text("明暗", style = typography.caption, color = colors.onBackgroundMuted)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                XijianChip("跟随系统", settings.darkMode == "system") { onUpdate { it.copy(darkMode = "system") } }
                XijianChip("浅色", settings.darkMode == "light") { onUpdate { it.copy(darkMode = "light") } }
                XijianChip("深色", settings.darkMode == "dark") { onUpdate { it.copy(darkMode = "dark") } }
            }
            Spacer(Modifier.height(16.dp))
            Text("计时外观", style = typography.caption, color = colors.onBackgroundMuted)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                XijianChip("环刻", settings.timerStyle == "ring") { onUpdate { it.copy(timerStyle = "ring") } }
                XijianChip("留白", settings.timerStyle == "minimal") { onUpdate { it.copy(timerStyle = "minimal") } }
            }
            Hairline(Modifier.padding(vertical = 16.dp))
            Section("目标")
            DurationRow("每日专注目标（分钟）", settings.dailyGoalMinutes, 15, 480, 15) { v ->
                onUpdate { it.copy(dailyGoalMinutes = v) }
            }
            Hairline(Modifier.padding(vertical = 16.dp))
            Section("数据")
            Text(
                "用于重装或换机时保留历史记录，全程在本地完成。",
                style = typography.caption,
                color = colors.onBackgroundMuted,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
            )
            SettingsRow(
                title = "导出专注记录",
                subtitle = if (busy) "正在处理…" else "选择保存位置，写入一份完整备份",
                onClick = {
                    if (!busy) exportLauncher.launch(suggestedBackupFileName())
                },
            )
            SettingsRow(
                title = "导入专注记录",
                subtitle = if (busy) "正在处理…" else "从备份文件合并到当前数据",
                onClick = {
                    if (!busy) {
                        importLauncher.launch(
                            arrayOf(
                                "application/json",
                                "text/plain",
                                "application/octet-stream",
                            ),
                        )
                    }
                },
            )
            SettingsRow(
                title = "检查更新",
                subtitle = when {
                    updateBusy -> "正在检查…"
                    else -> "仅在你点按后联网，从发布页查看是否有新版本"
                },
                onClick = {
                    if (busy || updateBusy) return@SettingsRow
                    scope.launch {
                        updateBusy = true
                        val result = withContext(Dispatchers.IO) {
                            UpdateChecker.check(
                                manifestUrl = UpdateConfig.manifestUrl,
                                currentVersionCode = BuildConfig.VERSION_CODE,
                                currentVersionName = BuildConfig.VERSION_NAME,
                            )
                        }
                        updateBusy = false
                        when (result) {
                            is UpdateCheckResult.UpToDate -> {
                                notice = BackupNotice(
                                    title = "已是最新",
                                    body = "当前版本 ${result.currentVersionName}（${result.currentVersionCode}）。",
                                )
                            }
                            is UpdateCheckResult.Available -> {
                                pendingUpdate = result.manifest
                            }
                            is UpdateCheckResult.Failed -> {
                                notice = BackupNotice(
                                    title = UpdateMessages.failureTitle(result.reason),
                                    body = UpdateMessages.failureBody(result.reason),
                                )
                            }
                        }
                    }
                },
            )
            Hairline(Modifier.padding(vertical = 16.dp))
            Section("关于")
            SettingsRow(
                "息间  ${BuildConfig.VERSION_NAME}",
                "日常使用不依赖网络；检查更新时才会联网",
                onClick = onOpenLicenses,
            )
            SettingsRow("字体与声音许可", "资源圆体、Nunito 与实地录音环境音", onClick = onOpenLicenses)
            Spacer(Modifier.height(24.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                BreathMarkCrescent(48.dp, colors.primary.copy(alpha = 0.7f))
                Spacer(Modifier.height(10.dp))
                Text("把注意力，轻轻放回此刻", style = typography.caption, color = colors.onBackgroundMuted)
            }
        }
    }

    importPreview?.let { preview ->
        XijianDialog(
            onDismiss = { importPreview = null },
            title = "确认导入这份备份？",
            body = importPreviewBody(preview),
            confirmLabel = "合并导入",
            cancelLabel = "取消",
            closeOnConfirm = false,
            onConfirm = {
                scope.launch {
                    busy = true
                    val result = onImportConfirm(preview)
                    busy = false
                    importPreview = null
                    result.fold(
                        onSuccess = { merge ->
                            notice = BackupNotice(
                                title = "导入完成",
                                body = importSuccessBody(merge),
                            )
                        },
                        onFailure = { e ->
                            notice = BackupNotice(
                                title = "导入没有完成",
                                body = e.message?.takeIf { it.isNotBlank() } ?: "写入时出了问题，当前数据未改动。",
                            )
                        },
                    )
                }
            },
        )
    }

    notice?.let { n ->
        XijianDialog(
            onDismiss = { notice = null },
            title = n.title,
            body = n.body,
            confirmLabel = "好的",
            cancelLabel = null,
            onConfirm = { notice = null },
        )
    }

    pendingUpdate?.let { manifest ->
        val body = buildString {
            append("发现新版本 ${manifest.versionName}（${manifest.versionCode}）。")
            append("\n当前 ${BuildConfig.VERSION_NAME}（${BuildConfig.VERSION_CODE}）。")
            if (!manifest.changelog.isNullOrBlank()) {
                append("\n\n")
                append(manifest.changelog)
            }
            append("\n\n下载后会校验文件，再交给系统覆盖安装。")
        }
        XijianDialog(
            onDismiss = { pendingUpdate = null },
            title = "有可用更新",
            body = body,
            confirmLabel = "下载并安装",
            cancelLabel = "以后再说",
            closeOnConfirm = false,
            onConfirm = {
                val m = manifest
                pendingUpdate = null
                scope.launch {
                    if (!UpdateInstaller.canInstallPackages(context)) {
                        notice = BackupNotice(
                            title = UpdateMessages.failureTitle(UpdateFailure.NeedUnknownAppPermission),
                            body = UpdateMessages.failureBody(UpdateFailure.NeedUnknownAppPermission),
                        )
                        runCatching {
                            context.startActivity(UpdateInstaller.unknownAppsSettingsIntent(context))
                        }
                        return@launch
                    }
                    updateBusy = true
                    val downloaded = withContext(Dispatchers.IO) {
                        runCatching { ApkDownloader.downloadAndVerify(context, m) }
                    }
                    updateBusy = false
                    downloaded.fold(
                        onSuccess = { apk ->
                            pendingApk = apk.file
                            runCatching {
                                context.startActivity(UpdateInstaller.installIntent(context, apk.file))
                            }.onFailure {
                                notice = BackupNotice(
                                    title = UpdateMessages.failureTitle(UpdateFailure.Unknown),
                                    body = "无法打开系统安装器。",
                                )
                            }
                        },
                        onFailure = { e ->
                            val failure = (e as? DownloadException)?.failure
                                ?: UpdateFailure.DownloadFailed
                            notice = BackupNotice(
                                title = UpdateMessages.failureTitle(failure),
                                body = UpdateMessages.failureBody(failure),
                            )
                        },
                    )
                }
            },
        )
    }
}

private data class BackupNotice(val title: String, val body: String)

private fun exportSuccessBody(summary: BackupExportSummary): String {
    val range = formatRange(summary.earliestStartedAt, summary.latestStartedAt)
    val focus = TimeUtils.formatDurationZh(summary.focusMillis)
    return buildString {
        append("已写入 ${summary.sessionCount} 段专注")
        if (summary.taskCount > 0) append("、${summary.taskCount} 件事项")
        if (summary.unlockCount > 0) append("、${summary.unlockCount} 枚印记")
        append("。")
        if (range != null) append("\n时间跨度 $range。")
        append("\n合计专注 $focus。请自行妥善保存这份文件。")
    }
}

private fun importPreviewBody(preview: BackupPreview): String {
    val range = formatRange(preview.earliestStartedAt, preview.latestStartedAt)
    val focus = TimeUtils.formatDurationZh(preview.focusMillis)
    return buildString {
        append("将合并 ${preview.sessionCount} 段专注")
        if (preview.taskCount > 0) append("、${preview.taskCount} 件事项")
        if (preview.unlockCount > 0) append("、${preview.unlockCount} 枚印记")
        append("。")
        if (range != null) append("\n时间跨度 $range。")
        append("\n合计专注 $focus。")
        append("\n已有记录不会被覆盖；相同的一段专注只会保留一份。主题与偏好也会一并恢复。")
    }
}

private fun importSuccessBody(merge: BackupMergeResult): String = buildString {
    append("新增 ${merge.sessionsAdded} 段专注")
    if (merge.sessionsSkipped > 0) append("（跳过 ${merge.sessionsSkipped} 段已存在）")
    append("。")
    if (merge.tasksAdded > 0 || merge.tasksMatched > 0) {
        append("\n事项：新增 ${merge.tasksAdded}")
        if (merge.tasksMatched > 0) append("，匹配 ${merge.tasksMatched}")
        append("。")
    }
    if (merge.unlocksAdded > 0 || merge.unlocksUpdated > 0) {
        append("\n印记：新增 ${merge.unlocksAdded}")
        if (merge.unlocksUpdated > 0) append("，更新 ${merge.unlocksUpdated}")
        append("。")
    }
}

private fun formatRange(from: Long?, to: Long?): String? {
    if (from == null || to == null) return null
    val zone = ZoneId.systemDefault()
    val fmt = DateTimeFormatter.ofPattern("yyyy年M月d日", Locale.SIMPLIFIED_CHINESE)
    val a = Instant.ofEpochMilli(from).atZone(zone).toLocalDate()
    val b = Instant.ofEpochMilli(to).atZone(zone).toLocalDate()
    return if (a == b) fmt.format(a) else "${fmt.format(a)} – ${fmt.format(b)}"
}

@Composable
private fun Section(text: String) {
    Text(
        text,
        style = XijianTheme.type.label,
        color = XijianTheme.colors.onBackgroundMuted,
        modifier = Modifier.padding(bottom = 8.dp, top = 8.dp),
    )
}

@Composable
private fun DurationRow(
    title: String,
    value: Int,
    min: Int,
    max: Int,
    step: Int,
    onChange: (Int) -> Unit,
) {
    val colors = XijianTheme.colors
    SettingsRow(title, null) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MiniBtn("–") { onChange((value - step).coerceAtLeast(min)) }
            Text("$value", style = XijianTheme.type.bodyStrong, color = colors.onBackground)
            MiniBtn("+") { onChange((value + step).coerceAtMost(max)) }
        }
    }
}

@Composable
private fun MiniBtn(text: String, onClick: () -> Unit) {
    val colors = XijianTheme.colors
    Box(
        Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(colors.surfaceHigh)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = XijianTheme.type.bodyStrong, color = colors.onBackground)
    }
}

@Composable
private fun ThemePicker(selected: String, onSelect: (String) -> Unit) {
    val colors = XijianTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ThemeCatalog.forEach { opt ->
            val on = selected == opt.id
            val swatch = opt.light
            val scale by androidx.compose.animation.core.animateFloatAsState(
                if (on) 1f else 0.985f,
                animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.6f, stiffness = 300f),
                label = "card",
            )
            Box(
                Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .clip(app.xijian.still.ui.components.XijianRadius)
                    .clickable { onSelect(opt.id) }
                    .border(
                        width = if (on) 2.dp else 1.dp,
                        color = if (on) colors.primary else colors.outline,
                        shape = app.xijian.still.ui.components.XijianRadius,
                    )
                    .height(112.dp),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(112.dp)
                        .background(
                            androidx.compose.ui.graphics.Brush.linearGradient(
                                listOf(swatch.atmosphereTop, swatch.atmosphereMid, swatch.atmosphereBottom),
                            ),
                        ),
                )
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(swatch.primary),
                    )
                    Spacer(Modifier.size(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(opt.title, style = XijianTheme.type.titleSmall, color = swatch.onBackground)
                        Text(opt.subtitle, style = XijianTheme.type.caption, color = swatch.onBackgroundMuted)
                    }
                    if (on) {
                        Text("正在使用", style = XijianTheme.type.caption, color = swatch.primary)
                    }
                }
            }
        }
    }
}
