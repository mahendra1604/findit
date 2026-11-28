package com.example.android_project2.data.model

data class AiMatchResult(
    val lostItem: CampusItem,
    val foundItem: CampusItem,
    val matchPercentage: Int,
    val matchingReasons: List<String>
)

enum class SenderType {
    USER,
    CAMPUS_AI
}

data class ChatMessage(
    val id: String,
    val text: String,
    val sender: SenderType,
    val timestamp: Long = System.currentTimeMillis(),
    val relatedItems: List<CampusItem> = emptyList(),
    val isTyping: Boolean = false,
    val modelName: String? = null
)
