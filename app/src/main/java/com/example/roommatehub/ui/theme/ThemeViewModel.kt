package com.example.roommatehub.ui.theme

import android.app.Application
import android.util.Log
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.roommatehub.data.local.ThemePreference
import com.example.roommatehub.data.local.ThemePreferences
import java.io.IOException
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ThemeViewModel(application: Application) : AndroidViewModel(application) {
    private val preferences = ThemePreferences(application)

    val preference: StateFlow<ThemePreference?> = preferences.preference
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch {
            try {
                preferences.setDarkMode(enabled)
            } catch (error: IOException) {
                Log.e("ThemePreferences", "Could not save appearance preference", error)
                Toast.makeText(
                    getApplication<Application>(),
                    "Não foi possível salvar a aparência. Tente novamente.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }
}
