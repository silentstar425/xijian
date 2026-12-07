package app.xijian.still.domain

import app.xijian.still.data.prefs.SettingsRepository
import app.xijian.still.data.repo.FocusRepository
import java.time.Instant

object AchievementTracker {
    suspend fun evaluateAndUnlock(
        repository: FocusRepository,
        settings: SettingsRepository,
    ): List<String> {
        val sessions = repository.allSessions()
        val prefs = settings.current()
        val insights = repository.buildInsights(sessions, prefs.dailyGoalMinutes)
        val already = repository.unlockedKeys()
        val candidates = mutableSetOf<String>()
        if (insights.completedFocusCount >= 1) candidates += "first"
        if (insights.streak >= 7) candidates += "days7"
        if (insights.streak >= 30) candidates += "days30"
        if (insights.totalMillis >= 10L * 60L * 60L * 1000L) candidates += "hours10"
        if (insights.completedFocusCount >= 100) candidates += "hundred"
        if (insights.todayGoalMillis > 0L && insights.todayMillis >= insights.todayGoalMillis) {
            candidates += "goal"
        }
        val last = sessions
            .filter { it.phase.isFocus && it.completed }
            .maxByOrNull { it.endedAt }
        if (last != null) {
            val zone = TimeUtils.zone()
            val startHour = Instant.ofEpochMilli(last.startedAt).atZone(zone).hour
            val endHour = Instant.ofEpochMilli(last.endedAt).atZone(zone).hour
            if (startHour < 6) candidates += "dawn"
            if (endHour >= 23) candidates += "night"
        }
        val newly = mutableListOf<String>()
        for (key in candidates) {
            if (key !in already && repository.unlock(key)) {
                newly += key
            }
        }
        if (insights.bestStreak > prefs.bestStreak) {
            settings.update { it.copy(bestStreak = insights.bestStreak) }
        }
        return newly
    }
}
