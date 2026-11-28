package com.example.android_project2.data.model

import java.io.Serializable

data class CampusNotification(
    val id: String,
    val title: String,
    val message: String,
    val itemId: String,
    val itemTitle: String,
    val itemLocation: String,
    val type: ItemType,
    val timestamp: Long = System.currentTimeMillis(),
    var isRead: Boolean = false
) : Serializable
