// data/repo/VisitRepository.kt
package com.cyril.pingpoint.data.repo

import com.cyril.pingpoint.data.local.entity.VisitEntity

interface VisitRepository {

    /**
     * Upserts a visit doc users/{uid}/visits/{visitId} as OPEN (exitAt=null).
     * Safe to call multiple times for the same visitId.
     */
    suspend fun upsertOpenVisit(visit: VisitEntity): AppResult<Unit>


    /**
     * Upserts a visit doc users/{uid}/visits/{visitId} as CLOSED (exitAt != null).
     * Used when the visit was previously pushed OPEN and later gets an EXIT.
     */
    suspend fun upsertClosedVisit(visit: VisitEntity): AppResult<Unit>
}