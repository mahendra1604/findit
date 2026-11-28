package com.example.android_project2.data.repository

import com.example.android_project2.ai.CampusAiEngine
import com.example.android_project2.data.model.AiMatchResult
import com.example.android_project2.data.model.CampusItem
import com.example.android_project2.data.model.CampusNotification
import com.example.android_project2.data.model.ItemCategory
import com.example.android_project2.data.model.ItemStatus
import com.example.android_project2.data.model.ItemType
import java.util.Locale
import java.util.UUID

object CampusRepository {

    private val items = mutableListOf<CampusItem>()
    private val notifications = mutableListOf<CampusNotification>()

    init {
        seedSampleData()
    }

    private fun seedSampleData() {
        val sampleItems = listOf(
            CampusItem(
                id = UUID.randomUUID().toString(),
                title = "Space Grey MacBook Air M1",
                description = "Found left behind on Table 14 in the 2nd Floor reading hall. Has a dark grey protective sleeve and small developer stickers.",
                category = ItemCategory.ELECTRONICS,
                type = ItemType.FOUND,
                campusLocation = "Central Library - Reading Hall",
                datePosted = "Today, 10:15 AM",
                timestamp = System.currentTimeMillis() - 3600000 * 2,
                safeLocation = "Handed over to Central Library Chief Librarian Desk",
                reporterName = "Aarav Sharma",
                reporterContact = "+91 98765 11001",
                status = ItemStatus.OPEN,
                aiTags = listOf("MacBook", "Apple", "Grey", "Electronics", "Laptop"),
                claimVerificationQuestion = "What developer stickers are on the laptop lid and what is the desktop wallpaper?"
            ),
            CampusItem(
                id = UUID.randomUUID().toString(),
                title = "Casio fx-991EX Scientific Calculator",
                description = "Lost my classwiz scientific calculator during the Physics semester lab examination. It has 'Rohan ME-3' written in marker on the back.",
                category = ItemCategory.ELECTRONICS,
                type = ItemType.LOST,
                campusLocation = "Block C - Science & Labs",
                datePosted = "Yesterday, 3:30 PM",
                timestamp = System.currentTimeMillis() - 3600000 * 18,
                reporterName = "Rohan Verma",
                reporterContact = "+91 98765 22002",
                status = ItemStatus.OPEN,
                aiTags = listOf("Casio", "Calculator", "Electronics", "Exam Essential"),
                claimVerificationQuestion = "What name or roll number is written on the back cover in permanent marker?"
            ),
            CampusItem(
                id = UUID.randomUUID().toString(),
                title = "Student ID Card - Ananya Sharma (CS Dept)",
                description = "Found near the billing counter in the main food court. Blue lanyard with college crest.",
                category = ItemCategory.ID_CARDS,
                type = ItemType.FOUND,
                campusLocation = "Main Cafeteria / Food Court",
                datePosted = "Today, 1:45 PM",
                timestamp = System.currentTimeMillis() - 3600000 * 1,
                safeLocation = "Main Cafeteria / Food Court Manager Desk",
                reporterName = "Pooja Gupta",
                reporterContact = "+91 98765 33003",
                status = ItemStatus.CLAIM_PENDING,
                claimantName = "Ananya Sharma",
                claimantContact = "+91 98765 99009",
                claimantStudentId = "CS-2024-042",
                claimAnswer = "Roll: CS-2024-042, Valid until June 2026. Picture shows purple sweater.",
                claimTimestamp = System.currentTimeMillis() - 1800000,
                aiTags = listOf("ID Card", "Student ID", "Blue Lanyard", "CS Dept"),
                claimVerificationQuestion = "What is the roll number and expiration year on this ID card?"
            ),
            CampusItem(
                id = UUID.randomUUID().toString(),
                title = "Blue Milton Thermosteel Water Bottle (750ml)",
                description = "Lost my blue stainless steel water bottle with silver cap near the basketball court during evening practice.",
                category = ItemCategory.WATER_BOTTLES,
                type = ItemType.LOST,
                campusLocation = "Sports Ground & Pavilion",
                datePosted = "Yesterday, 6:00 PM",
                timestamp = System.currentTimeMillis() - 3600000 * 16,
                reporterName = "Kabir Singh",
                reporterContact = "+91 98765 44004",
                status = ItemStatus.OPEN,
                aiTags = listOf("Milton", "Blue", "Flask", "Sports Ground"),
                claimVerificationQuestion = "Are there any scratches or unique marks on the bottom rim?"
            ),
            CampusItem(
                id = UUID.randomUUID().toString(),
                title = "Blue Insulated Bottle found at Basketball Court",
                description = "Found a blue steel water bottle on the bleachers after the basketball tournament match. Kept at sports office.",
                category = ItemCategory.WATER_BOTTLES,
                type = ItemType.FOUND,
                campusLocation = "Sports Ground & Pavilion",
                datePosted = "Yesterday, 7:15 PM",
                timestamp = System.currentTimeMillis() - 3600000 * 15,
                safeLocation = "Indoor Sports Complex - Front Desk",
                reporterName = "Coach Vikram",
                reporterContact = "+91 98765 55005",
                status = ItemStatus.VERIFIED,
                claimantName = "Kabir Singh",
                claimantContact = "+91 98765 44004",
                claimantStudentId = "ME-2023-118",
                claimAnswer = "Milton Thermosteel 750ml, has small dent on the silver screw cap.",
                claimTimestamp = System.currentTimeMillis() - 3600000 * 4,
                aiTags = listOf("Milton", "Blue", "Flask", "Sports Ground"),
                claimVerificationQuestion = "What is the exact brand name and color of the bottle?"
            ),
            CampusItem(
                id = UUID.randomUUID().toString(),
                title = "Royal Enfield Bike Key with Iron Man Keychain",
                description = "Lost bike key somewhere between parking lot and Block A entrance stairs.",
                category = ItemCategory.KEYS,
                type = ItemType.LOST,
                campusLocation = "Campus Bus Stand & Parking",
                datePosted = "2 days ago",
                timestamp = System.currentTimeMillis() - 3600000 * 48,
                reporterName = "Aditya Joshi",
                reporterContact = "+91 98765 66006",
                status = ItemStatus.RESOLVED,
                claimantName = "Aditya Joshi",
                claimantContact = "+91 98765 66006",
                claimantStudentId = "EE-2022-089",
                claimAnswer = "Iron Man red helmet keychain with small silver lock key attached.",
                claimTimestamp = System.currentTimeMillis() - 3600000 * 24,
                aiTags = listOf("Keys", "Bike Key", "Keychain", "Parking"),
                claimVerificationQuestion = "Describe the keychain and how many keys are on the ring."
            ),
            CampusItem(
                id = UUID.randomUUID().toString(),
                title = "Set of 2 Keys with Marvel Keychain",
                description = "Found near the two-wheeler parking shed near tree #4. Handed over to Gate 1 security guard.",
                category = ItemCategory.KEYS,
                type = ItemType.FOUND,
                campusLocation = "Campus Bus Stand & Parking",
                datePosted = "2 days ago",
                timestamp = System.currentTimeMillis() - 3600000 * 46,
                safeLocation = "Main Security Gate 1 - Lost & Found Office",
                reporterName = "Security Officer Ramesh",
                reporterContact = "+91 98765 77007",
                status = ItemStatus.RESOLVED,
                claimantName = "Aditya Joshi",
                claimantContact = "+91 98765 66006",
                claimantStudentId = "EE-2022-089",
                claimAnswer = "Iron Man red helmet keychain with small silver lock key attached.",
                claimTimestamp = System.currentTimeMillis() - 3600000 * 24,
                aiTags = listOf("Keys", "Bike Key", "Keychain", "Gate 1 Security"),
                claimVerificationQuestion = "Which character is on the keychain and what is the key brand?"
            )
        )
        items.addAll(sampleItems)

        val sampleNotifs = listOf(
            CampusNotification(
                id = UUID.randomUUID().toString(),
                title = "🔔 New Found Item Alert!",
                message = "\"Space Grey MacBook Air M1\" was found at Central Library - Reading Hall. Safe at Library Front Desk.",
                itemId = sampleItems[0].id,
                itemTitle = sampleItems[0].title,
                itemLocation = sampleItems[0].campusLocation,
                type = ItemType.FOUND,
                timestamp = System.currentTimeMillis() - 3600000 * 2,
                isRead = false
            ),
            CampusNotification(
                id = UUID.randomUUID().toString(),
                title = "🔔 New Found Item Alert!",
                message = "\"Student ID Card - Ananya Sharma (CS Dept)\" was found at Main Cafeteria. Kept with Food Court Manager.",
                itemId = sampleItems[2].id,
                itemTitle = sampleItems[2].title,
                itemLocation = sampleItems[2].campusLocation,
                type = ItemType.FOUND,
                timestamp = System.currentTimeMillis() - 3600000 * 1,
                isRead = false
            )
        )
        notifications.addAll(sampleNotifs)
    }

