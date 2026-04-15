package com.cyril.pingpoint.geofence

import android.content.Context
import android.os.Build
import androidx.annotation.RequiresApi
import com.cyril.pingpoint.data.local.dao.HistoryDao
import com.cyril.pingpoint.data.local.dao.PlaceDao
import com.cyril.pingpoint.data.local.dao.TaskDao
import com.cyril.pingpoint.data.local.entity.HistoryEventEntity
import com.cyril.pingpoint.notifications.NotificationHelper
import com.google.android.gms.location.Geofence
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GeofenceEventHandler @Inject constructor(
    private val placeDao: PlaceDao,
    private val historyDao: HistoryDao,
    private val taskDao: TaskDao,
    private val visitRecorder: VisitRecorder
) {

    @RequiresApi(Build.VERSION_CODES.O)
    suspend fun handleTransition(
        context: Context,
        transition: Int,
        placeIds: List<String>
    ) {
        val now = System.currentTimeMillis()

        val (type, prefix) = when (transition) {
            Geofence.GEOFENCE_TRANSITION_ENTER -> "GEOFENCE_ENTER" to "You have arrived at"
            Geofence.GEOFENCE_TRANSITION_EXIT -> "GEOFENCE_EXIT" to "You have exited"
            else -> return
        }

        for (placeId in placeIds) {
            val place = placeDao.getById(placeId)
            val name = place?.name ?: "a saved place"

            if (place?.keepHistory == true) {
                try {
                    when (transition) {
                        Geofence.GEOFENCE_TRANSITION_ENTER -> visitRecorder.onEnter(placeId, now)
                        Geofence.GEOFENCE_TRANSITION_EXIT -> visitRecorder.onExit(placeId, now)
                    }
                } catch (_: Throwable) {
                    // keep going
                }

                val message = "$prefix $name on ${formatTimestamp(now)}"
                val history = HistoryEventEntity(
                    id = UUID.randomUUID().toString(),
                    type = type,
                    placeId = placeId,
                    taskId = null,
                    message = message,
                    createdAt = now
                )

                try {
                    historyDao.insert(history)
                } catch (_: Throwable) {
                    // keep going
                }
            }

            if (transition == Geofence.GEOFENCE_TRANSITION_ENTER) {
                val tasks = try {
                    taskDao.getActiveTasksForPlace(placeId)
                } catch (_: Throwable) {
                    emptyList()
                }

                if (tasks.isEmpty()) {
                    NotificationHelper.postTestNotification(
                        context = context,
                        title = "PingPoint",
                        body = "$prefix $name"
                    )
                } else {
                    val first = tasks.first()

                    NotificationHelper.postTaskNotification(
                        context = context,
                        notificationId = placeId.hashCode(),
                        placeId = placeId,
                        placeName = name,
                        firstTaskId = first.id,
                        firstTaskTitle = first.title,
                        remainingCount = tasks.size - 1
                    )
                }
            } else {
                NotificationHelper.postTestNotification(
                    context = context,
                    title = "PingPoint",
                    body = "$prefix $name"
                )
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun formatTimestamp(millis: Long): String {
        val formatter = DateTimeFormatter.ofPattern("MMM d, yyyy • h:mm a")
        return Instant.ofEpochMilli(millis)
            .atZone(ZoneId.systemDefault())
            .format(formatter)
    }
}