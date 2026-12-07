package app.xijian.still.data.backup

import android.content.Context
import android.net.Uri
import app.xijian.still.data.local.AppDatabase
import app.xijian.still.data.local.SessionEntity
import app.xijian.still.data.local.TaskEntity
import app.xijian.still.data.local.UnlockEntity
import app.xijian.still.data.prefs.AppSettings
import app.xijian.still.data.prefs.SettingsRepository
import app.xijian.still.ui.theme.migrateThemeId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

class BackupRepository(
    private val context: Context,
    private val db: AppDatabase,
    private val settings: SettingsRepository,
) {
    private val app = context.applicationContext

    suspend fun buildDocument(): BackupDocument = withContext(Dispatchers.IO) {
        val payload = collectPayload()
        val exportedAt = DateTimeFormatter.ISO_OFFSET_DATE_TIME
            .withZone(ZoneOffset.systemDefault())
            .format(Instant.now())
        BackupCodec.withChecksum(exportedAt, payload)
    }

    suspend fun exportTo(uri: Uri): Result<BackupExportSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val document = buildDocument()
            val text = BackupCodec.encode(document)
            app.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(text.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: error("无法写入所选位置。")
            BackupCodec.summarize(document.payload)
        }
    }

    suspend fun previewFrom(uri: Uri): Result<BackupPreview> = withContext(Dispatchers.IO) {
        runCatching {
            val text = readUriText(uri)
            val document = BackupCodec.decode(text)
            BackupCodec.previewOf(document)
        }.recoverCatching { e ->
            when (e) {
                is BackupFormatException -> throw e
                else -> throw BackupFormatException(e.message ?: "无法读取这份备份。")
            }
        }
    }

    suspend fun importConfirmed(document: BackupDocument): Result<BackupMergeResult> =
        withContext(Dispatchers.IO) {
            runCatching { merge(document.payload) }
        }

    private fun readUriText(uri: Uri): String {
        val stream = app.contentResolver.openInputStream(uri)
            ?: throw BackupFormatException("无法打开所选文件。")
        return stream.use { it.readBytes().toString(Charsets.UTF_8) }
    }

    private suspend fun collectPayload(): BackupPayload {
        val sessions = db.sessions().listAll().map { s ->
            BackupSession(
                startedAt = s.startedAt,
                endedAt = s.endedAt,
                durationMillis = s.durationMillis,
                plannedMillis = s.plannedMillis,
                phase = s.phase,
                mode = s.mode,
                completed = s.completed,
                taskRef = s.taskId,
                intention = s.intention,
                note = s.note,
            )
        }
        val tasks = db.tasks().listAll().map { t ->
            BackupTask(
                ref = t.id,
                title = t.title,
                tag = t.tag,
                estimatedSessions = t.estimatedSessions,
                completedSessions = t.completedSessions,
                focusMillis = t.focusMillis,
                isDone = t.isDone,
                createdAt = t.createdAt,
                completedAt = t.completedAt,
                archived = t.archived,
            )
        }
        val unlocks = db.unlocks().all().map { u ->
            BackupUnlock(key = u.key, unlockedAt = u.unlockedAt)
        }
        val prefs = settings.current().toBackupPreferences()
        return BackupPayload(sessions, tasks, unlocks, prefs)
    }

    private suspend fun merge(payload: BackupPayload): BackupMergeResult {
        val existingSessions = db.sessions().listAll()
        val existingKeys = existingSessions.map {
            BackupSession(
                startedAt = it.startedAt,
                endedAt = it.endedAt,
                durationMillis = it.durationMillis,
                plannedMillis = it.plannedMillis,
                phase = it.phase,
                mode = it.mode,
                completed = it.completed,
                taskRef = it.taskId,
                intention = it.intention,
                note = it.note,
            ).dedupeKey()
        }.toHashSet()

        val existingTasks = db.tasks().listAll()
        val matchToId = existingTasks.associateBy(
            { BackupTask(it.id, it.title, it.tag, it.estimatedSessions, it.completedSessions, it.focusMillis, it.isDone, it.createdAt, it.completedAt, it.archived).matchKey() },
            { it.id },
        ).toMutableMap()

        var tasksAdded = 0
        var tasksMatched = 0
        val refMap = mutableMapOf<Long, Long>()
        for (task in payload.tasks) {
            val key = task.matchKey()
            val existingId = matchToId[key]
            if (existingId != null) {
                refMap[task.ref] = existingId
                tasksMatched++
            } else {
                val newId = db.tasks().insert(
                    TaskEntity(
                        title = task.title,
                        tag = task.tag,
                        estimatedSessions = task.estimatedSessions.coerceIn(1, 12),
                        completedSessions = task.completedSessions.coerceAtLeast(0),
                        focusMillis = task.focusMillis.coerceAtLeast(0L),
                        isDone = task.isDone,
                        createdAt = task.createdAt,
                        completedAt = task.completedAt,
                        archived = task.archived,
                    ),
                )
                refMap[task.ref] = newId
                matchToId[key] = newId
                tasksAdded++
            }
        }

        var sessionsAdded = 0
        var sessionsSkipped = 0
        for (session in payload.sessions) {
            if (session.dedupeKey() in existingKeys) {
                sessionsSkipped++
                continue
            }
            val mappedTask = session.taskRef?.let { refMap[it] }
            db.sessions().insert(
                SessionEntity(
                    startedAt = session.startedAt,
                    endedAt = session.endedAt,
                    durationMillis = session.durationMillis.coerceAtLeast(0L),
                    plannedMillis = session.plannedMillis,
                    phase = session.phase,
                    mode = session.mode,
                    completed = session.completed,
                    taskId = mappedTask,
                    intention = session.intention?.takeIf { it.isNotBlank() },
                    note = session.note,
                ),
            )
            existingKeys += session.dedupeKey()
            sessionsAdded++
        }

        val knownUnlocks = db.unlocks().all().associate { it.key to it.unlockedAt }
        var unlocksAdded = 0
        var unlocksUpdated = 0
        for (unlock in payload.unlocks) {
            val existing = knownUnlocks[unlock.key]
            if (existing == null) {
                db.unlocks().insert(UnlockEntity(unlock.key, unlock.unlockedAt))
                unlocksAdded++
            } else if (unlock.unlockedAt < existing) {
                db.unlocks().keepEarlier(unlock.key, unlock.unlockedAt)
                unlocksUpdated++
            }
        }

        applyPreferences(payload.preferences)
        return BackupMergeResult(
            sessionsAdded = sessionsAdded,
            sessionsSkipped = sessionsSkipped,
            tasksAdded = tasksAdded,
            tasksMatched = tasksMatched,
            unlocksAdded = unlocksAdded,
            unlocksUpdated = unlocksUpdated,
        )
    }

    private suspend fun applyPreferences(p: BackupPreferences) {
        settings.update { cur ->
            cur.copy(
                workMinutes = p.workMinutes.coerceIn(1, 180),
                shortBreakMinutes = p.shortBreakMinutes.coerceIn(1, 60),
                longBreakMinutes = p.longBreakMinutes.coerceIn(1, 60),
                sessionsUntilLongBreak = p.sessionsUntilLongBreak.coerceIn(1, 12),
                autoStartNext = p.autoStartNext,
                soundEnabled = p.soundEnabled,
                hapticEnabled = p.hapticEnabled,
                chimeEnabled = p.chimeEnabled,
                themeId = migrateThemeId(p.themeId),
                darkMode = p.darkMode.ifBlank { cur.darkMode },
                reduceMotion = p.reduceMotion,
                dailyGoalMinutes = p.dailyGoalMinutes.coerceIn(15, 480),
                timerStyle = if (p.timerStyle == "minimal") "minimal" else "ring",
                onboardingComplete = cur.onboardingComplete || p.onboardingComplete,
                breathingEnabled = p.breathingEnabled,
                presets = p.presets.filter { it in 5..120 }.ifEmpty { cur.presets },
                customMinutes = p.customMinutes.coerceIn(5, 120),
                ambientVolumes = p.ambientVolumes,
                ambientPicks = p.ambientPicks,
                lastMode = p.lastMode.ifBlank { cur.lastMode },
                bestStreak = maxOf(cur.bestStreak, p.bestStreak),
            )
        }
    }
}

