package app.xijian.still.data.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class BackupCodecTest {

    @Test
    fun dedupeKeyIgnoresIntentionAndNote() {
        val a = BackupSession(1, 2, 3, 4, "CUSTOM", "CUSTOM", true, null, "A", "n1")
        val b = BackupSession(1, 2, 3, 4, "CUSTOM", "CUSTOM", true, null, "B", "n2")
        assertEquals(a.dedupeKey(), b.dedupeKey())
        val c = BackupSession(1, 2, 3, 5, "CUSTOM", "CUSTOM", true, null, "A", "n1")
        assertNotEquals(a.dedupeKey(), c.dedupeKey())
    }

    @Test
    fun taskMatchKeyUsesTitleTagCreatedAt() {
        val a = BackupTask(1, "写报告", "工作", 3, 1, 1000, false, 99, null, false)
        val b = BackupTask(9, "写报告", "工作", 1, 0, 0, true, 99, null, true)
        assertEquals(a.matchKey(), b.matchKey())
        val c = BackupTask(1, "写报告", "学习", 3, 1, 1000, false, 99, null, false)
        assertNotEquals(a.matchKey(), c.matchKey())
    }

    @Test
    fun summarizeCountsFocusMillisOnly() {
        val prefs = BackupPreferences(
            workMinutes = 25,
            shortBreakMinutes = 5,
            longBreakMinutes = 15,
            sessionsUntilLongBreak = 4,
            autoStartNext = false,
            soundEnabled = true,
            hapticEnabled = true,
            chimeEnabled = true,
            themeId = "grove",
            darkMode = "light",
            reduceMotion = false,
            dailyGoalMinutes = 120,
            timerStyle = "ring",
            onboardingComplete = true,
            breathingEnabled = false,
            presets = listOf(15, 25),
            customMinutes = 25,
            ambientVolumes = emptyMap(),
            ambientPicks = emptyMap(),
            lastMode = "CUSTOM",
            bestStreak = 0,
        )
        val payload = BackupPayload(
            sessions = listOf(
                BackupSession(1, 2, 60_000, 60_000, "CUSTOM", "CUSTOM", true, null, null, null),
                BackupSession(3, 4, 30_000, 0, "SHORT_BREAK", "POMODORO", true, null, null, null),
                BackupSession(5, 6, 90_000, 90_000, "COUNT_UP", "COUNT_UP", true, null, null, null),
            ),
            tasks = emptyList(),
            unlocks = emptyList(),
            preferences = prefs,
        )
        val summary = BackupCodec.summarize(payload)
        assertEquals(3, summary.sessionCount)
        assertEquals(150_000L, summary.focusMillis)
        assertEquals(1L, summary.earliestStartedAt)
        assertEquals(5L, summary.latestStartedAt)
    }

    @Test
    fun suggestedFileNameUsesStamp() {
        val name = suggestedBackupFileName(1_733_541_600_000L) // fixed millis
        assertEquals(true, name.startsWith("息间备份-"))
        assertEquals(true, name.endsWith(".json"))
    }
}
