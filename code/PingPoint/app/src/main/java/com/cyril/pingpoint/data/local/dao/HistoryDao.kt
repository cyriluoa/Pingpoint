package com.cyril.pingpoint.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.cyril.pingpoint.data.local.entity.HistoryEventEntity

@Dao
interface HistoryDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(event: HistoryEventEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(events: List<HistoryEventEntity>)

    @Query("SELECT * FROM history_events ORDER BY createdAt DESC")
    suspend fun getAll(): List<HistoryEventEntity>

    @Query("DELETE FROM history_events WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM history_events")
    suspend fun clear()
}