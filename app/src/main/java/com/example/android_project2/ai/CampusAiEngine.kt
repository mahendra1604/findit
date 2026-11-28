package com.example.android_project2.ai

import android.content.Context
import com.example.android_project2.data.model.AiMatchResult
import com.example.android_project2.data.model.CampusItem
import com.example.android_project2.data.model.ChatMessage
import com.example.android_project2.data.model.ItemCategory
import com.example.android_project2.data.model.ItemType
import com.example.android_project2.data.model.SenderType
import org.json.JSONObject
import java.util.Locale
import kotlin.math.min

object CampusAiEngine {

    /**
     * Multimodal/Text analysis using LLM with automatic on-device fallback.
     */
    suspend fun analyzeItemDescriptionWithQwen(
        context: Context,
        title: String,
        description: String
    ): AnalysisResult {
        val fallback = analyzeItemDescription(title, description)
        if (!QwenConfig.isEnabled(context)) return fallback

        val systemPrompt = """
            You are an expert AI parser for a campus lost and found system.
            Analyze the user's item title and description.
            Output ONLY valid JSON with no markdown wrapping and no additional text:
            {
              "category": "ELECTRONICS" | "ID_CARDS" | "KEYS" | "BAGS_WALLETS" | "BOOKS_STATIONERY" | "CLOTHING_ACCESSORIES" | "WATER_BOTTLES" | "OTHER",
              "tags": ["tag1", "tag2", "tag3"],
              "verificationQuestion": "A clever challenge question asking for a specific detail to verify real ownership without revealing the answer."
            }
        """.trimIndent()

        val userMessage = "Title: $title\nDescription: $description"

        val qwenResponse = QwenClient.chatCompletion(context, systemPrompt, userMessage)
        if (qwenResponse.isNullOrBlank()) {
            return fallback
        }

        return try {
            val cleanJson = qwenResponse
                .replace("```json", "")
                .replace("```", "")
                .trim()

            val json = JSONObject(cleanJson)
            val catStr = json.optString("category", fallback.suggestedCategory.name)
            val category = try {
                ItemCategory.valueOf(catStr.uppercase(Locale.ROOT))
            } catch (e: Exception) {
                fallback.suggestedCategory
            }

            val tagsArray = json.optJSONArray("tags")
            val tags = mutableListOf<String>()
            if (tagsArray != null) {
                for (i in 0 until tagsArray.length()) {
                    tags.add(tagsArray.getString(i))
                }
            }
            if (tags.isEmpty()) {
                tags.addAll(fallback.aiTags)
            }

            val question = json.optString("verificationQuestion", fallback.generatedVerificationQuestion)

            AnalysisResult(
                suggestedCategory = category,
                aiTags = tags.distinct(),
                generatedVerificationQuestion = question,
                isPoweredByQwen = true
            )
        } catch (e: Exception) {
            fallback
        }
    }

