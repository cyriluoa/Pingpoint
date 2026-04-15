package com.cyril.pingpoint.data.repo

import android.util.Log
import com.cyril.pingpoint.data.model.PlaceGroup
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirebaseGroupRepository @Inject constructor(
    private val firestore: FirebaseFirestore
) : GroupRepository {

    companion object {
        private const val TAG = "PingPoint:GroupRepo"
    }

    override suspend fun createGroupAndAssignPlaces(
        uid: String,
        group: PlaceGroup,
        placeIds: List<String>
    ): AppResult<Unit> = withContext(Dispatchers.IO) {

        if (uid.isBlank()) return@withContext AppResult.Error("uid required")
        if (group.id.isBlank()) return@withContext AppResult.Error("group.id required")

        val userDoc = firestore.collection("users").document(uid)
        val groupsCol = userDoc.collection("groups")
        val placesCol = userDoc.collection("places")

        val groupRef = groupsCol.document(group.id)

        return@withContext try {
            // 1) Upsert group doc (canonical)
            val groupData = hashMapOf(
                "id" to group.id,
                "name" to group.name,
                "createdAt" to group.createdAt
            )
            groupRef.set(groupData).await()

            // 2) Assign groupId to each place doc via arrayUnion("groupIds", group.id)
            if (placeIds.isNotEmpty()) {
                val chunkSize = 450 // safe margin under 500 batch limit
                val chunks = placeIds.distinct().chunked(chunkSize)

                for ((idx, chunk) in chunks.withIndex()) {
                    Log.d(TAG, "Assigning group to places chunk ${idx + 1}/${chunks.size} size=${chunk.size}")
                    val batch = firestore.batch()

                    for (placeId in chunk) {
                        val placeRef = placesCol.document(placeId)
                        batch.update(placeRef, "groupIds", FieldValue.arrayUnion(group.id))
                    }

                    batch.commit().await()
                }
            }

            AppResult.Success(Unit)
        } catch (t: Throwable) {
            Log.e(TAG, "createGroupAndAssignPlaces FAILED: ${t.message}", t)
            AppResult.Error(t.message ?: "Failed to create group/assign places", t)
        }
    }
}