package app.xijian.still.ui.navigation

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.tween
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import app.xijian.still.AppContainer
import app.xijian.still.data.prefs.AppSettings
import app.xijian.still.domain.FocusMode
import app.xijian.still.domain.HapticKind
import app.xijian.still.domain.InsightSnapshot
import app.xijian.still.domain.Phase
import app.xijian.still.domain.RunStatus
import app.xijian.still.domain.TimeUtils
import app.xijian.still.domain.TimerEvent
import app.xijian.still.domain.performHaptic
import app.xijian.still.ui.ambient.AmbientScreen
import app.xijian.still.ui.components.NavGlyphFocus
import app.xijian.still.ui.components.NavGlyphInsights
import app.xijian.still.ui.components.NavGlyphTasks
import app.xijian.still.ui.components.XijianDialog
import app.xijian.still.ui.insights.InsightsScreen
import app.xijian.still.ui.onboarding.OnboardingScreen
import app.xijian.still.ui.session.SessionEndScreen
import app.xijian.still.ui.settings.LicensesScreen
import app.xijian.still.ui.settings.SettingsScreen
import app.xijian.still.ui.tasks.TasksScreen
import app.xijian.still.ui.theme.XijianTheme
import app.xijian.still.ui.timer.TimerScreen
import kotlinx.coroutines.launch

enum class MainTab(val route: String, val label: String) {
    Focus("focus", "专注"),
    Tasks("tasks", "今日"),
    Insights("insights", "回顾"),
}

