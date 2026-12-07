package app.xijian.still.domain

import android.content.Context
import android.content.Intent
import android.os.SystemClock
import app.xijian.still.data.prefs.SettingsRepository
import app.xijian.still.data.repo.FocusRepository
import app.xijian.still.service.FocusForegroundService
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.json.JSONObject

sealed class TimerEvent {
    data class Completed(val session: CompletedSession) : TimerEvent()
    data object NeedNotificationPermission : TimerEvent()
}

class TimerController(
    context: Context,
    private val settingsRepo: SettingsRepository,
    private val repository: FocusRepository,
    private val ambient: AmbientController,
    private val chimes: ChimePlayer,
) {
    private val app = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(TimerUiState())
    val state: StateFlow<TimerUiState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<TimerEvent>(extraBufferCapacity = 16)
    val events: SharedFlow<TimerEvent> = _events.asSharedFlow()

    private var accumulatedElapsed = 0L
    private var runningSinceElapsed = 0L
    private var lastResumeEpoch = 0L
    private var sessionStartedAtEpoch = 0L
    private var tickJob: Job? = null
    private var restored = false
    private val ready = CompletableDeferred<Unit>()
    suspend fun awaitReady() { ready.await() }

    init {
        scope.launch {
            settingsRepo.settings.collectLatest { s ->
                val cur = _state.value
                if (cur.status == RunStatus.IDLE) {
                    _state.value = applyIdleDurations(cur, s)
                } else {
                    _state.value = cur.copy(cycleTarget = s.sessionsUntilLongBreak)
                }
            }
        }
        scope.launch {
            try {
                restore()
            } finally {
                if (!ready.isCompleted) ready.complete(Unit)
            }
            startTicker()
        }
    }

    fun setMode(requested: FocusMode) {
        val cur = _state.value
        if (cur.isActive) return
        val mode = migrateFocusMode(requested.name)
        scope.launch {
            val s = settingsRepo.current()
            settingsRepo.update { it.copy(lastMode = mode.name) }
            val phase = when (mode) {
                FocusMode.COUNT_UP -> Phase.COUNT_UP
                else -> Phase.CUSTOM
            }
            val planned = plannedFor(phase, mode, s)
            _state.value = cur.copy(
                mode = mode,
                phase = phase,
                status = RunStatus.IDLE,
                plannedMillis = planned,
                elapsedMillis = 0L,
                remainingMillis = planned,
                lastCompleted = cur.lastCompleted,
                pendingNext = null,
            )
            clearInternalClock()
            persist()
        }
    }

    fun setCustomMinutes(minutes: Int) {
        val m = minutes.coerceIn(5, 120)
        scope.launch {
            settingsRepo.update { it.copy(customMinutes = m) }
            val cur = _state.value
            if (!cur.isActive && cur.mode == FocusMode.CUSTOM) {
                val planned = m * 60_000L
                _state.value = cur.copy(
                    plannedMillis = planned,
                    remainingMillis = planned,
                    elapsedMillis = 0L,
                )
                persist()
            }
        }
    }

    fun setIntention(text: String) {
        _state.value = _state.value.copy(intention = text)
        persistSoon()
    }

    fun setTask(taskId: Long?, title: String?) {
        val cur = _state.value
        if (cur.isActive && taskId != cur.taskId) return
        _state.value = cur.copy(taskId = taskId, taskTitle = title)
        persistSoon()
    }

    fun prepareFromTask(taskId: Long, title: String) {
        if (_state.value.isActive) return
        _state.value = _state.value.copy(taskId = taskId, taskTitle = title, intention = title)
        persistSoon()
    }

    fun requestStart(hasNotificationPermission: Boolean, api33Plus: Boolean) {
        if (api33Plus && !hasNotificationPermission) {
            _events.tryEmit(TimerEvent.NeedNotificationPermission)
            return
        }
        start()
    }

    fun start() {
        val cur = _state.value
        if (cur.status == RunStatus.RUNNING) return
        scope.launch {
            val s = settingsRepo.current()
            if (cur.status == RunStatus.PAUSED) {
                resumeInternal(s)
                return@launch
            }
            val mode = migrateFocusMode(cur.mode.name)
            val phase = when (mode) {
                FocusMode.COUNT_UP -> Phase.COUNT_UP
                else -> Phase.CUSTOM
            }
            val planned = plannedFor(phase, mode, s)
            accumulatedElapsed = 0L
            sessionStartedAtEpoch = System.currentTimeMillis()
            runningSinceElapsed = SystemClock.elapsedRealtime()
            lastResumeEpoch = sessionStartedAtEpoch
            _state.value = cur.copy(
                mode = mode,
                phase = phase,
                status = RunStatus.RUNNING,
                plannedMillis = planned,
                elapsedMillis = 0L,
                remainingMillis = if (phase == Phase.COUNT_UP) 0L else planned,
                pendingNext = null,
                lastCompleted = null,
                awaitingConfirmation = false,
                cycleTarget = s.sessionsUntilLongBreak,
            )
            persist()
            startForegroundService()
            if (s.hapticEnabled) performHaptic(app, HapticKind.START)
            if (ambient.anyAudible && phase.isFocus) ambient.start()
        }
    }

    fun pause() {
        val cur = _state.value
        if (cur.status != RunStatus.RUNNING) return
        val nowElapsed = SystemClock.elapsedRealtime()
        accumulatedElapsed += (nowElapsed - runningSinceElapsed).coerceAtLeast(0L)
        _state.value = cur.copy(
            status = RunStatus.PAUSED,
            elapsedMillis = displayElapsed(cur, accumulatedElapsed),
            remainingMillis = remainingOf(cur, accumulatedElapsed),
        )
        persist()
        scope.launch {
            val s = settingsRepo.current()
            if (s.hapticEnabled) performHaptic(app, HapticKind.PAUSE)
        }
        startForegroundService()
    }

    fun resume() {
        if (_state.value.status != RunStatus.PAUSED) return
        scope.launch { resumeInternal(settingsRepo.current()) }
    }

    private fun resumeInternal(s: app.xijian.still.data.prefs.AppSettings) {
        val cur = _state.value
        runningSinceElapsed = SystemClock.elapsedRealtime()
        lastResumeEpoch = System.currentTimeMillis()
        _state.value = cur.copy(status = RunStatus.RUNNING)
        persist()
        startForegroundService()
        if (s.hapticEnabled) performHaptic(app, HapticKind.START)
        if (ambient.anyAudible && cur.phase.isFocus) ambient.start()
    }

    fun abandon(savePartial: Boolean = true) {
        val cur = _state.value
        if (!cur.isActive) return
        scope.launch {
            val elapsed = currentElapsed()
            val ended = System.currentTimeMillis()
            var last: CompletedSession? = null
            if (savePartial && elapsed >= 15_000L && cur.phase.isFocus) {
                val id = repository.saveSession(
                    startedAt = sessionStartedAtEpoch.coerceAtMost(ended - elapsed),
                    endedAt = ended,
                    durationMillis = elapsed,
                    plannedMillis = cur.plannedMillis,
                    phase = cur.phase,
                    mode = cur.mode,
                    completed = false,
                    taskId = cur.taskId,
                    intention = cur.intention,
                )
                if (cur.taskId != null) {
                    repository.addFocusToTask(cur.taskId, elapsed, incrementSession = false)
                }
                last = CompletedSession(
                    dbId = id,
                    durationMillis = elapsed,
                    plannedMillis = cur.plannedMillis,
                    phase = cur.phase,
                    mode = cur.mode,
                    completed = false,
                    intention = cur.intention,
                    taskId = cur.taskId,
                )
            }
            resetToIdle(keepTask = true, last = last)
            ambient.stop()
            stopForegroundService()
        }
    }

    fun extend(extraMinutes: Int) {
        val cur = _state.value
        if (!cur.isActive || cur.isCountUp) return
        val extra = extraMinutes.coerceIn(1, 60) * 60_000L
        val planned = cur.plannedMillis + extra
        val elapsed = currentElapsed()
        _state.value = cur.copy(
            plannedMillis = planned,
            elapsedMillis = elapsed,
            remainingMillis = (planned - elapsed).coerceAtLeast(0L),
        )
        persist()
        startForegroundService()
    }

    fun skipBreak() {
        val cur = _state.value
        if (cur.phase.isBreak && cur.isActive) {
            // abandon break without saving, go to work
            scope.launch {
                val s = settingsRepo.current()
                resetToIdle(keepTask = true, last = cur.lastCompleted)
                _state.value = _state.value.copy(phase = Phase.WORK, plannedMillis = s.workMinutes * 60_000L, remainingMillis = s.workMinutes * 60_000L)
                persist()
                ambient.stop()
                stopForegroundService()
            }
            return
        }
        if (cur.pendingNext?.isBreak == true || (cur.phase.isBreak && cur.status == RunStatus.COMPLETED)) {
            scope.launch {
                val s = settingsRepo.current()
                val planned = s.workMinutes * 60_000L
                _state.value = cur.copy(
                    phase = Phase.WORK,
                    status = RunStatus.IDLE,
                    plannedMillis = planned,
                    elapsedMillis = 0L,
                    remainingMillis = planned,
                    pendingNext = null,
                )
                clearInternalClock()
                persist()
                if (s.autoStartNext) start()
            }
        }
    }

    fun finishCountUp() {
        val cur = _state.value
        if (!cur.isCountUp || !cur.isActive) return
        completeCurrent(forceElapsed = currentElapsed())
    }

    fun startNext() {
        val cur = _state.value
        if (cur.pendingNext != null) {
            _state.value = cur.copy(phase = cur.pendingNext, status = RunStatus.IDLE)
            start()
        } else {
            start()
        }
    }

    fun clearLastCompleted() {
        _state.value = _state.value.copy(lastCompleted = null)
    }

    fun settleCompleted() {
        // Clear first, synchronously, so a pop cannot re-navigate to session_end.
        _state.value = _state.value.copy(
            lastCompleted = null,
            awaitingConfirmation = false,
            pendingNext = null,
        )
        scope.launch { resetToIdle(keepTask = false, last = null, awaitingConfirmation = false) }
    }

    private fun startTicker() {
        tickJob?.cancel()
        tickJob = scope.launch {
            while (true) {
                delay(200)
                val cur = _state.value
                if (cur.status != RunStatus.RUNNING) continue
                val elapsed = currentElapsed()
                if (cur.isCountUp) {
                    _state.value = cur.copy(elapsedMillis = elapsed, remainingMillis = 0L)
                    if (elapsed % 5000L < 250L) persist()
                } else if (elapsed >= cur.plannedMillis) {
                    completeCurrent(forceElapsed = cur.plannedMillis)
                } else {
                    _state.value = cur.copy(
                        elapsedMillis = elapsed,
                        remainingMillis = (cur.plannedMillis - elapsed).coerceAtLeast(0L),
                    )
                }
            }
        }
    }

    private fun completeCurrent(forceElapsed: Long) {
        val cur = _state.value
        if (cur.status != RunStatus.RUNNING) return
        scope.launch {
            val s = settingsRepo.current()
            val ended = System.currentTimeMillis()
            val elapsed = forceElapsed.coerceAtLeast(0L)
            var unlocked = emptyList<String>()
            var dbId = 0L
            if (cur.phase.isFocus || cur.phase.isBreak) {
                dbId = repository.saveSession(
                    startedAt = sessionStartedAtEpoch.coerceAtMost(ended - elapsed),
                    endedAt = ended,
                    durationMillis = elapsed,
                    plannedMillis = cur.plannedMillis,
                    phase = cur.phase,
                    mode = cur.mode,
                    completed = true,
                    taskId = cur.taskId,
                    intention = cur.intention,
                )
                if (cur.phase.isFocus && cur.taskId != null) {
                    repository.addFocusToTask(cur.taskId, elapsed, incrementSession = true)
                }
                if (cur.phase.isFocus) {
                    unlocked = AchievementTracker.evaluateAndUnlock(repository, settingsRepo)
                }
            }
            val nextIndex = cur.pomodoroIndex
            val nextPhase: Phase? = null
            val completed = CompletedSession(
                dbId = dbId,
                durationMillis = elapsed,
                plannedMillis = cur.plannedMillis,
                phase = cur.phase,
                mode = cur.mode,
                completed = true,
                intention = cur.intention,
                taskId = cur.taskId,
                unlockedKeys = unlocked,
            )
            if (s.chimeEnabled && s.soundEnabled) chimes.playEnd()
            if (s.hapticEnabled) performHaptic(app, HapticKind.COMPLETE)
            if (cur.phase.isFocus) ambient.stop()

            stopForegroundService()
            // Idle (wheel) sits under the results screen. awaitingConfirmation
            // keeps session_end up until the user confirms or presses back.
            resetToIdle(
                keepTask = false,
                last = completed,
                awaitingConfirmation = true,
            )
            _events.tryEmit(TimerEvent.Completed(completed))

            if (s.autoStartNext && nextPhase != null) {
                delay(900)
                if (_state.value.status == RunStatus.COMPLETED && _state.value.pendingNext == nextPhase) {
                    startNext()
                }
            }
        }
    }

    private suspend fun resetToIdle(
        keepTask: Boolean,
        last: CompletedSession?,
        awaitingConfirmation: Boolean = false,
    ) {
        val s = settingsRepo.current()
        val cur = _state.value
        val mode = migrateFocusMode(cur.mode.name)
        val phase = when (mode) {
            FocusMode.COUNT_UP -> Phase.COUNT_UP
            else -> Phase.CUSTOM
        }
        val planned = plannedFor(phase, mode, s)
        _state.value = TimerUiState(
            mode = mode,
            phase = phase,
            status = RunStatus.IDLE,
            plannedMillis = planned,
            elapsedMillis = 0L,
            remainingMillis = planned,
            pomodoroIndex = cur.pomodoroIndex,
            cycleTarget = s.sessionsUntilLongBreak,
            intention = if (keepTask) cur.intention else "",
            taskId = if (keepTask) cur.taskId else null,
            taskTitle = if (keepTask) cur.taskTitle else null,
            lastCompleted = last,
            pendingNext = null,
            awaitingConfirmation = awaitingConfirmation,
        )
        clearInternalClock()
        persist()
    }

    private fun applyIdleDurations(cur: TimerUiState, s: app.xijian.still.data.prefs.AppSettings): TimerUiState {
        if (cur.status != RunStatus.IDLE) return cur.copy(cycleTarget = s.sessionsUntilLongBreak)
        val mode = migrateFocusMode(s.lastMode)
        val phase = when (mode) {
            FocusMode.COUNT_UP -> Phase.COUNT_UP
            else -> Phase.CUSTOM
        }
        val planned = plannedFor(phase, mode, s)
        return cur.copy(
            mode = mode,
            phase = phase,
            plannedMillis = planned,
            remainingMillis = planned,
            elapsedMillis = 0L,
            cycleTarget = s.sessionsUntilLongBreak,
            pendingNext = null,
        )
    }

    private fun plannedFor(phase: Phase, mode: FocusMode, s: app.xijian.still.data.prefs.AppSettings): Long {
        return when (phase) {
            Phase.WORK -> s.workMinutes * 60_000L
            Phase.SHORT_BREAK -> s.shortBreakMinutes * 60_000L
            Phase.LONG_BREAK -> s.longBreakMinutes * 60_000L
            Phase.CUSTOM -> s.customMinutes * 60_000L
            Phase.COUNT_UP -> 0L
        }.also { _ -> mode }
    }

    private fun currentElapsed(): Long {
        val cur = _state.value
        if (cur.status == RunStatus.RUNNING) {
            val now = SystemClock.elapsedRealtime()
            val delta = if (now >= runningSinceElapsed) {
                now - runningSinceElapsed
            } else {
                // device reboot or elapsedRealtime reset: fall back to wall clock
                (System.currentTimeMillis() - lastResumeEpoch).coerceAtLeast(0L)
            }
            return accumulatedElapsed + delta
        }
        return accumulatedElapsed
    }

    private fun displayElapsed(cur: TimerUiState, elapsed: Long) = elapsed
    private fun remainingOf(cur: TimerUiState, elapsed: Long) =
        if (cur.isCountUp) 0L else (cur.plannedMillis - elapsed).coerceAtLeast(0L)

    private fun clearInternalClock() {
        accumulatedElapsed = 0L
        runningSinceElapsed = 0L
        lastResumeEpoch = 0L
        sessionStartedAtEpoch = 0L
    }

    private var persistJob: Job? = null
    private fun persistSoon() {
        persistJob?.cancel()
        persistJob = scope.launch {
            delay(250)
            persist()
        }
    }

    private fun persist() {
        scope.launch {
            val cur = _state.value
            if (cur.status == RunStatus.IDLE) {
                settingsRepo.setTimerSnapshot(null)
                return@launch
            }
            val json = JSONObject()
                .put("mode", cur.mode.name)
                .put("phase", cur.phase.name)
                .put("status", cur.status.name)
                .put("planned", cur.plannedMillis)
                .put("elapsedAcc", accumulatedElapsed)
                .put("runningSince", runningSinceElapsed)
                .put("lastResumeEpoch", lastResumeEpoch)
                .put("sessionStarted", sessionStartedAtEpoch)
                .put("pomodoroIndex", cur.pomodoroIndex)
                .put("intention", cur.intention)
                .put("taskId", cur.taskId ?: JSONObject.NULL)
                .put("taskTitle", cur.taskTitle ?: JSONObject.NULL)
            settingsRepo.setTimerSnapshot(json.toString())
        }
    }

    private suspend fun restore() {
        if (restored) return
        restored = true
        val raw = settingsRepo.readTimerSnapshot() ?: return
        val obj = runCatching { JSONObject(raw) }.getOrNull() ?: return
        val status = runCatching { RunStatus.valueOf(obj.getString("status")) }.getOrDefault(RunStatus.IDLE)
        val rawMode = runCatching { FocusMode.valueOf(obj.getString("mode")) }.getOrDefault(FocusMode.CUSTOM)
        val rawPhase = runCatching { Phase.valueOf(obj.getString("phase")) }.getOrDefault(Phase.CUSTOM)
        val mode = migrateFocusMode(rawMode.name)
        val phase = when {
            mode == FocusMode.COUNT_UP -> Phase.COUNT_UP
            rawPhase == Phase.COUNT_UP -> Phase.COUNT_UP
            status == RunStatus.RUNNING || status == RunStatus.PAUSED ->
                if (rawPhase.isFocus) Phase.CUSTOM else Phase.CUSTOM
            else -> Phase.CUSTOM
        }
        val planned = obj.optLong("planned", 25 * 60_000L)
        accumulatedElapsed = obj.optLong("elapsedAcc", 0L)
        runningSinceElapsed = obj.optLong("runningSince", 0L)
        lastResumeEpoch = obj.optLong("lastResumeEpoch", 0L)
        sessionStartedAtEpoch = obj.optLong("sessionStarted", 0L)
        val index = obj.optInt("pomodoroIndex", 0)
        val intention = obj.optString("intention", "")
        val taskId = if (obj.isNull("taskId")) null else obj.optLong("taskId")
        val taskTitle = if (obj.isNull("taskTitle")) null else obj.optString("taskTitle")
        val s = settingsRepo.current()
        if (status == RunStatus.RUNNING) {
            val elapsed = currentElapsed()
            if (!isCountUp(mode, phase) && elapsed >= planned) {
                _state.value = TimerUiState(
                    mode = mode,
                    phase = phase,
                    status = RunStatus.RUNNING,
                    plannedMillis = planned,
                    elapsedMillis = planned,
                    remainingMillis = 0L,
                    pomodoroIndex = index,
                    cycleTarget = s.sessionsUntilLongBreak,
                    intention = intention,
                    taskId = taskId,
                    taskTitle = taskTitle,
                )
                completeCurrent(planned)
                return
            }
            _state.value = TimerUiState(
                mode = mode,
                phase = phase,
                status = RunStatus.RUNNING,
                plannedMillis = planned,
                elapsedMillis = elapsed,
                remainingMillis = if (isCountUp(mode, phase)) 0L else (planned - elapsed).coerceAtLeast(0L),
                pomodoroIndex = index,
                cycleTarget = s.sessionsUntilLongBreak,
                intention = intention,
                taskId = taskId,
                taskTitle = taskTitle,
            )
            startForegroundService()
            if (ambient.anyAudible && phase.isFocus) ambient.start()
        } else if (status == RunStatus.PAUSED) {
            _state.value = TimerUiState(
                mode = mode,
                phase = phase,
                status = RunStatus.PAUSED,
                plannedMillis = planned,
                elapsedMillis = accumulatedElapsed,
                remainingMillis = if (isCountUp(mode, phase)) 0L else (planned - accumulatedElapsed).coerceAtLeast(0L),
                pomodoroIndex = index,
                cycleTarget = s.sessionsUntilLongBreak,
                intention = intention,
                taskId = taskId,
                taskTitle = taskTitle,
            )
            startForegroundService()
        } else {
            // IDLE or leftover COMPLETED: start screen, not a finished 00:00 ring.
            settingsRepo.setTimerSnapshot(null)
        }
    }

    private fun isCountUp(mode: FocusMode, phase: Phase) =
        mode == FocusMode.COUNT_UP || phase == Phase.COUNT_UP

    private fun startForegroundService() {
        val intent = Intent(app, FocusForegroundService::class.java).setAction(FocusForegroundService.ACTION_SYNC)
        try {
            androidx.core.content.ContextCompat.startForegroundService(app, intent)
        } catch (_: Exception) {
        }
    }

    private fun stopForegroundService() {
        val intent = Intent(app, FocusForegroundService::class.java).setAction(FocusForegroundService.ACTION_STOP)
        try {
            app.startService(intent)
        } catch (_: Exception) {
        }
    }
}
