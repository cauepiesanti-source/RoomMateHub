package com.example.roommatehub.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.themePreferences by preferencesDataStore(name = "theme_preferences")

/** Null darkMode means that the app follows the system until the user chooses a theme. */
data class ThemePreference(val darkMode: Boolean?)

class ThemePreferences(context: Context) {
    private val store = context.applicationContext.themePreferences
    private val darkModeKey = booleanPreferencesKey("dark_mode")

    val preference: Flow<ThemePreference> = store.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { ThemePreference(it[darkModeKey]) }

    suspend fun setDarkMode(enabled: Boolean) {
        store.edit { it[darkModeKey] = enabled }
    }
}
