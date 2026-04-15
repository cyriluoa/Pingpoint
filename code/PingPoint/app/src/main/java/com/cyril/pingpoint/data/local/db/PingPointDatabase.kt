package com.cyril.pingpoint.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.cyril.pingpoint.data.local.dao.GroupDao
import com.cyril.pingpoint.data.local.dao.HistoryDao
import com.cyril.pingpoint.data.local.dao.PlaceDao
import com.cyril.pingpoint.data.local.dao.PlaceGroupDao
import com.cyril.pingpoint.data.local.dao.TaskDao
import com.cyril.pingpoint.data.local.dao.VisitDao
import com.cyril.pingpoint.data.local.entity.GroupEntity
import com.cyril.pingpoint.data.local.entity.HistoryEventEntity
import com.cyril.pingpoint.data.local.entity.PlaceEntity
import com.cyril.pingpoint.data.local.entity.PlaceGroupCrossRef
import com.cyril.pingpoint.data.local.entity.TaskEntity
import com.cyril.pingpoint.data.local.entity.TaskPlaceCrossRef
import com.cyril.pingpoint.data.local.entity.VisitEntity


@Database(
    entities = [
        PlaceEntity::class,
        HistoryEventEntity::class,
        GroupEntity::class,
        PlaceGroupCrossRef::class,
        VisitEntity::class,
        TaskEntity::class,
        TaskPlaceCrossRef::class,
    ],
    version = 5,
    exportSchema = false
)
@TypeConverters(RoomConverters::class)
abstract class PingPointDatabase : RoomDatabase() {
    abstract fun placeDao(): PlaceDao
    abstract fun historyDao(): HistoryDao
    abstract fun groupDao(): GroupDao
    abstract fun placeGroupDao(): PlaceGroupDao
    abstract fun visitDao(): VisitDao
    abstract fun taskDao(): TaskDao
}