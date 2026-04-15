package com.cyril.pingpoint.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.cyril.pingpoint.data.local.entity.TaskEntity
import com.cyril.pingpoint.data.local.entity.TaskPlaceCrossRef
import com.cyril.pingpoint.data.local.entity.TaskStatus
import com.cyril.pingpoint.data.local.relations.TaskWithPlaces
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {

    // ---------- Inserts ----------
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertTask(task: TaskEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTaskPlaceCrossRefs(refs: List<TaskPlaceCrossRef>)

    /**
     * Create task + assign to many places atomically.
     */
    @Transaction
    suspend fun createTaskWithPlaces(task: TaskEntity, placeIds: List<String>) {
        insertTask(task)

        if (placeIds.isNotEmpty()) {
            val refs = placeIds.distinct().map { pid ->
                TaskPlaceCrossRef(taskId = task.id, placeId = pid)
            }
            insertTaskPlaceCrossRefs(refs)
        }
    }

    // ---------- Updates ----------
    @Query(
        """
        UPDATE tasks
        SET status = :status,
            completedAt = :completedAt
        WHERE id = :taskId
        """
    )
    suspend fun updateTaskCompletion(taskId: String, status: TaskStatus, completedAt: Long?)

    suspend fun markTaskCompleted(taskId: String, completedAt: Long) {
        updateTaskCompletion(taskId, TaskStatus.COMPLETED, completedAt)
    }

    suspend fun markTaskActive(taskId: String) {
        updateTaskCompletion(taskId, TaskStatus.ACTIVE, null)
    }

    // Optional: update title/description later
    @Query(
        """
        UPDATE tasks
        SET title = :title,
            description = :description
        WHERE id = :taskId
        """
    )
    suspend fun updateTaskDetails(taskId: String, title: String, description: String?)

    // ---------- Deletes (local-only) ----------
    @Query("DELETE FROM task_place_cross_ref WHERE taskId = :taskId")
    suspend fun deleteAllPlaceAssignmentsForTask(taskId: String)

    @Query("DELETE FROM tasks WHERE id = :taskId")
    suspend fun deleteTask(taskId: String)

    @Transaction
    suspend fun deleteTaskAndAssignments(taskId: String) {
        deleteAllPlaceAssignmentsForTask(taskId)
        deleteTask(taskId)
    }

    // ---------- Queries ----------


    @Query(
        """
    SELECT t.id
    FROM tasks t
    INNER JOIN task_place_cross_ref x
        ON x.taskId = t.id
    WHERE x.placeId = :placeId
      AND t.status = :activeStatus
    ORDER BY t.createdAt DESC
    """
    )
    suspend fun getActiveTaskIdsForPlace(
        placeId: String,
        activeStatus: TaskStatus = TaskStatus.ACTIVE
    ): List<String>
    /**
     * For geofence enter: active tasks assigned to the place.
     */
    @Query(
        """
        SELECT t.*
        FROM tasks t
        INNER JOIN task_place_cross_ref x
            ON x.taskId = t.id
        WHERE x.placeId = :placeId
          AND t.status = :activeStatus
        ORDER BY t.createdAt DESC
        """
    )
    suspend fun getActiveTasksForPlace(
        placeId: String,
        activeStatus: TaskStatus = TaskStatus.ACTIVE
    ): List<TaskEntity>

    @Query(
        """
    SELECT COUNT(*)
    FROM tasks t
    INNER JOIN task_place_cross_ref x
        ON x.taskId = t.id
    WHERE x.placeId = :placeId
      AND t.status = :activeStatus
    """
    )
    suspend fun countActiveTasksForPlace(
        placeId: String,
        activeStatus: TaskStatus = TaskStatus.ACTIVE
    ): Int

    // If you also want global tasks to show on enter, use this variant:
    @Query(
        """
        SELECT DISTINCT t.*
        FROM tasks t
        LEFT JOIN task_place_cross_ref x
            ON x.taskId = t.id
        WHERE t.status = :activeStatus
          AND (x.placeId = :placeId OR x.placeId IS NULL)
        ORDER BY t.createdAt DESC
        """
    )
    suspend fun getActiveTasksForPlaceIncludingGlobal(
        placeId: String,
        activeStatus: TaskStatus = TaskStatus.ACTIVE
    ): List<TaskEntity>

    // Observe tasks list (for a Tasks screen later)
    @Query("SELECT * FROM tasks ORDER BY createdAt DESC")
    fun observeAllTasks(): Flow<List<TaskEntity>>

    @Transaction
    @Query("SELECT * FROM tasks WHERE id = :taskId LIMIT 1")
    suspend fun getTaskWithPlaces(taskId: String): TaskWithPlaces?

    @Query(
        """
        SELECT *
        FROM tasks
        WHERE status = :activeStatus
        ORDER BY createdAt DESC
        """
    )
    fun observeActiveTasks(
        activeStatus: TaskStatus = TaskStatus.ACTIVE
    ): Flow<List<TaskEntity>>

    @Query(
        """
        SELECT t.*
        FROM tasks t
        INNER JOIN task_place_cross_ref x
            ON x.taskId = t.id
        WHERE x.placeId = :placeId
          AND t.status = :activeStatus
        ORDER BY t.createdAt DESC
        """
    )
    fun observeActiveTasksForPlace(
        placeId: String,
        activeStatus: TaskStatus = TaskStatus.ACTIVE
    ): Flow<List<TaskEntity>>


}