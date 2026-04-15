package com.cyril.pingpoint.data.local.dao

import androidx.room.*
import com.cyril.pingpoint.data.local.entity.GroupEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface GroupDao {

    @Query(
    """
        SELECT 
            g.id AS id,
            g.name AS name,
            g.createdAt AS createdAt,
            COUNT(pg.placeId) AS placeCount
        FROM `groups` g
        LEFT JOIN place_group_cross_ref pg
            ON pg.groupId = g.id
        GROUP BY g.id
        ORDER BY g.createdAt DESC
        """
    )
    fun observeAllWithCounts(): Flow<List<GroupWithCount>>

    @Query("SELECT * FROM `groups` ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<GroupEntity>>

    @Query("SELECT * FROM `groups` ORDER BY createdAt DESC")
    suspend fun getAll(): List<GroupEntity>

    @Query("SELECT * FROM `groups` WHERE id = :groupId LIMIT 1")
    suspend fun getById(groupId: String): GroupEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(group: GroupEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(groups: List<GroupEntity>)

    @Query("DELETE FROM `groups`")
    suspend fun clearAll()

    @Delete
    suspend fun delete(group: GroupEntity)

    @Query("DELETE FROM `groups` WHERE id = :groupId")
    suspend fun deleteById(groupId: String)
}