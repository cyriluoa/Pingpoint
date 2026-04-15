package com.cyril.pingpoint.data.local.relations

import androidx.room.Embedded
import androidx.room.Junction
import androidx.room.Relation
import com.cyril.pingpoint.data.local.entity.PlaceEntity
import com.cyril.pingpoint.data.local.entity.TaskEntity
import com.cyril.pingpoint.data.local.entity.TaskPlaceCrossRef

data class TaskWithPlaces(
    @Embedded val task: TaskEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = TaskPlaceCrossRef::class,
            parentColumn = "taskId",
            entityColumn = "placeId"
        )
    )
    val places: List<PlaceEntity>
)

data class PlaceWithTasks(
    @Embedded val place: PlaceEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = TaskPlaceCrossRef::class,
            parentColumn = "placeId",
            entityColumn = "taskId"
        )
    )
    val tasks: List<TaskEntity>
)