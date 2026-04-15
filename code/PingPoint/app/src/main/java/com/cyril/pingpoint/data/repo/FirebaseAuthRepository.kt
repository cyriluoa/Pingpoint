package com.cyril.pingpoint.data.repo

import android.util.Log
import com.cyril.pingpoint.data.model.UserProfile
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirebaseAuthRepository @Inject constructor(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore
) : AuthRepository {

    private val TAG = "PingPoint:AuthRepo"

    override fun currentUser() = auth.currentUser

    override suspend fun register(email: String, password: String): AppResult<Unit> {
        val trimmed = email.trim()
        Log.d(TAG, "register() start email=$trimmed")

        return try {
            Log.d(TAG, "Creating auth user...")
            auth.createUserWithEmailAndPassword(trimmed, password).await()
            Log.d(TAG, "Auth user created. currentUser=${auth.currentUser?.uid}")

            val user = auth.currentUser
                ?: return AppResult.Error("Registration succeeded but user is null")

            val now = System.currentTimeMillis()
            val profile = UserProfile(
                uid = user.uid,
                email = user.email ?: trimmed,
                createdAt = now,
                lastLoginAt = now
            )

            Log.d(TAG, "Writing Firestore profile users/${user.uid} ...")
            firestore.collection("users")
                .document(user.uid)
                .set(profile)
                .await()
            Log.d(TAG, "Firestore profile write SUCCESS")

            AppResult.Success(Unit)
        } catch (t: Throwable) {
            Log.e(TAG, "register() FAILED: ${t.message}", t)
            AppResult.Error(message = t.message ?: "Registration failed", throwable = t)
        }
    }

    override suspend fun login(email: String, password: String): AppResult<Unit> {
        val trimmed = email.trim()
        Log.d(TAG, "login() start email=$trimmed")

        return try {
            auth.signInWithEmailAndPassword(trimmed, password).await()
            Log.d(TAG, "Login success uid=${auth.currentUser?.uid}")

            val uid = auth.currentUser?.uid
            if (uid != null) {
                Log.d(TAG, "Updating lastLoginAt users/$uid ...")
                firestore.collection("users")
                    .document(uid)
                    .set(mapOf("lastLoginAt" to System.currentTimeMillis()), com.google.firebase.firestore.SetOptions.merge())
                    .await()
                Log.d(TAG, "lastLoginAt update SUCCESS")
            }

            AppResult.Success(Unit)
        } catch (t: Throwable) {
            Log.e(TAG, "login() FAILED: ${t.message}", t)
            AppResult.Error(message = t.message ?: "Login failed", throwable = t)
        }
    }

    override fun logout() {
        auth.signOut()
    }

    override fun isLoggedIn(): Boolean {
        return auth.currentUser != null
    }

    override fun currentUidOrNull(): String? = auth.currentUser?.uid


}
