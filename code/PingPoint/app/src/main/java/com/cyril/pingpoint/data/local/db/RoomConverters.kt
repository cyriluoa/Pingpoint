package com.cyril.pingpoint.data.local.db

import androidx.room.TypeConverter
import com.cyril.pingpoint.data.local.entity.TaskStatus

class RoomConverters {

    @TypeConverter
    fun taskStatusToString(status: TaskStatus): String = status.name

    @TypeConverter
    fun stringToTaskStatus(value: String): TaskStatus = TaskStatus.valueOf(value)
}