    /**
     * AI-based Automatic Tag & Detail Extraction (Rule & Heuristics Fallback)
     */
    fun analyzeItemDescription(title: String, description: String): AnalysisResult {
        val combinedText = "$title $description".lowercase(Locale.ROOT)
        
        val category = when {
            containsAny(combinedText, "laptop", "macbook", "phone", "iphone", "samsung", "charger", "earbuds", "airpods", "headphone", "calculator", "ipad", "tablet", "watch", "smartwatch", "pen drive", "usb") -> ItemCategory.ELECTRONICS
            containsAny(combinedText, "id", "card", "license", "pan", "aadhar", "college id", "student card", "metro card", "atm") -> ItemCategory.ID_CARDS
            containsAny(combinedText, "key", "keys", "keychain", "bike key", "room key", "dorm key") -> ItemCategory.KEYS
            containsAny(combinedText, "bag", "backpack", "wallet", "purse", "pouch", "tote") -> ItemCategory.BAGS_WALLETS
            containsAny(combinedText, "book", "notebook", "notes", "register", "pen", "textbook", "diary") -> ItemCategory.BOOKS_STATIONERY
            containsAny(combinedText, "jacket", "hoodie", "cap", "sweater", "umbrella", "glasses", "spectacles", "shirt") -> ItemCategory.CLOTHING_ACCESSORIES
            containsAny(combinedText, "bottle", "flask", "water bottle", "milton", "thermos") -> ItemCategory.WATER_BOTTLES
            else -> ItemCategory.OTHER
        }

        val colors = listOf("black", "blue", "red", "green", "white", "silver", "grey", "gray", "yellow", "pink", "purple", "brown", "navy")
        val foundColors = colors.filter { combinedText.contains(it) }

        val brands = listOf("apple", "samsung", "dell", "hp", "lenovo", "boat", "sony", "casio", "nike", "adidas", "wildcraft", "milton", "fastrack")
        val foundBrands = brands.filter { combinedText.contains(it) }

        val tags = mutableListOf<String>()
        tags.addAll(foundBrands.map { it.replaceFirstChar { c -> c.uppercase() } })
        tags.addAll(foundColors.map { "${it.replaceFirstChar { c -> c.uppercase() }} color" })
        if (tags.isEmpty()) {
            tags.add("Campus Verified")
            tags.add(category.displayName)
        }

        val verificationQuestion = generateVerificationQuestion(title, category, combinedText)

        return AnalysisResult(
            suggestedCategory = category,
            aiTags = tags.distinct(),
            generatedVerificationQuestion = verificationQuestion,
            isPoweredByQwen = false
        )
    }

    fun generateVerificationQuestion(title: String, category: ItemCategory, details: String): String {
        return when (category) {
            ItemCategory.ELECTRONICS -> "What is the lock screen wallpaper, case design, or any unique scratch on this device?"
            ItemCategory.BAGS_WALLETS -> "Can you name 2 specific items kept inside the main or secret compartment?"
            ItemCategory.KEYS -> "Describe any keychain, logo, or distinct marking attached to these keys."
            ItemCategory.ID_CARDS -> "What is the branch/department and full name printed on the card?"
            ItemCategory.WATER_BOTTLES -> "Are there any stickers, dents, or brand engravings on the cap/body?"
            ItemCategory.BOOKS_STATIONERY -> "What subject/course or name is written on the first page?"
            else -> "Describe a distinct identifying feature or mark on this $title."
        }
    }

    fun findMatches(lostItem: CampusItem, foundItems: List<CampusItem>): List<AiMatchResult> {
        val results = mutableListOf<AiMatchResult>()

        for (found in foundItems) {
            if (found.type != ItemType.FOUND) continue

            var score = 0
            val reasons = mutableListOf<String>()

            if (lostItem.category == found.category) {
                score += 30
                reasons.add("Exact Category Match: ${lostItem.category.displayName}")
            }

            val lostLoc = lostItem.campusLocation.lowercase(Locale.ROOT)
            val foundLoc = found.campusLocation.lowercase(Locale.ROOT)
            if (lostLoc == foundLoc) {
                score += 30
                reasons.add("Reported at the exact same campus location (${lostItem.campusLocation})")
            } else if (haveCommonLocationKeywords(lostLoc, foundLoc)) {
                score += 20
                reasons.add("High location proximity (${lostItem.campusLocation} ~ ${found.campusLocation})")
            }

            val lostTokens = extractTokens("${lostItem.title} ${lostItem.description} ${lostItem.aiTags.joinToString(" ")}")
            val foundTokens = extractTokens("${found.title} ${found.description} ${found.aiTags.joinToString(" ")}")
            val commonTokens = lostTokens.intersect(foundTokens)
            if (commonTokens.isNotEmpty()) {
                val tokenScore = min(30, commonTokens.size * 10)
                score += tokenScore
                reasons.add("Matched keywords: ${commonTokens.take(3).joinToString(", ")}")
            }

            val timeDiffHours = kotlin.math.abs(lostItem.timestamp - found.timestamp) / (1000 * 60 * 60)
            if (timeDiffHours <= 48) {
                score += 10
                reasons.add("Reported within 48 hours of each other")
            }

            if (score >= 40) {
                results.add(
                    AiMatchResult(
                        lostItem = lostItem,
                        foundItem = found,
                        matchPercentage = min(98, score),
                        matchingReasons = reasons
                    )
                )
            }
        }

        return results.sortedByDescending { it.matchPercentage }
    }