    @Synchronized
    fun getAllItems(): List<CampusItem> {
        return items.toList()
    }

    @Synchronized
    fun getItemById(id: String): CampusItem? {
        return items.find { it.id == id }
    }

    @Synchronized
    fun addItem(item: CampusItem) {
        items.add(0, item)
    }

    @Synchronized
    fun updateItemStatus(id: String, newStatus: ItemStatus) {
        items.find { it.id == id }?.status = newStatus
    }

    @Synchronized
    fun submitClaim(
        id: String,
        claimantName: String,
        claimantContact: String,
        claimantStudentId: String,
        claimAnswer: String
    ): Boolean {
        val item = items.find { it.id == id } ?: return false
        item.claimantName = claimantName
        item.claimantContact = claimantContact
        item.claimantStudentId = claimantStudentId
        item.claimAnswer = claimAnswer
        item.claimTimestamp = System.currentTimeMillis()
        item.status = ItemStatus.CLAIM_PENDING
        return true
    }

    @Synchronized
    fun verifyClaim(id: String): Boolean {
        val item = items.find { it.id == id } ?: return false
        item.status = ItemStatus.VERIFIED
        return true
    }

    @Synchronized
    fun resolveItem(id: String): Boolean {
        val item = items.find { it.id == id } ?: return false
        item.status = ItemStatus.RESOLVED
        return true
    }

