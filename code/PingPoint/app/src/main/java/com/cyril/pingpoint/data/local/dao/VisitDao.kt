// data/local/dao/VisitDao.kt
package com.cyril.pingpoint.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.cyril.pingpoint.data.local.entity.VisitEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface VisitDao {

    // For stats UI (optional)
    @Query("SELECT * FROM visits WHERE status = :status ORDER BY enterAt DESC")
    fun observeByStatus(status: String): Flow<List<VisitEntity>>

    @Query("SELECT * FROM visits ORDER BY enterAt DESC")
    fun observeAll(): Flow<List<VisitEntity>>


    @Query(
        """
    SELECT * FROM visits
    WHERE placeId = :placeId
    ORDER BY enterAt DESC
    """
    )
    fun observeForPlace(placeId: String): Flow<List<VisitEntity>>

    // Receiver needs this: find the current OPEN visit for a place (fast)
    @Query(
        """
        SELECT * FROM visits
        WHERE placeId = :placeId AND status = 'OPEN'
        ORDER BY enterAt DESC
        LIMIT 1
        """
    )
    suspend fun getOpenVisitForPlace(placeId: String): VisitEntity?

    // Policy: if new ENTER arrives and an OPEN exists, delete old OPEN(s) for that place
    @Query("DELETE FROM visits WHERE placeId = :placeId AND status = 'OPEN'")
    suspend fun deleteOpenVisitsForPlace(placeId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: VisitEntity)

    @Update
    suspend fun update(entity: VisitEntity)

    // Foreground sync queue
    @Query("SELECT * FROM visits WHERE needsSync = 1 ORDER BY updatedAt ASC")
    suspend fun getPendingSync(): List<VisitEntity>

    @Query("UPDATE visits SET needsSync = 0 WHERE id IN (:ids)")
    suspend fun markSynced(ids: List<String>)

    @Query("DELETE FROM visits")
    suspend fun clearAll()
}