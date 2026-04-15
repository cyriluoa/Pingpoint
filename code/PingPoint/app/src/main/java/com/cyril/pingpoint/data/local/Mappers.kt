package com.cyril.pingpoint.data.local

import com.cyril.pingpoint.data.local.entity.PlaceEntity
import com.cyril.pingpoint.data.model.Place


fun Place.toEntity(): PlaceEntity =
    PlaceEntity(
        id = id,
        name = name,
        lat = lat,
        lng = lng,
        radiusMeters = radiusMeters,
        createdAt = createdAt,
        keepHistory = keepHistory
    )

fun PlaceEntity.toModel(groupIds: List<String>): Place =
    Place(
        id = id,
        name = name,
        lat = lat,
        lng = lng,
        radiusMeters = radiusMeters,
        groupIds = groupIds,
        createdAt = createdAt,
        keepHistory = keepHistory
    )

fun List<Place>.toEntities(): List<PlaceEntity> = map { it.toEntity() }

