package app.xijian.still.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sessions")
data class SessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startedAt: Long,
    val endedAt: Long,
    val durationMillis: Long,
    val plannedMillis: Long,
    val phase: String,
    val mode: String,
    val completed: Boolean,
    val taskId: Long?,
    val intention: String?,
    val note: String?,
)

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val tag: String,
    val estimatedSessions: Int,
    val completedSessions: Int,
    val focusMillis: Long,
    val isDone: Boolean,
    val createdAt: Long,
    val completedAt: Long?,
    val archived: Boolean = false,
)

@Entity(tableName = "unlocks")
data class UnlockEntity(
    @PrimaryKey val key: String,
    val unlockedAt: Long,
)
