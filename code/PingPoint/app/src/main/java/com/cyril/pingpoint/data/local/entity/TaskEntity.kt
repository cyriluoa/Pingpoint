package com.cyril.pingpoint.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey



@Entity(
    tableName = "tasks",
    indices = [
        Index(value = ["createdAt"]),
        Index(value = ["status"])
    ]
)
data class TaskEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String? = null,
    val createdAt: Long,
    val completedAt: Long? = null,
    val status: TaskStatus = TaskStatus.ACTIVE
)

enum class TaskStatus { ACTIVE, COMPLETED }