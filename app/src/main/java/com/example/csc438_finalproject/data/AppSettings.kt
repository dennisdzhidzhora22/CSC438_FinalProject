package com.example.csc438_finalproject.data

import android.content.Context
import androidx.core.content.edit

// The three theme choices in Settings
enum class ThemeMode(val label: String) {
    System("Match system's current theme"),
    Light("Light mode"),
    Dark("Dark mode"),
}

// This saves the user's settings on the phone so they stay the same after the app is closed
class AppSettings(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    // This is the theme the user picked, it uses the phone's setting until they choose one
    var themeMode: ThemeMode
        get() = ThemeMode.entries.firstOrNull { it.name == prefs.getString("themeMode", null) }
            ?: ThemeMode.System
        set(value) = prefs.edit { putString("themeMode", value.name) }
}