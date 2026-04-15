package com.cyril.pingpoint.notifications

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.annotation.RequiresPermission

class TestNotificationReceiver : BroadcastReceiver() {
    @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
    override fun onReceive(context: Context, intent: Intent) {
        NotificationHelper.postTestNotification(
            context = context,
            title = "PingPoint",
            body = "Test notification fired (1 minute)."
        )
    }
}
