package app.xijian.still.data.repo

import app.xijian.still.data.local.AppDatabase
import app.xijian.still.data.local.SessionEntity
import app.xijian.still.data.local.TaskEntity
import app.xijian.still.data.local.UnlockEntity
import app.xijian.still.domain.FocusMode
import app.xijian.still.domain.InsightSnapshot
import app.xijian.still.domain.Phase
import app.xijian.still.domain.SessionRecord
import app.xijian.still.domain.DayInsight
import app.xijian.still.domain.TaskItem
import app.xijian.still.domain.TimeUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.time.LocalDate

class FocusRepository(private val db: AppDatabase) {

    fun observeTodayTasks(now: Long = System.currentTimeMillis()): Flow<List<TaskItem>> {
        val start = TimeUtils.startOfToday(now)
        return db.tasks().observeToday(start).map { list -> list.map { it.toItem() } }
    }

    fun observeSessions(): Flow<List<SessionRecord>> =
        db.sessions().observeAll().map { list -> list.map { it.toRecord() } }

    fun observeUnlocks(): Flow<List<String>> =
        db.unlocks().observeAll().map { list -> list.map { it.key } }

    fun observeInsights(dailyGoalMinutes: Int): Flow<InsightSnapshot> {
        return combine(observeSessions(), observeUnlocks()) { sessions, _ ->
            buildInsights(sessions, dailyGoalMinutes)
        }
    }

    suspend fun addTask(title: String, tag: String, estimated: Int): Long {
        val now = System.currentTimeMillis()
        return db.tasks().insert(
            TaskEntity(
                title = title.trim(),
                tag = tag,
                estimatedSessions = estimated.coerceIn(1, 12),
                completedSessions = 0,
                focusMillis = 0L,
                isDone = false,
                createdAt = now,
                completedAt = null,
                archived = false,
            ),
        )
    }

    suspend fun updateTask(item: TaskItem) {
        val existing = db.tasks().get(item.id) ?: return
        db.tasks().update(
            existing.copy(
                title = item.title,
                tag = item.tag,
                estimatedSessions = item.estimatedSessions,
                completedSessions = item.completedSessions,
                focusMillis = item.focusMillis,
                isDone = item.isDone,
                completedAt = item.completedAt,
                archived = item.isDone && item.completedAt != null && false,
            ),
        )
    }

    suspend fun setTaskDone(id: Long, done: Boolean) {
        val existing = db.tasks().get(id) ?: return
        db.tasks().update(
            existing.copy(
                isDone = done,
                completedAt = if (done) System.currentTimeMillis() else null,
            ),
        )
    }

    suspend fun deleteTask(id: Long) {
        db.tasks().delete(id)
    }

    suspend fun taskById(id: Long): TaskItem? = db.tasks().get(id)?.toItem()

    suspend fun addFocusToTask(id: Long, millis: Long, incrementSession: Boolean) {
        val existing = db.tasks().get(id) ?: return
        val sessions = existing.completedSessions + if (incrementSession) 1 else 0
        db.tasks().update(
            existing.copy(
                focusMillis = existing.focusMillis + millis,
                completedSessions = sessions,
            ),
        )
    }

    suspend fun saveSession(
        startedAt: Long,
        endedAt: Long,
        durationMillis: Long,
        plannedMillis: Long,
        phase: Phase,
        mode: FocusMode,
        completed: Boolean,
        taskId: Long?,
        intention: String?,
        note: String? = null,
    ): Long {
        return db.sessions().insert(
            SessionEntity(
                startedAt = startedAt,
                endedAt = endedAt,
                durationMillis = durationMillis.coerceAtLeast(0L),
                plannedMillis = plannedMillis,
                phase = phase.name,
                mode = mode.name,
                completed = completed,
                taskId = taskId,
                intention = intention?.takeIf { it.isNotBlank() },
                note = note,
            ),
        )
    }

    suspend fun appendNote(id: Long, note: String) {
        val existing = db.sessions().get(id) ?: return
        db.sessions().update(existing.copy(note = note.trim().ifBlank { null }))
    }

    suspend fun allSessions(): List<SessionRecord> =
        db.sessions().listAll().map { it.toRecord() }

    suspend fun unlock(key: String): Boolean {
        val row = db.unlocks().insert(UnlockEntity(key, System.currentTimeMillis()))
        return row > 0L
    }

    suspend fun unlockedKeys(): Set<String> = db.unlocks().keys().toSet()

