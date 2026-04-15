// data/repo/FirebaseVisitRepository.kt
package com.cyril.pingpoint.data.repo

import android.util.Log
import com.cyril.pingpoint.data.local.entity.VisitEntity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirebaseVisitRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth
) : VisitRepository {

    companion object {
        private const val TAG = "PingPoint:VisitRepo"
    }

    private fun uidOrNull(): String? = auth.currentUser?.uid

    override suspend fun upsertOpenVisit(
        visit: VisitEntity
    ): AppResult<Unit> = withContext(Dispatchers.IO) {

        val uid = uidOrNull() ?: return@withContext AppResult.Error("Not authenticated")
        if (visit.id.isBlank()) return@withContext AppResult.Error("visit.id required")
        if (visit.placeId.isBlank()) return@withContext AppResult.Error("visit.placeId required")

        val docRef = firestore
            .collection("users")
            .document(uid)
            .collection("visits")
            .document(visit.id)

        return@withContext try {
            val data = hashMapOf(
                "id" to visit.id,
                "placeId" to visit.placeId,
                "enterAt" to visit.enterAt,
                "exitAt" to null,
                "status" to "OPEN",
                "createdAt" to visit.createdAt,
                "updatedAt" to visit.updatedAt
            )

            docRef.set(data).await()
            AppResult.Success(Unit)
        } catch (t: Throwable) {
            Log.e(TAG, "upsertOpenVisit FAILED: ${t.message}", t)
            AppResult.Error(t.message ?: "Failed to upsert open visit", t)
        }
    }

    override suspend fun upsertClosedVisit(
        visit: VisitEntity
    ): AppResult<Unit> = withContext(Dispatchers.IO) {

        val uid = uidOrNull() ?: return@withContext AppResult.Error("Not authenticated")
        if (visit.id.isBlank()) return@withContext AppResult.Error("visit.id required")
        if (visit.placeId.isBlank()) return@withContext AppResult.Error("visit.placeId required")
        if (visit.exitAt == null) return@withContext AppResult.Error("visit.exitAt required to close")

        val docRef = firestore
            .collection("users")
            .document(uid)
            .collection("visits")
            .document(visit.id)

        return@withContext try {
            val data = hashMapOf(
                "id" to visit.id,
                "placeId" to visit.placeId,
                "enterAt" to visit.enterAt,
                "exitAt" to visit.exitAt,
                "status" to "CLOSED",
                "createdAt" to visit.createdAt,
                "updatedAt" to visit.updatedAt
            )

            docRef.set(data).await()
            AppResult.Success(Unit)
        } catch (t: Throwable) {
            Log.e(TAG, "upsertClosedVisit FAILED: ${t.message}", t)
            AppResult.Error(t.message ?: "Failed to upsert closed visit", t)
        }
    }
}