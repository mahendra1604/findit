package com.example.android_project2.data.model

import java.io.Serializable

data class CampusItem(
    val id: String,
    var title: String,
    var description: String,
    var category: ItemCategory,
    var type: ItemType,
    var campusLocation: String,
    var datePosted: String,
    var timestamp: Long = System.currentTimeMillis(),
    var safeLocation: String? = null,
    var reporterName: String,
    var reporterContact: String,
    var status: ItemStatus = ItemStatus.OPEN,
    var imageUri: String? = null,
    var aiTags: List<String> = emptyList(),
    var aiMatchScore: Int? = null,
    var claimVerificationQuestion: String? = null,
    var claimantName: String? = null,
    var claimantContact: String? = null,
    var claimantStudentId: String? = null,
    var claimAnswer: String? = null,
    var claimTimestamp: Long? = null
) : Serializable
