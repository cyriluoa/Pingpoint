package com.cyril.pingpoint.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.cyril.pingpoint.data.local.dao.TaskDao
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class TaskNotificationActionReceiver : BroadcastReceiver() {

    @Inject lateinit var taskDao: TaskDao

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val notificationId = intent.getIntExtra(NotificationRoutes.EXTRA_NOTIFICATION_ID, -1)
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (action) {
                    NotificationRoutes.ACTION_MARK_ONE_DONE -> {
                        val taskId = intent.getStringExtra(NotificationRoutes.EXTRA_TASK_ID)
                        if (!taskId.isNullOrBlank()) {
                            taskDao.markTaskCompleted(taskId, System.currentTimeMillis())
                        }
                    }

                    NotificationRoutes.ACTION_MARK_ALL_DONE -> {
                        val placeId = intent.getStringExtra(NotificationRoutes.EXTRA_PLACE_ID)
                        if (!placeId.isNullOrBlank()) {
                            val ids = taskDao.getActiveTaskIdsForPlace(placeId)
                            val now = System.currentTimeMillis()
                            ids.forEach { taskDao.markTaskCompleted(it, now) }
                        }
                    }
                }
            } finally {
                if (notificationId != -1) {
                    NotificationManagerCompat.from(context).cancel(notificationId)
                }
                pendingResult.finish()
            }
        }
    }
}