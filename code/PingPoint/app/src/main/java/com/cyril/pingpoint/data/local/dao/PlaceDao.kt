package com.cyril.pingpoint.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.cyril.pingpoint.data.local.entity.PlaceEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PlaceDao {

    @Query("SELECT * FROM places ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<PlaceEntity>>

    @Query("SELECT * FROM places ORDER BY createdAt DESC")
    suspend fun getAll(): List<PlaceEntity>

    @Query("SELECT * FROM places WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): PlaceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(place: PlaceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(places: List<PlaceEntity>)

    @Query("DELETE FROM places WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM places")
    suspend fun clear()

    @Query("DELETE FROM places")
    suspend fun clearAll()

    @Query(
        """
        SELECT
            p.id AS id,
            p.name AS name,
            p.lat AS lat,
            p.lng AS lng,
            p.radiusMeters AS radiusMeters,
            p.createdAt AS createdAt,
            p.keepHistory AS keepHistory,
            COUNT(v.id) AS visitCount
        FROM places p
        LEFT JOIN visits v
            ON v.placeId = p.id
        GROUP BY p.id
        ORDER BY p.createdAt DESC
        """
    )
    fun observeAllWithVisitCounts(): Flow<List<PlaceWithVisitCount>>

    @Query(
        """
    SELECT
        p.id AS id,
        p.name AS name,
        p.lat AS lat,
        p.lng AS lng,
        p.radiusMeters AS radiusMeters,
        p.createdAt AS createdAt,
        p.keepHistory AS keepHistory,
        COUNT(v.id) AS visitCount
    FROM places p
    LEFT JOIN visits v
        ON v.placeId = p.id
    WHERE (:searchQuery IS NULL OR :searchQuery = '' OR p.name LIKE '%' || :searchQuery || '%')
    GROUP BY p.id
    ORDER BY visitCount DESC, p.createdAt DESC
    """
    )
    fun observeAllWithMostVisitCounts(searchQuery: String): Flow<List<PlaceWithVisitCount>>
}