@Composable
fun XijianRoot(container: AppContainer) {
    val settings by container.settings.settings.collectAsStateWithLifecycle(AppSettings())
    val timerState by container.timer.state.collectAsStateWithLifecycle()
    val volumes by container.ambient.volumes.collectAsStateWithLifecycle()
    val ambientPicks by container.ambient.picks.collectAsStateWithLifecycle()
    val ambientPlaying by container.ambient.playing.collectAsStateWithLifecycle()
    val tasks by container.repository.observeTodayTasks().collectAsStateWithLifecycle(emptyList())
    val insights by container.repository.observeInsights(settings.dailyGoalMinutes)
        .collectAsStateWithLifecycle(
            InsightSnapshot(0, 0, 0, 0, settings.dailyGoalMinutes * 60_000L, 0, settings.bestStreak, 0, 0, emptyList(), emptyList(), emptyList()),
        )
    val unlocks by container.repository.observeUnlocks().collectAsStateWithLifecycle(emptyList())
    val nav = rememberNavController()
    val context = LocalContext.current
    var showPermission by remember { mutableStateOf(false) }
    var afterPermission by remember { mutableStateOf<(() -> Unit)?>(null) }
    var tab by remember { mutableStateOf(MainTab.Focus) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { _ ->
        afterPermission?.invoke()
        afterPermission = null
    }

    fun hasNotificationPermission(): Boolean {
        if (Build.VERSION.SDK_INT < 33) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
    }

    fun beginFocus() {
        val startWork = { container.timer.start() }
        if (Build.VERSION.SDK_INT >= 33 && !hasNotificationPermission()) {
            afterPermission = startWork
            showPermission = true
        } else {
            startWork()
        }
    }

    LaunchedEffect(container) {
        container.timer.events.collect { ev ->
            when (ev) {
                is TimerEvent.NeedNotificationPermission -> {
                    afterPermission = { container.timer.start() }
                    showPermission = true
                }
                is TimerEvent.Completed -> {
                    // Navigation is driven by awaitingConfirmation below, after
                    // Compose has lastCompleted, so this screen cannot be skipped.
                }
            }
        }
    }

    LaunchedEffect(timerState.awaitingConfirmation, timerState.lastCompleted) {
        val session = timerState.lastCompleted
        if (timerState.awaitingConfirmation && session != null && session.completed && session.phase.isFocus) {
            if (nav.currentDestination?.route != "session_end") {
                nav.navigate("session_end") { launchSingleTop = true }
            }
        }
    }

    val startDest = if (settings.onboardingComplete) "main" else "onboarding"
    Box(Modifier.fillMaxSize()) {
        NavHost(navController = nav, startDestination = startDest) {
            composable("onboarding") {
                OnboardingScreen(
                    onSkip = {
                        appScope().launchSafe {
                            container.settings.update { it.copy(onboardingComplete = true) }
                        }
                        nav.navigate("main") { popUpTo("onboarding") { inclusive = true } }
                    },
                    onFinished = {
                        appScope().launchSafe {
                            container.settings.update { it.copy(onboardingComplete = true) }
                        }
                        nav.navigate("main") { popUpTo("onboarding") { inclusive = true } }
                    },
                    selectedTheme = settings.themeId,
                    onTheme = { id ->
                        appScope().launchSafe {
                            container.settings.update { it.copy(themeId = id) }
                        }
                    },
                )
            }
            composable("main") {
                MainShell(
                    tab = tab,
                    onTab = { tab = it },
                    hideBar = false,
                ) { currentTab ->
                    when (currentTab) {
                        MainTab.Focus -> TimerScreen(
                            state = timerState,
                            timerStyle = settings.timerStyle,
                            customMinutes = settings.customMinutes,
                            presets = settings.presets,
                            ambientOn = volumes.values.any { it > 0.01f },
                            greeting = TimeUtils.greeting(),
                            dateLabel = TimeUtils.todayLong(),
                            hapticEnabled = settings.hapticEnabled,
                            onOpenSettings = { nav.navigate("settings") },
                            onOpenAmbient = { nav.navigate("ambient") },
                            onMode = { container.timer.setMode(it) },
                            onIntention = { container.timer.setIntention(it) },
                            onCustomMinutes = { container.timer.setCustomMinutes(it) },
                            onStart = { beginFocus() },
                            onPause = { container.timer.pause() },
                            onResume = { container.timer.resume() },
                            onAbandon = { container.timer.abandon() },
                            onExtend = { container.timer.extend(it) },
                            onFinishCountUp = { container.timer.finishCountUp() },
                            onSettleCompleted = { container.timer.settleCompleted() },
                        )
                        MainTab.Tasks -> TasksScreen(
                            tasks = tasks,
                            todayFocusMillis = insights.todayMillis,
                            sessionActive = timerState.isActive,
                            onAdd = { title, tag, estimated ->
                                appScope().launchSafe {
                                    container.repository.addTask(title, tag, estimated)
                                }
                            },
                            onToggle = { item, done ->
                                appScope().launchSafe {
                                    container.repository.setTaskDone(item.id, done)
                                }
                            },
                            onDelete = { item ->
                                appScope().launchSafe {
                                    container.repository.deleteTask(item.id)
                                }
                            },
                            onStart = { item ->
                                container.timer.setMode(FocusMode.CUSTOM)
                                container.timer.prepareFromTask(item.id, item.title)
                                tab = MainTab.Focus
                                beginFocus()
                            },
                        )
                        MainTab.Insights -> InsightsScreen(
                            insights = insights,
                            unlocked = unlocks.toSet(),
                        )
                    }
                }
            }
            composable("settings") {
                SettingsScreen(
                    settings = settings,
                    onBack = { nav.popBackStack() },
                    onUpdate = { transform ->
                        appScope().launchSafe { container.settings.update(transform) }
                    },
                    onOpenLicenses = { nav.navigate("licenses") },
                    onExportTo = { uri -> container.backup.exportTo(uri) },
                    onImportPreview = { uri -> container.backup.previewFrom(uri) },
                    onImportConfirm = { preview -> container.backup.importConfirmed(preview.document) },
                )
            }
            composable("licenses") {
                LicensesScreen(onBack = { nav.popBackStack() })
            }
            composable("ambient") {
                AmbientScreen(
                    volumes = volumes,
                    picks = ambientPicks,
                    playing = ambientPlaying,
                    sessionActive = timerState.isActive && timerState.phase.isFocus,
                    onBack = { nav.popBackStack() },
                    onVolume = { id, vol ->
                        container.ambient.setVolume(id, vol)
                        if (!timerState.isActive || timerState.status == RunStatus.RUNNING) {
                            if (vol > 0.01f) container.ambient.start()
                        }
                    },
                    onPick = { id ->
                        container.ambient.pickTrack(id)
                        if (ambientPlaying) container.ambient.start()
                    },
                    onPreview = { container.ambient.start() },
                    onStop = { container.ambient.stop() },
                )
            }
            composable("session_end") {
                val session = timerState.lastCompleted
                fun leaveEndScreen() {
                    tab = MainTab.Focus
                    container.timer.settleCompleted()
                    if (nav.currentDestination?.route == "session_end") {
                        if (!nav.popBackStack()) {
                            nav.navigate("main") {
                                popUpTo("session_end") { inclusive = true }
                            }
                        }
                    }
                }
                // SessionEndScreen handles back (and saves a note) when a session is shown.
                BackHandler(enabled = session == null) { leaveEndScreen() }
                if (session == null) {
                    // Only leave when confirmation was already dismissed. If
                    // awaitingConfirmation is still true, lastCompleted is about
                    // to arrive; do not bounce back to the start screen.
                    if (!timerState.awaitingConfirmation) {
                        LaunchedEffect(Unit) { leaveEndScreen() }
                    }
                } else {
                    SessionEndScreen(
                        session = session,
                        onSaveNote = { note ->
                            appScope().launchSafe {
                                if (session.dbId > 0) container.repository.appendNote(session.dbId, note)
                            }
                        },
                        primaryLabel = "回到息间",
                        secondaryLabel = null,
                        onPrimary = { leaveEndScreen() },
                        onSecondary = { leaveEndScreen() },
                    )
                }
            }
        }
    }

    if (showPermission) {
        var launchedRequest = false
        XijianDialog(
            onDismiss = {
                showPermission = false
                if (!launchedRequest) {
                    afterPermission?.invoke()
                    afterPermission = null
                }
            },
            title = "用一条通知，守住这段时间",
            body = "息间需要发送一条通知，好在锁屏或离开应用时，仍能准确走完这段时间。通知里只有当前时段，不会有任何营销信息。你也可以先不开启，计时仍可在应用内进行。",
            confirmLabel = "允许通知",
            cancelLabel = "暂时不用",
            onConfirm = {
                launchedRequest = true
                if (Build.VERSION.SDK_INT >= 33) {
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    afterPermission?.invoke()
                    afterPermission = null
                }
            },
        )
    }
}

@Composable
private fun MainShell(
    tab: MainTab,
    onTab: (MainTab) -> Unit,
    hideBar: Boolean,
    content: @Composable (MainTab) -> Unit,
) {
    val colors = XijianTheme.colors
    val reduce = app.xijian.still.ui.theme.LocalReduceMotion.current
    Box(Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = tab,
            transitionSpec = {
                val forward = targetState.ordinal >= initialState.ordinal
                if (reduce) {
                    fadeIn(tween(180)) togetherWith fadeOut(tween(180))
                } else {
                    (fadeIn(tween(380)) + slideInHorizontally { if (forward) it / 8 else -it / 8 }) togetherWith
                        (fadeOut(tween(280)) + slideOutHorizontally { if (forward) -it / 8 else it / 8 })
                }
            },
            label = "tabs",
            modifier = Modifier.fillMaxSize(),
        ) { current ->
            content(current)
        }
        if (!hideBar) {
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(start = 28.dp, end = 28.dp, bottom = 14.dp),
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(colors.surface)
                        .border(1.dp, colors.outline, CircleShape)
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MainTab.entries.forEach { item ->
                        val selected = tab == item
                        val color = if (selected) colors.primary else colors.onBackgroundMuted
                        Row(
                            Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .clickable {
                                    onTab(item)
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
                        ) {
                            when (item) {
                                MainTab.Focus -> NavGlyphFocus(selected, color)
                                MainTab.Tasks -> NavGlyphTasks(selected, color)
                                MainTab.Insights -> NavGlyphInsights(selected, color)
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(item.label, style = XijianTheme.type.label, color = color)
                        }
                    }
                }
            }
        }
    }
}

private fun appScope(): kotlinx.coroutines.CoroutineScope =
    kotlinx.coroutines.CoroutineScope(
        kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.Main.immediate,
    )

private fun kotlinx.coroutines.CoroutineScope.launchSafe(block: suspend () -> Unit) {
    launch { runCatching { block() } }
}
