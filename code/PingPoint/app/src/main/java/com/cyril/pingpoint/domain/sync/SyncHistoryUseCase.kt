package com.cyril.pingpoint.domain.sync

import android.util.Log
import com.cyril.pingpoint.data.local.dao.HistoryDao
import com.cyril.pingpoint.data.local.entity.HistoryEventEntity
import com.cyril.pingpoint.data.repo.AppResult
import com.cyril.pingpoint.data.repo.AuthRepository
import com.cyril.pingpoint.data.repo.HistoryRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SyncHistoryUseCase @Inject constructor(
    private val authRepo: AuthRepository,
    private val historyDao: HistoryDao,
    private val historyRepo: HistoryRepository
) {

    companion object {
        private const val TAG = "PingPoint:SyncHistory"
    }

    suspend fun execute(): AppResult<Unit> = withContext(Dispatchers.IO) {
        val uid = authRepo.currentUidOrNull()
        if (uid.isNullOrBlank()) {
            Log.d(TAG, "No user logged in; skipping history sync")
            return@withContext AppResult.Success(Unit)
        }

        val pending: List<HistoryEventEntity> = try {
            historyDao.getAll()
        } catch (t: Throwable) {
            Log.e(TAG, "Failed to read local history_events: ${t.message}", t)
            return@withContext AppResult.Error("Failed to read local history", t)
        }

        if (pending.isEmpty()) {
            Log.d(TAG, "No local history events to sync")
            return@withContext AppResult.Success(Unit)
        }

        Log.d(TAG, "Syncing ${pending.size} history events for uid=$uid")

        when (val res = historyRepo.upsertUserHistory(uid, pending)) {
            is AppResult.Success -> {
                try {
                    historyDao.clear()
                    Log.d(TAG, "Synced and cleared local history_events")
                    AppResult.Success(Unit)
                } catch (t: Throwable) {
                    // Firestore succeeded but local clear failed; next sync would re-upload same ids (idempotent).
                    Log.e(TAG, "Firestore ok but failed to clear local history: ${t.message}", t)
                    AppResult.Error("Synced to cloud but failed to clear local history", t)
                }
            }
            is AppResult.Error -> {
                Log.e(TAG, "History sync failed: ${res.message}", res.throwable)
                // Keep local rows for retry
                res
            }
        }
    }
}