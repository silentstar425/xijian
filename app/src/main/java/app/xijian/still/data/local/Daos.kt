package app.xijian.still.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SessionDao {
    @Insert
    suspend fun insert(entity: SessionEntity): Long

    @Update
    suspend fun update(entity: SessionEntity)

    @Query("SELECT * FROM sessions ORDER BY startedAt DESC")
    fun observeAll(): Flow<List<SessionEntity>>

    @Query("SELECT * FROM sessions WHERE startedAt >= :from AND startedAt < :to ORDER BY startedAt DESC")
    fun observeRange(from: Long, to: Long): Flow<List<SessionEntity>>

    @Query("SELECT * FROM sessions WHERE startedAt >= :from AND startedAt < :to")
    suspend fun listRange(from: Long, to: Long): List<SessionEntity>

    @Query("SELECT * FROM sessions ORDER BY startedAt DESC LIMIT :limit")
    suspend fun recent(limit: Int): List<SessionEntity>

    @Query("SELECT * FROM sessions")
    suspend fun listAll(): List<SessionEntity>

    @Query("SELECT * FROM sessions WHERE id = :id")
    suspend fun get(id: Long): SessionEntity?

    @Query(
        """
        SELECT COALESCE(SUM(durationMillis), 0) FROM sessions
        WHERE phase IN ('WORK','CUSTOM','COUNT_UP') AND startedAt >= :from AND startedAt < :to
        """,
    )
    suspend fun focusMillisIn(from: Long, to: Long): Long

    @Query("SELECT COUNT(*) FROM sessions WHERE phase IN ('WORK','CUSTOM','COUNT_UP') AND completed = 1")
    suspend fun completedFocusCount(): Int

    @Query("SELECT COALESCE(SUM(durationMillis), 0) FROM sessions WHERE phase IN ('WORK','CUSTOM','COUNT_UP')")
    suspend fun totalFocusMillis(): Long
}

@Dao
interface TaskDao {
    @Insert
    suspend fun insert(entity: TaskEntity): Long

    @Update
    suspend fun update(entity: TaskEntity)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun delete(id: Long)

    @Query(
        """
        SELECT * FROM tasks
        WHERE archived = 0 AND (isDone = 0 OR completedAt >= :startOfToday)
        ORDER BY isDone ASC, createdAt DESC
        """,
    )
    fun observeToday(startOfToday: Long): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun get(id: Long): TaskEntity?

    @Query("SELECT * FROM tasks ORDER BY createdAt ASC")
    suspend fun listAll(): List<TaskEntity>
}

@Dao
interface UnlockDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entity: UnlockEntity): Long

    @Query("SELECT * FROM unlocks ORDER BY unlockedAt DESC")
    fun observeAll(): Flow<List<UnlockEntity>>

    @Query("SELECT * FROM unlocks")
    suspend fun all(): List<UnlockEntity>

    @Query("SELECT key FROM unlocks")
    suspend fun keys(): List<String>

    @Query("UPDATE unlocks SET unlockedAt = :at WHERE key = :key AND unlockedAt > :at")
    suspend fun keepEarlier(key: String, at: Long)
}
