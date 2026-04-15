package com.cyril.pingpoint.data.repo

import android.util.Log
import com.cyril.pingpoint.data.model.Place
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirebasePlaceRepository @Inject constructor(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore
) : PlaceRepository {

    private val TAG = "PingPoint:PlaceRepo"

    private fun uidOrNull(): String? = auth.currentUser?.uid

    private fun placesCollection(uid: String) =
        firestore.collection("users").document(uid).collection("places")

    override suspend fun addPlace(place: Place): AppResult<String> {
        val uid = uidOrNull() ?: return AppResult.Error("Not authenticated")

        return try {
            val now = System.currentTimeMillis()
            val col = placesCollection(uid)

            val docRef = if (place.id.isBlank()) col.document() else col.document(place.id)

            val placeToWrite = place.copy(
                id = docRef.id,
                createdAt = if (place.createdAt == 0L) now else place.createdAt
            )

            Log.d(TAG, "addPlace() users/$uid/places/${docRef.id}")
            docRef.set(placeToWrite).await()

            AppResult.Success(docRef.id)
        } catch (t: Throwable) {
            Log.e(TAG, "addPlace() FAILED: ${t.message}", t)
            AppResult.Error(t.message ?: "Failed to add place", t)
        }
    }

    override suspend fun getPlaces(): AppResult<List<Place>> {
        val uid = uidOrNull() ?: return AppResult.Error("Not authenticated")

        return try {
            Log.d(TAG, "getPlaces() users/$uid/places")
            val snap = placesCollection(uid).get().await()

            val places = snap.documents.mapNotNull { doc ->
                doc.toObject(Place::class.java)?.copy(id = doc.id)
            }

            AppResult.Success(places)
        } catch (t: Throwable) {
            Log.e(TAG, "getPlaces() FAILED: ${t.message}", t)
            AppResult.Error(t.message ?: "Failed to fetch places", t)
        }
    }

    override suspend fun updatePlace(place: Place): AppResult<Unit> {
        val uid = uidOrNull() ?: return AppResult.Error("Not authenticated")

        val placeId = place.id.trim()
        if (placeId.isBlank()) return AppResult.Error("Place id is required for update")

        return try {
            Log.d(TAG, "updatePlace() users/$uid/places/$placeId")
            placesCollection(uid).document(placeId).set(place).await()
            AppResult.Success(Unit)
        } catch (t: Throwable) {
            Log.e(TAG, "updatePlace() FAILED: ${t.message}", t)
            AppResult.Error(t.message ?: "Failed to update place", t)
        }
    }

    override suspend fun deletePlace(placeId: String): AppResult<Unit> {
        val uid = uidOrNull() ?: return AppResult.Error("Not authenticated")

        val trimmed = placeId.trim()
        if (trimmed.isBlank()) return AppResult.Error("Place id is required for delete")

        return try {
            Log.d(TAG, "deletePlace() users/$uid/places/$trimmed")
            placesCollection(uid).document(trimmed).delete().await()
            AppResult.Success(Unit)
        } catch (t: Throwable) {
            Log.e(TAG, "deletePlace() FAILED: ${t.message}", t)
            AppResult.Error(t.message ?: "Failed to delete place", t)
        }
    }
}
