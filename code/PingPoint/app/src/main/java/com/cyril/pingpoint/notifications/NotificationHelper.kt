package com.cyril.pingpoint.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.annotation.RequiresPermission
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.cyril.pingpoint.MainActivity
import com.cyril.pingpoint.R
import kotlin.random.Random

object NotificationHelper {

    private const val CHANNEL_ID = "pingpoint_test_notifications"
    private const val CHANNEL_NAME = "PingPoint Notifications"

    @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
    fun postTestNotification(context: Context, title: String, body: String) {
        ensureChannel(context)

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context)
            .notify(Random.nextInt(), notification)
    }

    @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
    fun postTaskNotification(
        context: Context,
        notificationId: Int,
        placeId: String,
        placeName: String,
        firstTaskId: String,
        firstTaskTitle: String,
        remainingCount: Int
    ) {
        ensureChannel(context)

        val body = if (remainingCount > 0) {
            "You have to $firstTaskTitle and $remainingCount more"
        } else {
            "You have to $firstTaskTitle"
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            action = NotificationRoutes.ACTION_OPEN_TASKS
            putExtra(NotificationRoutes.EXTRA_PLACE_ID, placeId)
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        val openPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val markOneIntent = Intent(context, TaskNotificationActionReceiver::class.java).apply {
            action = NotificationRoutes.ACTION_MARK_ONE_DONE
            putExtra(NotificationRoutes.EXTRA_TASK_ID, firstTaskId)
            putExtra(NotificationRoutes.EXTRA_NOTIFICATION_ID, notificationId)
        }

        val markOnePendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId + 1000,
            markOneIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val markAllIntent = Intent(context, TaskNotificationActionReceiver::class.java).apply {
            action = NotificationRoutes.ACTION_MARK_ALL_DONE
            putExtra(NotificationRoutes.EXTRA_PLACE_ID, placeId)
            putExtra(NotificationRoutes.EXTRA_NOTIFICATION_ID, notificationId)
        }

        val markAllPendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId + 2000,
            markAllIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(placeName)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(openPendingIntent)
            .addAction(0, "Mark Done", markOnePendingIntent)
            .addAction(0, "Mark All Done", markAllPendingIntent)
            .build()

        NotificationManagerCompat.from(context).notify(notificationId, notification)
    }

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val existing = nm.getNotificationChannel(CHANNEL_ID)
        if (existing != null) return

        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_DEFAULT
        )
        nm.createNotificationChannel(channel)
    }
}