package com.cyril.pingpoint.boot

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.annotation.RequiresPermission
import com.cyril.pingpoint.notifications.NotificationHelper
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {

    @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return

        val appContext = context.applicationContext

        NotificationHelper.postTestNotification(
            context = appContext,
            title = "PingPoint",
            body = "BOOT_COMPLETED received"
        )

        val entryPoint = EntryPointAccessors.fromApplication(
            appContext,
            BootReceiverEntryPoint::class.java
        )

        val useCase = entryPoint.reRegisterGeofencesUseCase()

        CoroutineScope(Dispatchers.IO).launch {
            useCase()
            NotificationHelper.postTestNotification(
                context = appContext,
                title = "PingPoint",
                body = "Geofences re-registered after boot"
            )
        }
    }
}