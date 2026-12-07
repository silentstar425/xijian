package app.xijian.still.domain

enum class FocusMode { POMODORO, CUSTOM, COUNT_UP }

/** Keep POMODORO in the enum so old Room rows still deserialize. It is no longer startable. */
fun migrateFocusMode(name: String?): FocusMode = when (name) {
    "COUNT_UP" -> FocusMode.COUNT_UP
    else -> FocusMode.CUSTOM
}

enum class Phase {
    WORK, SHORT_BREAK, LONG_BREAK, CUSTOM, COUNT_UP;

    val isFocus: Boolean
        get() = this == WORK || this == CUSTOM || this == COUNT_UP

    val isBreak: Boolean
        get() = this == SHORT_BREAK || this == LONG_BREAK

    val label: String
        get() = when (this) {
            WORK -> "专注"
            SHORT_BREAK -> "短休"
            LONG_BREAK -> "长休"
            CUSTOM -> "倒计时"
            COUNT_UP -> "正计时"
        }
}

enum class RunStatus { IDLE, RUNNING, PAUSED, COMPLETED }

data class CompletedSession(
    val dbId: Long,
    val durationMillis: Long,
    val plannedMillis: Long,
    val phase: Phase,
    val mode: FocusMode,
    val completed: Boolean,
    val intention: String,
    val taskId: Long?,
    val unlockedKeys: List<String> = emptyList(),
)

data class TimerUiState(
    val mode: FocusMode = FocusMode.CUSTOM,
    val phase: Phase = Phase.CUSTOM,
    val status: RunStatus = RunStatus.IDLE,
    val plannedMillis: Long = 25L * 60_000L,
    val elapsedMillis: Long = 0L,
    val remainingMillis: Long = 25L * 60_000L,
    val pomodoroIndex: Int = 0,
    val cycleTarget: Int = 4,
    val intention: String = "",
    val taskId: Long? = null,
    val taskTitle: String? = null,
    val lastCompleted: CompletedSession? = null,
    val pendingNext: Phase? = null,
    val awaitingConfirmation: Boolean = false,
) {
    val isCountUp: Boolean
        get() = mode == FocusMode.COUNT_UP || phase == Phase.COUNT_UP

    val isActive: Boolean
        get() = status == RunStatus.RUNNING || status == RunStatus.PAUSED

    val progress: Float
        get() = if (isCountUp || plannedMillis <= 0L) {
            0f
        } else {
            (elapsedMillis.toFloat() / plannedMillis.toFloat()).coerceIn(0f, 1f)
        }

    val displayMillis: Long
        get() = if (isCountUp) elapsedMillis else remainingMillis.coerceAtLeast(0L)
}

data class TaskItem(
    val id: Long,
    val title: String,
    val tag: String,
    val estimatedSessions: Int,
    val completedSessions: Int,
    val focusMillis: Long,
    val isDone: Boolean,
    val createdAt: Long,
    val completedAt: Long?,
)

data class AchievementDef(
    val key: String,
    val title: String,
    val subtitle: String,
)

object Achievements {
    val all: List<AchievementDef> = listOf(
        AchievementDef("first", "初见", "完成第一次专注"),
        AchievementDef("days7", "七日", "连续七天，都留下了痕迹"),
        AchievementDef("hours10", "层积", "累计专注满十小时"),
        AchievementDef("dawn", "晨光", "在清晨六点前开始，并完成一段"),
        AchievementDef("hundred", "百次", "完成一百段专注"),
        AchievementDef("night", "夜阑", "在二十三点后安静地完成一段"),
        AchievementDef("goal", "满愿", "第一次达到当日目标"),
        AchievementDef("days30", "三十日", "连续三十天"),
    )
}

data class DayInsight(
    val dayKey: String,
    val focusMillis: Long,
    val sessionCount: Int,
)

data class InsightSnapshot(
    val todayMillis: Long,
    val weekMillis: Long,
    val monthMillis: Long,
    val totalMillis: Long,
    val todayGoalMillis: Long,
    val streak: Int,
    val bestStreak: Int,
    val todaySessions: Int,
    val completedFocusCount: Int,
    val weekDaily: List<DayInsight>,
    val heatmap: List<DayInsight>,
    val recent: List<SessionRecord>,
)

data class SessionRecord(
    val id: Long,
    val startedAt: Long,
    val endedAt: Long,
    val durationMillis: Long,
    val plannedMillis: Long,
    val phase: Phase,
    val mode: FocusMode,
    val completed: Boolean,
    val taskId: Long?,
    val intention: String?,
    val note: String?,
)