fun AppSettings.toBackupPreferences(): BackupPreferences = BackupPreferences(
    workMinutes = workMinutes,
    shortBreakMinutes = shortBreakMinutes,
    longBreakMinutes = longBreakMinutes,
    sessionsUntilLongBreak = sessionsUntilLongBreak,
    autoStartNext = autoStartNext,
    soundEnabled = soundEnabled,
    hapticEnabled = hapticEnabled,
    chimeEnabled = chimeEnabled,
    themeId = themeId,
    darkMode = darkMode,
    reduceMotion = reduceMotion,
    dailyGoalMinutes = dailyGoalMinutes,
    timerStyle = timerStyle,
    onboardingComplete = onboardingComplete,
    breathingEnabled = breathingEnabled,
    presets = presets,
    customMinutes = customMinutes,
    ambientVolumes = ambientVolumes,
    ambientPicks = ambientPicks,
    lastMode = lastMode,
    bestStreak = bestStreak,
)

fun suggestedBackupFileName(nowMillis: Long = System.currentTimeMillis()): String {
    val local = Instant.ofEpochMilli(nowMillis).atZone(ZoneOffset.systemDefault())
    val stamp = DateTimeFormatter.ofPattern("yyyyMMdd-HHmm").format(local)
    return "息间备份-$stamp.json"
}
