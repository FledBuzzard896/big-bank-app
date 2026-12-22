package com.example.bigbank.utils

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

class SessionManager(context: Context) {
    private val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build()

    private val prefs = EncryptedSharedPreferences.create(
        context,
        "sessions_prefs",
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
    )

    fun saveUserSession(userId: Long) {
        prefs.edit().putLong("USER_ID", userId).apply()
    }

    fun getUserId(): Long {
        return prefs.getLong("USER_ID", -1L)
    }

    fun logout() {
        prefs.edit().clear().commit()
    }
}