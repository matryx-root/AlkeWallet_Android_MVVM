package com.example.interfazandroid

import android.content.Context
import com.example.interfazandroid.data.security.AndroidKeystoreTokenCodec

data class UserSession(
    val id: Int,
    val firstName: String,
    val lastName: String,
    val email: String,
    val accessToken: String
) {
    val fullName: String get() = "$firstName $lastName".trim()
    val initials: String
        get() = listOf(firstName, lastName)
            .filter { it.isNotBlank() }
            .map { it.first().uppercaseChar() }
            .joinToString("")
            .ifBlank { "AW" }
}

object SessionManager {
    private const val PREFS = "alke_session"
    private const val KEY_ID = "id"
    private const val KEY_FIRST_NAME = "first_name"
    private const val KEY_LAST_NAME = "last_name"
    private const val KEY_EMAIL = "email"
    private const val KEY_ACCESS_TOKEN = "access_token"

    fun save(context: Context, user: UserSession) {
        val encodedToken = AndroidKeystoreTokenCodec(context.applicationContext).encode(user.accessToken)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_ID, user.id)
            .putString(KEY_FIRST_NAME, user.firstName)
            .putString(KEY_LAST_NAME, user.lastName)
            .putString(KEY_EMAIL, user.email)
            .putString(KEY_ACCESS_TOKEN, encodedToken)
            .apply()
    }

    fun get(context: Context): UserSession? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val id = prefs.getInt(KEY_ID, 0)
        val encodedToken = prefs.getString(KEY_ACCESS_TOKEN, "") ?: ""
        val accessToken = AndroidKeystoreTokenCodec(context.applicationContext).decode(encodedToken)
        if (id == 0 || accessToken.isBlank()) return null
        return UserSession(
            id = id,
            firstName = prefs.getString(KEY_FIRST_NAME, "") ?: "",
            lastName = prefs.getString(KEY_LAST_NAME, "") ?: "",
            email = prefs.getString(KEY_EMAIL, "") ?: "",
            accessToken = accessToken
        )
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply()
    }
}