    /**
     * AI Campus Assistant natural language query handler with LLM and multi-turn history.
     */
    suspend fun answerQueryWithQwen(
        context: Context,
        query: String,
        history: List<ChatMessage>,
        allItems: List<CampusItem>
    ): QueryResponse {
        val fallback = answerQuery(query, allItems)
        val activePreset = QwenConfig.getActivePreset(context)

        if (!QwenConfig.isEnabled(context) || activePreset == QwenConfig.PRESET_OFFLINE) {
            return QueryResponse(
                text = fallback.text,
                matchedItems = fallback.matchedItems,
                modelName = "On-Device Smart AI"
            )
        }

        val systemPrompt = buildSystemPrompt(allItems)

        val historyPayload = history.filter { !it.isTyping }.takeLast(6).map {
            QwenClient.MessagePayload(
                role = if (it.sender == SenderType.USER) "user" else "assistant",
                content = it.text
            )
        }

        val qwenReply = QwenClient.chatCompletionWithHistory(context, systemPrompt, historyPayload, query)
        val modelDisplayName = when (activePreset) {
            QwenConfig.PRESET_FREE_CLOUD -> "⚡ Campus AI (Cloud LLM)"
            QwenConfig.PRESET_OPENROUTER -> "🚀 Qwen 2.5 Instruct"
            QwenConfig.PRESET_OLLAMA -> "💻 Qwen Local (Ollama)"
            QwenConfig.PRESET_CUSTOM -> "⚙️ ${QwenConfig.getModel(context)}"
            else -> "🤖 LLM Assistant"
        }

        if (qwenReply.isNullOrBlank()) {
            return QueryResponse(
                text = fallback.text,
                matchedItems = fallback.matchedItems,
                modelName = "$modelDisplayName (Offline Fallback)"
            )
        }

        val matchedItems = findMentionedOrRelevantItems(query, qwenReply, allItems)

        return QueryResponse(
            text = qwenReply,
            matchedItems = matchedItems,
            modelName = modelDisplayName
        )
    }

    private fun buildSystemPrompt(allItems: List<CampusItem>): String {
        val itemsList = allItems.take(12).joinToString("\n") {
            "- [${it.type.label.uppercase()}] ${it.title} | Category: ${it.category.displayName} | Location: ${it.campusLocation} | Status: ${it.status.label}${if (!it.safeLocation.isNullOrBlank()) " | Safe Custody: " + it.safeLocation else ""}"
        }

        return """
You are the official "FindIt Campus AI" Assistant — an intelligent, helpful, and empathetic AI chatbot powered by an LLM model, assisting university students, faculty, and staff with lost and found inquiries.

Campus Key Information:
- Campus Security Office: Located at Gate 1 (Admin Block, Ground Floor). Open 24/7. Phone: +91 98765 43210.
- How to Claim: To claim any found item, tap the item card, click 'Claim This Item', and answer the AI Ownership Verification question.
- How to Post: Students can tap the '+' (Post Item) tab in the bottom bar to publish a Lost or Found item with AI Auto-Tagging.
- Safe Custody: Handed-over items are kept with the Central Library Librarian Desk or Gate 1 Security Desk.

Live Campus Database (Active Reports):
$itemsList

Instructions:
1. Answer questions directly, warmly, and concisely (2 to 4 sentences).
2. If the user mentions losing or finding an item, check if there are matching reports in the Live Campus Database above.
3. If an item matches, tell the user the item was reported and mention where it was seen or where it is safely stored.
4. If no match exists, guide the student to post a report using the '+' button in the bottom navigation bar and check with Gate 1 Security.
5. Use markdown formatting (bold, bullet points) where appropriate to make information easy to read.
""".trimIndent()
    }

