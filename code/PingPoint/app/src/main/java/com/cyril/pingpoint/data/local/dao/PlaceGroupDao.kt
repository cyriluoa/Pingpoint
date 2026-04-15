package com.cyril.pingpoint.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.cyril.pingpoint.data.local.entity.PlaceGroupCrossRef

@Dao
interface PlaceGroupDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(refs: List<PlaceGroupCrossRef>)

    @Query("DELETE FROM place_group_cross_ref")
    suspend fun clearAll()

    @Query("SELECT groupId FROM place_group_cross_ref WHERE placeId = :placeId")
    suspend fun getGroupIdsForPlace(placeId: String): List<String>
}