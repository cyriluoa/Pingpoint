package com.cyril.pingpoint.data.repo

interface UserRepository {
    suspend fun getCurrentUsersDefaultRadius(): AppResult<Int>
    suspend fun updateCurrentUsersDefaultRadius(newRadiusMeters: Int): AppResult<Unit>
}