    private fun findMentionedOrRelevantItems(query: String, response: String, allItems: List<CampusItem>): List<CampusItem> {
        val combined = "$query $response".lowercase(Locale.ROOT)
        return allItems.filter { item ->
            val titleMatches = item.title.lowercase(Locale.ROOT).split(" ").any { word ->
                word.length > 3 && combined.contains(word)
            }
            val locMatches = item.campusLocation.lowercase(Locale.ROOT).split(" ").any { word ->
                word.length > 4 && combined.contains(word)
            }
            val tagMatches = item.aiTags.any { tag ->
                tag.length > 3 && combined.contains(tag.lowercase(Locale.ROOT))
            }
            titleMatches || (locMatches && tagMatches)
        }.take(3)
    }

    /**
     * Fallback offline query handler with smart conversational responses
     */
    fun answerQuery(query: String, allItems: List<CampusItem>): QueryResponse {
        val q = query.lowercase(Locale.ROOT).trim()

        if (q.contains("security") || q.contains("office") || q.contains("where to submit") || q.contains("guard") || q.contains("admin")) {
            return QueryResponse(
                text = "The Central Campus Security Office is located at Gate 1 (Ground Floor, Admin Block). It is open 24/7 with telephone helpline +91 98765 43210. You can submit found belongings or inspect held items there with your student ID.",
                matchedItems = emptyList(),
                modelName = "Campus Assistant AI"
            )
        }

        if (q.contains("how to claim") || q.contains("claim") || q.contains("verify")) {
            return QueryResponse(
                text = "To claim a found item:\n1. Tap the item card in the Campus Feed\n2. Click 'Claim This Item (Verify Ownership)'\n3. Answer the AI Ownership Verification Challenge\n4. Once verified, the reporter or campus security will release the item to you.",
                matchedItems = emptyList(),
                modelName = "Campus Assistant AI"
            )
        }

        if (q.contains("post") || q.contains("report") || q.contains("how to lost") || q.contains("how to report")) {
            return QueryResponse(
                text = "To publish a Lost or Found item, tap the '+' (Post Item) tab in the bottom bar. Enter a title and description, then tap 'Run AI Auto-Analysis' to automatically generate categories, tags, and ownership verification questions!",
                matchedItems = emptyList(),
                modelName = "Campus Assistant AI"
            )
        }

        val tokens = extractTokens(q)
        val matched = allItems.filter { item ->
            val itemText = "${item.title} ${item.description} ${item.campusLocation} ${item.category.displayName}".lowercase(Locale.ROOT)
            tokens.any { token -> token.length > 2 && itemText.contains(token) }
        }.take(3)

        val replyText = if (matched.isNotEmpty()) {
            "I checked our live campus lost & found database and found ${matched.size} relevant report(s) matching your inquiry. Tap any item below for complete location and reporter details:"
        } else {
            "I checked all active Campus Lost & Found records, but didn't find an exact match for '$query'. I recommend posting a report using the '+' button in the bottom navigation bar so anyone finding it can reach you immediately!"
        }

        return QueryResponse(
            text = replyText,
            matchedItems = matched,
            modelName = "Campus Assistant AI"
        )
    }

    private fun extractTokens(text: String): Set<String> {
        val stopWords = setOf("the", "and", "with", "from", "near", "have", "lost", "found", "item", "this", "that", "was", "for", "are", "where")
        return text.lowercase(Locale.ROOT)
            .split(Regex("[^a-zA-Z0-9]+"))
            .filter { it.length > 2 && !stopWords.contains(it) }
            .toSet()
    }

    private fun haveCommonLocationKeywords(loc1: String, loc2: String): Boolean {
        val buildings = listOf("library", "cafeteria", "canteen", "block a", "block b", "block c", "auditorium", "sports", "hostel", "gate")
        return buildings.any { loc1.contains(it) && loc2.contains(it) }
    }

    private fun containsAny(text: String, vararg keywords: String): Boolean {
        return keywords.any { text.contains(it) }
    }

    data class AnalysisResult(
        val suggestedCategory: ItemCategory,
        val aiTags: List<String>,
        val generatedVerificationQuestion: String,
        val isPoweredByQwen: Boolean = false
    )

    data class QueryResponse(
        val text: String,
        val matchedItems: List<CampusItem>,
        val modelName: String = "Campus AI"
    )
}
