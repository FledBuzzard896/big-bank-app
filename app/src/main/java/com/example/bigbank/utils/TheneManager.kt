package com.example.bigbank.utils

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

// Создаем DataStore прямо в контексте приложения
val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class ThemeManager(private val context: Context) {
    private val THEME_KEY = booleanPreferencesKey("dark_theme")

    // Поток, который сообщает, включена ли темная тема (по умолчанию false)
    val isDarkTheme: Flow<Boolean> = context.dataStore.data
        .map { preferences ->
            preferences[THEME_KEY] ?: false
        }

    // Функция для сохранения выбора
    suspend fun setDarkTheme(isDark: Boolean) {
        context.dataStore.edit { settings ->
            settings[THEME_KEY] = isDark
        }
    }
}