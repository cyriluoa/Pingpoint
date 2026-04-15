package com.cyril.pingpoint.data.repo

import com.google.firebase.auth.FirebaseUser

interface AuthRepository {
    fun currentUser(): FirebaseUser?
    suspend fun login(email: String, password: String): AppResult<Unit>
    suspend fun register(email: String, password: String): AppResult<Unit>
    fun logout()
    fun isLoggedIn():Boolean

    fun currentUidOrNull(): String?
}
