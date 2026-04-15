// domain/sync/SyncVisitsUseCase.kt
package com.cyril.pingpoint.domain.sync

import com.cyril.pingpoint.data.local.dao.VisitDao
import com.cyril.pingpoint.data.local.entity.VisitEntity
import com.cyril.pingpoint.data.repo.AppResult
import com.cyril.pingpoint.data.repo.VisitRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

class SyncVisitsUseCase @Inject constructor(
    private val visitDao: VisitDao,
    private val visitRepo: VisitRepository
) {

    suspend fun execute(): AppResult<Unit> = withContext(Dispatchers.IO) {
        val pending = try {
            visitDao.getPendingSync()
        } catch (t: Throwable) {
            return@withContext AppResult.Error(t.message ?: "Failed to read pending visits", t)
        }

        if (pending.isEmpty()) return@withContext AppResult.Success(Unit)

        // Upsert to Firestore
        val syncedIds = mutableListOf<String>()

        for (v in pending) {
            val res = if (v.status == "OPEN") {
                visitRepo.upsertOpenVisit(v)
            } else {
                // treat anything non-OPEN as CLOSED (you can tighten this if you want)
                visitRepo.upsertClosedVisit(v)
            }

            when (res) {
                is AppResult.Success -> syncedIds.add(v.id)
                is AppResult.Error -> return@withContext res // stop on first failure (simple + safe)
            }
        }

        // Mark synced locally
        try {
            visitDao.markSynced(syncedIds)
            // Optional cleanup (only CLOSED):
            // val closedIds = pending.filter { it.status == "CLOSED" }.map { it.id }
            // visitDao.deleteByIds(closedIds)
            AppResult.Success(Unit)
        } catch (t: Throwable) {
            AppResult.Error(t.message ?: "Failed to mark visits as synced", t)
        }
    }
}