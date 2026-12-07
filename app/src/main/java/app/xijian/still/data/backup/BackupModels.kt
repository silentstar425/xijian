package app.xijian.still.data.backup

/** Versioned 息间 backup document (format "xijian-backup"). */
data class BackupDocument(
    val format: String = FORMAT,
    val version: Int = VERSION,
    val exportedAt: String,
    val app: String = APP_NAME,
    val packageName: String = PACKAGE_ID,
    val payload: BackupPayload,
    val checksum: String,
) {
    companion object {
        const val FORMAT = "xijian-backup"
        const val VERSION = 1
        const val APP_NAME = "息间"
        const val PACKAGE_ID = "app.xijian.still"
    }
}

data class BackupPayload(
    val sessions: List<BackupSession>,
    val tasks: List<BackupTask>,
    val unlocks: List<BackupUnlock>,
    val preferences: BackupPreferences,
)

data class BackupSession(
    val startedAt: Long,
    val endedAt: Long,
    val durationMillis: Long,
    val plannedMillis: Long,
    val phase: String,
    val mode: String,
    val completed: Boolean,
    val taskRef: Long?,
    val intention: String?,
    val note: String?,
) {
    fun dedupeKey(): String =
        listOf(startedAt, endedAt, durationMillis, plannedMillis, mode, completed).joinToString("|")
}

data class BackupTask(
    val ref: Long,
    val title: String,
    val tag: String,
    val estimatedSessions: Int,
    val completedSessions: Int,
    val focusMillis: Long,
    val isDone: Boolean,
    val createdAt: Long,
    val completedAt: Long?,
    val archived: Boolean,
) {
    fun matchKey(): String = "$title\u0000$tag\u0000$createdAt"
}

data class BackupUnlock(
    val key: String,
    val unlockedAt: Long,
)

data class BackupPreferences(
    val workMinutes: Int,
    val shortBreakMinutes: Int,
    val longBreakMinutes: Int,
    val sessionsUntilLongBreak: Int,
    val autoStartNext: Boolean,
    val soundEnabled: Boolean,
    val hapticEnabled: Boolean,
    val chimeEnabled: Boolean,
    val themeId: String,
    val darkMode: String,
    val reduceMotion: Boolean,
    val dailyGoalMinutes: Int,
    val timerStyle: String,
    val onboardingComplete: Boolean,
    val breathingEnabled: Boolean,
    val presets: List<Int>,
    val customMinutes: Int,
    val ambientVolumes: Map<String, Float>,
    val ambientPicks: Map<String, String>,
    val lastMode: String,
    val bestStreak: Int,
)

data class BackupExportSummary(
    val sessionCount: Int,
    val taskCount: Int,
    val unlockCount: Int,
    val focusMillis: Long,
    val earliestStartedAt: Long?,
    val latestStartedAt: Long?,
)

data class BackupPreview(
    val document: BackupDocument,
    val sessionCount: Int,
    val taskCount: Int,
    val unlockCount: Int,
    val focusMillis: Long,
    val earliestStartedAt: Long?,
    val latestStartedAt: Long?,
)

data class BackupMergeResult(
    val sessionsAdded: Int,
    val sessionsSkipped: Int,
    val tasksAdded: Int,
    val tasksMatched: Int,
    val unlocksAdded: Int,
    val unlocksUpdated: Int,
)
