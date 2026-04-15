package com.cyril.pingpoint.data.repo

import com.cyril.pingpoint.data.local.entity.HistoryEventEntity

interface HistoryRepository {
    suspend fun upsertUserHistory(uid: String, events: List<HistoryEventEntity>): AppResult<Unit>

    suspend fun fetchUserHistory(uid: String): AppResult<List<HistoryEventEntity>>
}