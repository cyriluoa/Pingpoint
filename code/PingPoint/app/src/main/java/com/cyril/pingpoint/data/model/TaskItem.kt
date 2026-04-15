package com.cyril.pingpoint.data.model

data class TaskItem(
    val id: String = "",
    val title: String = "",
    val notes: String? = null,
    val placeId: String? = null,
    val groupId: String? = null,
    val isDone: Boolean = false,
    val createdAt: Long = 0L,
    val doneAt: Long? = null
)
