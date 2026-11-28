package com.example.android_project2.data.model

import java.io.Serializable

data class UserProfile(
    val id: String,
    val name: String,
    val email: String,
    val studentId: String = "",
    val phone: String = "",
    val photoUrl: String? = null,
    val provider: AuthProvider = AuthProvider.EMAIL,
    val joinedDate: Long = System.currentTimeMillis()
) : Serializable

enum class AuthProvider {
    GOOGLE,
    EMAIL,
    GUEST
}