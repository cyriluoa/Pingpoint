package com.cyril.pingpoint.data.repo

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirebaseUserRepository @Inject constructor(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore
) : UserRepository {

    private val TAG = "PingPoint:UserRepo"

    override suspend fun getCurrentUsersDefaultRadius(): AppResult<Int> {
        return try {
            val uid = auth.currentUser?.uid
                ?: return AppResult.Error("Not authenticated")

            val doc = firestore.collection("users")
                .document(uid)
                .get()
                .await()

            val radius = doc.getLong("defaultRadiusMeters")?.toInt() ?: 150
            AppResult.Success(radius)
        } catch (t: Throwable) {
            Log.e(TAG, "getCurrentUsersDefaultRadius FAILED: ${t.message}", t)
            AppResult.Error(t.message ?: "Failed to get radius", t)
        }
    }

    override suspend fun updateCurrentUsersDefaultRadius(newRadiusMeters: Int): AppResult<Unit> {
        if (newRadiusMeters <= 0) return AppResult.Error("Radius must be > 0")

        return try {
            val uid = auth.currentUser?.uid
                ?: return AppResult.Error("Not authenticated")

            firestore.collection("users")
                .document(uid)
                .set(mapOf("defaultRadiusMeters" to newRadiusMeters), com.google.firebase.firestore.SetOptions.merge())
                .await()

            AppResult.Success(Unit)
        } catch (t: Throwable) {
            Log.e(TAG, "updateCurrentUsersDefaultRadius FAILED: ${t.message}", t)
            AppResult.Error(t.message ?: "Failed to update radius", t)
        }
    }
}
