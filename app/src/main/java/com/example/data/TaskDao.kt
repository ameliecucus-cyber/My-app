package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks ORDER BY isCompleted ASC, CASE WHEN dueAtMillis IS NULL THEN 1 ELSE 0 END ASC, dueAtMillis ASC, createdAtMillis DESC")
    fun observeAllTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE isCompleted = 0 AND dueAtMillis IS NOT NULL AND reminderMinutesBefore >= 0")
    suspend fun getActiveTasksWithReminders(): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE id = :id LIMIT 1")
    suspend fun getTaskById(id: Long): TaskEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: TaskEntity): Long

    @Update
    suspend fun updateTask(task: TaskEntity)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteTaskById(id: Long)

    @Query("UPDATE tasks SET isCompleted = :completed, completedAtMillis = :completedAtMillis WHERE id = :id")
    suspend fun setTaskCompleted(id: Long, completed: Boolean, completedAtMillis: Long?)

    @Query("UPDATE tasks SET dueAtMillis = :dueAtMillis, reminderMinutesBefore = :reminderMinutesBefore WHERE id = :id")
    suspend fun updateTaskDeadline(id: Long, dueAtMillis: Long?, reminderMinutesBefore: Int)

    @Query("DELETE FROM tasks WHERE isCompleted = 1")
    suspend fun deleteCompletedTasks()
}