    @Synchronized
    fun filterItems(
        type: ItemType? = null,
        category: ItemCategory? = null,
        location: String? = null,
        searchQuery: String? = null
    ): List<CampusItem> {
        return items.filter { item ->
            val matchType = type == null || item.type == type
            val matchCategory = category == null || category == ItemCategory.ALL || item.category == category
            val matchLocation = location.isNullOrBlank() || item.campusLocation.contains(location, ignoreCase = true)
            val matchSearch = searchQuery.isNullOrBlank() ||
                    item.title.contains(searchQuery, ignoreCase = true) ||
                    item.description.contains(searchQuery, ignoreCase = true) ||
                    item.campusLocation.contains(searchQuery, ignoreCase = true) ||
                    item.aiTags.any { it.contains(searchQuery, ignoreCase = true) }

            matchType && matchCategory && matchLocation && matchSearch
        }
    }

    @Synchronized
    fun getAiMatches(): List<AiMatchResult> {
        val lostItems = items.filter { it.type == ItemType.LOST && it.status == ItemStatus.OPEN }
        val foundItems = items.filter { it.type == ItemType.FOUND && it.status == ItemStatus.OPEN }

        val allMatches = mutableListOf<AiMatchResult>()
        for (lost in lostItems) {
            allMatches.addAll(CampusAiEngine.findMatches(lost, foundItems))
        }
        return allMatches.sortedByDescending { it.matchPercentage }
    }

    @Synchronized
    fun getNotifications(): List<CampusNotification> {
        return notifications.sortedByDescending { it.timestamp }
    }

    @Synchronized
    fun addNotification(notif: CampusNotification) {
        notifications.add(0, notif)
    }

    @Synchronized
    fun getUnreadNotificationCount(): Int {
        return notifications.count { !it.isRead }
    }

    @Synchronized
    fun markAllNotificationsAsRead() {
        notifications.forEach { it.isRead = true }
    }

    @Synchronized
    fun markNotificationAsRead(id: String) {
        notifications.find { it.id == id }?.isRead = true
    }
}