    fun buildInsights(sessions: List<SessionRecord>, dailyGoalMinutes: Int, now: Long = System.currentTimeMillis()): InsightSnapshot {
        val zone = TimeUtils.zone()
        val todayStart = TimeUtils.startOfToday(now)
        val weekStart = TimeUtils.startOfWeek(now)
        val monthStart = TimeUtils.startOfMonth(now)
        val tomorrow = todayStart + 24L * 60 * 60 * 1000
        val focus = sessions.filter { it.phase.isFocus }
        fun sum(from: Long, to: Long) =
            focus.filter { it.startedAt in from until to }.sumOf { it.durationMillis }

        val todayMillis = sum(todayStart, tomorrow)
        val weekMillis = sum(weekStart, tomorrow)
        val monthMillis = sum(monthStart, tomorrow)
        val totalMillis = focus.sumOf { it.durationMillis }
        val todaySessions = focus.count { it.startedAt in todayStart until tomorrow }
        val completedFocus = focus.count { it.completed }

        val today = java.time.Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val weekDaily = (0..6).map { i ->
            val monday = today.minusDays((today.dayOfWeek.value - 1).toLong())
            val day = monday.plusDays(i.toLong())
            val from = TimeUtils.startOfDay(day)
            DayInsight(TimeUtils.dayKey(day), sum(from, TimeUtils.endOfDay(day)), focus.count { it.startedAt in from until TimeUtils.endOfDay(day) })
        }

        val heatmapStart = today.minusDays(19 * 7L + (today.dayOfWeek.value - 1).toLong())
        val heatmap = generateSequence(heatmapStart) { it.plusDays(1) }
            .takeWhile { !it.isAfter(today) }
            .map { day ->
                val from = TimeUtils.startOfDay(day)
                DayInsight(TimeUtils.dayKey(day), sum(from, TimeUtils.endOfDay(day)), 0)
            }
            .toList()

        val daysWithFocus = focus
            .filter { it.completed || it.durationMillis >= 60_000L }
            .map { TimeUtils.dayKey(it.startedAt) }
            .toSet()
        val streak = computeStreak(daysWithFocus, today)
        val best = computeBestStreak(daysWithFocus)

        val recent = sessions.sortedByDescending { it.startedAt }.take(30)

        return InsightSnapshot(
            todayMillis = todayMillis,
            weekMillis = weekMillis,
            monthMillis = monthMillis,
            totalMillis = totalMillis,
            todayGoalMillis = dailyGoalMinutes.coerceAtLeast(0) * 60_000L,
            streak = streak,
            bestStreak = best,
            todaySessions = todaySessions,
            completedFocusCount = completedFocus,
            weekDaily = weekDaily,
            heatmap = heatmap,
            recent = recent,
        )
    }

    private fun computeStreak(days: Set<String>, today: LocalDate): Int {
        var cursor = today
        // If today has no session yet, start from yesterday (streak still alive)
        if (TimeUtils.dayKey(cursor) !in days) {
            cursor = cursor.minusDays(1)
        }
        var n = 0
        while (TimeUtils.dayKey(cursor) in days) {
            n++
            cursor = cursor.minusDays(1)
        }
        return n
    }

    private fun computeBestStreak(days: Set<String>): Int {
        if (days.isEmpty()) return 0
        val sorted = days.map { LocalDate.parse(it) }.sorted()
        var best = 1
        var run = 1
        for (i in 1 until sorted.size) {
            if (sorted[i] == sorted[i - 1].plusDays(1)) {
                run++
                if (run > best) best = run
            } else if (sorted[i] != sorted[i - 1]) {
                run = 1
            }
        }
        return best
    }
}

private fun SessionEntity.toRecord() = SessionRecord(
    id = id,
    startedAt = startedAt,
    endedAt = endedAt,
    durationMillis = durationMillis,
    plannedMillis = plannedMillis,
    phase = runCatching { Phase.valueOf(phase) }.getOrDefault(Phase.WORK),
    mode = runCatching { FocusMode.valueOf(mode) }.getOrDefault(FocusMode.POMODORO),
    completed = completed,
    taskId = taskId,
    intention = intention,
    note = note,
)

private fun TaskEntity.toItem() = TaskItem(
    id = id,
    title = title,
    tag = tag,
    estimatedSessions = estimatedSessions,
    completedSessions = completedSessions,
    focusMillis = focusMillis,
    isDone = isDone,
    createdAt = createdAt,
    completedAt = completedAt,
)
