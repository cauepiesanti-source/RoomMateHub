package com.example.roommatehub.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.biometricPreferences by preferencesDataStore(
    name = "biometric_preferences"
)

class BiometricPreferences(context: Context) {

    private val applicationContext = context.applicationContext

    private fun enabledKey(uid: String) =
        booleanPreferencesKey("enabled_for_$uid")

    suspend fun isEnabled(uid: String): Boolean {
        val preferences = applicationContext
            .biometricPreferences
            .data
            .first()

        return preferences[enabledKey(uid)] ?: false
    }

    suspend fun setEnabled(uid: String, enabled: Boolean) {
        applicationContext.biometricPreferences.edit { preferences ->
            preferences[enabledKey(uid)] = enabled
        }
    }
}