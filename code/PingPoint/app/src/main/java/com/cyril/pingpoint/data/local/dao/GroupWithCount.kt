// data/local/dao/GroupWithCount.kt
package com.cyril.pingpoint.data.local.dao

data class GroupWithCount(
    val id: String,
    val name: String,
    val createdAt: Long,
    val placeCount: Int
)