// geofence/VisitRecorder.kt
package com.cyril.pingpoint.geofence

import androidx.room.withTransaction
import com.cyril.pingpoint.data.local.dao.VisitDao
import com.cyril.pingpoint.data.local.db.PingPointDatabase
import com.cyril.pingpoint.data.local.entity.VisitEntity
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class VisitRecorder @Inject constructor(
    private val db: PingPointDatabase,
    private val visitDao: VisitDao
) {

    suspend fun onEnter(placeId: String, now: Long) {
        db.withTransaction {
            visitDao.deleteOpenVisitsForPlace(placeId)

            val visit = VisitEntity(
                id = UUID.randomUUID().toString(),
                placeId = placeId,
                enterAt = now,
                exitAt = null,
                status = "OPEN",
                createdAt = now,
                updatedAt = now,
                needsSync = 1
            )

            visitDao.upsert(visit)
        }
    }

    suspend fun onExit(placeId: String, now: Long) {
        db.withTransaction {
            val open = visitDao.getOpenVisitForPlace(placeId) ?: return@withTransaction

            val closed = open.copy(
                exitAt = now,
                status = "CLOSED",
                updatedAt = now,
                needsSync = 1
            )

            visitDao.upsert(closed)
        }
    }
}