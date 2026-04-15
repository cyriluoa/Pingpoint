package com.cyril.pingpoint.data.repo

import android.util.Log
import com.cyril.pingpoint.data.local.entity.HistoryEventEntity
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirebaseHistoryRepository @Inject constructor(
    private val firestore: FirebaseFirestore
) : HistoryRepository {

    companion object {
        private const val TAG = "PingPoint:HistoryRepo"
    }

    override suspend fun upsertUserHistory(
        uid: String,
        events: List<HistoryEventEntity>
    ): AppResult<Unit> = withContext(Dispatchers.IO) {

        if (uid.isBlank()) return@withContext AppResult.Error("uid required")
        if (events.isEmpty()) return@withContext AppResult.Success(Unit)

        val historyCollection = firestore
            .collection("users")
            .document(uid)
            .collection("history")

        return@withContext try {
            val chunkSize = 450 // <= 500 batch limit safe margin
            val chunks = events.chunked(chunkSize)

            for ((chunkIndex, chunk) in chunks.withIndex()) {
                Log.d(TAG, "Writing chunk ${chunkIndex + 1}/${chunks.size} size=${chunk.size}")

                val batch = firestore.batch()
                for (e in chunk) {
                    val docRef = historyCollection.document(e.id)
                    val data = hashMapOf(
                        "id" to e.id,
                        "type" to e.type,
                        "placeId" to e.placeId,
                        "taskId" to e.taskId,
                        "message" to e.message,
                        "createdAt" to e.createdAt
                    )
                    batch.set(docRef, data)
                }

                batch.commit().await()
            }

            AppResult.Success(Unit)
        } catch (t: Throwable) {
            Log.e(TAG, "Failed to write history: ${t.message}", t)
            AppResult.Error(t.message ?: "Failed to write history", t)
        }
    }

    override suspend fun fetchUserHistory(
        uid: String
    ): AppResult<List<HistoryEventEntity>> = withContext(Dispatchers.IO) {

        val TAG = "PingPoint:HistoryFetch"

        Log.d(TAG, "fetchUserHistory() called uid=$uid")

        if (uid.isBlank()) {
            Log.e(TAG, "UID is blank, aborting")
            return@withContext AppResult.Error("uid required")
        }

        return@withContext try {
            Log.d(TAG, "Querying Firestore users/$uid/history ...")

            val snapshot = firestore
                .collection("users")
                .document(uid)
                .collection("history")
                .orderBy(
                    "createdAt",
                    com.google.firebase.firestore.Query.Direction.DESCENDING
                )
                .get()
                .await()

            Log.d(
                TAG,
                "Firestore query success. documentCount=${snapshot.size()}"
            )

            val items = snapshot.documents.mapNotNull { doc ->
                Log.d(TAG, "Processing docId=${doc.id} data=${doc.data}")

                try {
                    val type = doc.getString("type")
                    if (type == null) {
                        Log.w(TAG, "Skipping doc ${doc.id}: missing type")
                        return@mapNotNull null
                    }

                    val entity = HistoryEventEntity(
                        id = doc.getString("id") ?: doc.id,
                        type = type,
                        placeId = doc.getString("placeId"),
                        taskId = doc.getString("taskId"),
                        message = doc.getString("message") ?: "",
                        createdAt = doc.getLong("createdAt") ?: 0L
                    )

                    Log.d(TAG, "Mapped HistoryEventEntity=$entity")
                    entity

                } catch (t: Throwable) {
                    Log.e(
                        TAG,
                        "Failed to map document ${doc.id}: ${t.message}",
                        t
                    )
                    null
                }
            }

            Log.d(
                TAG,
                "History fetch completed. mappedCount=${items.size}"
            )

            AppResult.Success(items)

        } catch (t: Throwable) {
            Log.e(
                TAG,
                "Firestore history fetch FAILED: ${t.message}",
                t
            )
            AppResult.Error(
                t.message ?: "Failed to fetch history",
                t
            )
        }
    }
}