package com.cyril.pingpoint.notifications


object NotificationRoutes {
    const val ACTION_OPEN_TASKS = "com.cyril.pingpoint.notifications.OPEN_TASKS"
    const val ACTION_MARK_ONE_DONE = "com.cyril.pingpoint.notifications.MARK_ONE_DONE"
    const val ACTION_MARK_ALL_DONE = "com.cyril.pingpoint.notifications.MARK_ALL_DONE"

    const val EXTRA_PLACE_ID = "placeId"
    const val EXTRA_TASK_ID = "taskId"
    const val EXTRA_NOTIFICATION_ID = "notificationId"
}