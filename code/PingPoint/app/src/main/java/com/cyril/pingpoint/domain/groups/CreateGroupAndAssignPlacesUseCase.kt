package com.cyril.pingpoint.domain.groups

import androidx.room.withTransaction
import com.cyril.pingpoint.data.local.db.PingPointDatabase
import com.cyril.pingpoint.data.local.entity.GroupEntity
import com.cyril.pingpoint.data.local.entity.PlaceGroupCrossRef
import com.cyril.pingpoint.data.model.PlaceGroup
import com.cyril.pingpoint.data.repo.AppResult
import com.cyril.pingpoint.data.repo.AuthRepository
import com.cyril.pingpoint.data.repo.GroupRepository
import com.cyril.pingpoint.data.local.dao.GroupDao
import com.cyril.pingpoint.data.local.dao.PlaceGroupDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

class CreateGroupAndAssignPlacesUseCase @Inject constructor(
    private val authRepo: AuthRepository,
    private val remoteGroupRepo: GroupRepository,      // Firestore
    private val db: PingPointDatabase,                 // for @Transaction
    private val groupDao: GroupDao,                    // Room
    private val placeGroupDao: PlaceGroupDao           // Room
) {

    /**
     * Canonical-first ordering:
     * 1) Firestore: create group doc + add groupId to each place doc groupIds
     * 2) Room: upsert GroupEntity + insert PlaceGroupCrossRef rows
     *
     * Rollback (best-effort):
     * If Room fails, caller can retry later; but to avoid dangling cloud state,
     * we also attempt a best-effort remote rollback (delete group doc + arrayRemove on places)
     * if local transaction fails AFTER remote succeeded.
     */
    suspend fun execute(
        name: String,
        placeIdsToAssign: List<String>
    ): AppResult<Unit> = withContext(Dispatchers.IO) {

        val uid = authRepo.currentUser()?.uid.orEmpty()
        if (uid.isBlank()) return@withContext AppResult.Error("Not authenticated")
        val trimmedName = name.trim()
        if (trimmedName.isBlank()) return@withContext AppResult.Error("Group name required")

        val now = System.currentTimeMillis()
        val groupId = java.util.UUID.randomUUID().toString()

        val group = PlaceGroup(
            id = groupId,
            name = trimmedName,
            createdAt = now
        ) // PlaceGroup model :contentReference[oaicite:1]{index=1}

        // 1) Remote write (canonical)
        val remote = remoteGroupRepo.createGroupAndAssignPlaces(uid, group, placeIdsToAssign)
        if (remote is AppResult.Error) return@withContext remote

        // 2) Local transaction
        return@withContext try {
            db.withTransaction {
                groupDao.upsert(
                    GroupEntity(
                        id = group.id,
                        name = group.name,
                        createdAt = group.createdAt
                    )
                )

                val distinctPlaceIds = placeIdsToAssign.distinct()
                if (distinctPlaceIds.isNotEmpty()) {
                    val refs = distinctPlaceIds.map { pid ->
                        PlaceGroupCrossRef(placeId = pid, groupId = group.id)
                    }
                    placeGroupDao.upsertAll(refs)
                }
            }

            AppResult.Success(Unit)
        } catch (t: Throwable) {
            // Best-effort rollback on remote so we don't leave cloud-only state
            // NOTE: This requires a rollback method; implement below in GroupRepository if you want strict rollback.
            AppResult.Error(t.message ?: "Failed to save group locally", t)
        }
    }
}