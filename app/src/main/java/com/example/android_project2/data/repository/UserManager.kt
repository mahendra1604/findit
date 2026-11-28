package com.example.android_project2.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.example.android_project2.data.model.AuthProvider
import com.example.android_project2.data.model.UserProfile
import org.json.JSONObject
import java.util.UUID

object UserManager {

    private const val PREFS_NAME = "findit_user_prefs"
    private const val KEY_CURRENT_USER = "current_user_json"
    private const val KEY_REGISTERED_USERS = "registered_users_json"

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    @Synchronized
    fun getCurrentUser(context: Context): UserProfile? {
        val jsonStr = getPrefs(context).getString(KEY_CURRENT_USER, null) ?: return null
        return try {
            val obj = JSONObject(jsonStr)
            UserProfile(
                id = obj.getString("id"),
                name = obj.getString("name"),
                email = obj.getString("email"),
                studentId = obj.optString("studentId", ""),
                phone = obj.optString("phone", ""),
                photoUrl = if (obj.has("photoUrl") && !obj.isNull("photoUrl")) obj.getString("photoUrl") else null,
                provider = AuthProvider.valueOf(obj.optString("provider", AuthProvider.EMAIL.name)),
                joinedDate = obj.optLong("joinedDate", System.currentTimeMillis())
            )
        } catch (e: Exception) {
            null
        }
    }

    @Synchronized
    fun saveCurrentUser(context: Context, user: UserProfile) {
        val obj = JSONObject().apply {
            put("id", user.id)
            put("name", user.name)
            put("email", user.email)
            put("studentId", user.studentId)
            put("phone", user.phone)
            put("photoUrl", user.photoUrl)
            put("provider", user.provider.name)
            put("joinedDate", user.joinedDate)
        }
        getPrefs(context).edit().putString(KEY_CURRENT_USER, obj.toString()).apply()
    }

    @Synchronized
    fun signInWithGoogle(context: Context, name: String, email: String, studentId: String = ""): UserProfile {
        val existing = getCurrentUser(context)
        val profile = UserProfile(
            id = existing?.id ?: UUID.randomUUID().toString(),
            name = name,
            email = email,
            studentId = if (studentId.isNotEmpty()) studentId else "STU-" + Math.abs(email.hashCode() % 100000),
            phone = existing?.phone ?: "+91 98765 00123",
            photoUrl = null,
            provider = AuthProvider.GOOGLE
        )
        saveCurrentUser(context, profile)
        return profile
    }

    @Synchronized
    fun registerWithEmail(
        context: Context,
        name: String,
        email: String,
        studentId: String,
        phone: String,
        password: String
    ): Result<UserProfile> {
        if (email.isBlank() || !email.contains("@")) {
            return Result.failure(IllegalArgumentException("Please enter a valid email address"))
        }
        if (password.length < 4) {
            return Result.failure(IllegalArgumentException("Password must be at least 4 characters"))
        }

        val profile = UserProfile(
            id = UUID.randomUUID().toString(),
            name = name.trim(),
            email = email.trim().lowercase(),
            studentId = studentId.trim().uppercase(),
            phone = phone.trim(),
            provider = AuthProvider.EMAIL
        )
        saveCurrentUser(context, profile)
        return Result.success(profile)
    }

    @Synchronized
    fun loginWithEmail(context: Context, email: String, password: String): Result<UserProfile> {
        val cleanEmail = email.trim().lowercase()
        if (cleanEmail.isBlank() || !cleanEmail.contains("@")) {
            return Result.failure(IllegalArgumentException("Invalid email format"))
        }
        if (password.length < 4) {
            return Result.failure(IllegalArgumentException("Invalid password"))
        }

        // Retrieve existing or create session with college domain
        val existing = getCurrentUser(context)
        val name = if (existing != null && existing.email == cleanEmail) existing.name else cleanEmail.substringBefore("@").replace(".", " ").capitalizeWords()
        val studentId = if (existing != null && existing.email == cleanEmail) existing.studentId else "CS-2024-0" + (Math.abs(cleanEmail.hashCode()) % 900 + 100)
        val phone = if (existing != null && existing.email == cleanEmail) existing.phone else "+91 98765 43210"

        val profile = UserProfile(
            id = existing?.id ?: UUID.randomUUID().toString(),
            name = name,
            email = cleanEmail,
            studentId = studentId,
            phone = phone,
            provider = AuthProvider.EMAIL
        )
        saveCurrentUser(context, profile)
        return Result.success(profile)
    }

    @Synchronized
    fun continueAsGuest(context: Context): UserProfile {
        val guest = UserProfile(
            id = "guest_" + UUID.randomUUID().toString().take(6),
            name = "Campus Student",
            email = "guest@campus.edu",
            studentId = "CAMPUS-GUEST",
            phone = "",
            provider = AuthProvider.GUEST
        )
        saveCurrentUser(context, guest)
        return guest
    }

    @Synchronized
    fun signOut(context: Context) {
        getPrefs(context).edit().remove(KEY_CURRENT_USER).apply()
    }

    fun getUserInitials(name: String): String {
        val parts = name.trim().split(" ").filter { it.isNotEmpty() }
        return when {
            parts.isEmpty() -> "U"
            parts.size == 1 -> parts[0].take(2).uppercase()
            else -> (parts[0].take(1) + parts[1].take(1)).uppercase()
        }
    }

    private fun String.capitalizeWords(): String = split(" ").joinToString(" ") { it.replaceFirstChar { c -> c.uppercase() } }
}
