package com.example.android_project2.data.model

enum class ItemType(val label: String) {
    LOST("Lost"),
    FOUND("Found")
}

enum class ItemStatus(val label: String) {
    OPEN("Open"),
    CLAIM_PENDING("Claim Pending"),
    VERIFIED("Verified"),
    CLAIMED("Claimed"),
    RESOLVED("Resolved")
}

enum class ItemCategory(val displayName: String, val emoji: String) {
    ALL("All Categories", "✨"),
    ELECTRONICS("Electronics", "💻"),
    ID_CARDS("ID & Cards", "🪪"),
    KEYS("Keys", "🔑"),
    BAGS_WALLETS("Bags & Wallets", "🎒"),
    BOOKS_STATIONERY("Books & Notes", "📚"),
    CLOTHING_ACCESSORIES("Clothing & Wearables", "🧢"),
    WATER_BOTTLES("Bottles & Flasks", "🍶"),
    OTHER("Other Essentials", "📦")
}
