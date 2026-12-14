package com.example.model

import android.content.Context

enum class AppThemeMode {
    SYSTEM,
    LIGHT,
    DARK;

    companion object {
        const val PREFS_NAME = "chronos_prefs"
        const val KEY_APP_THEME_MODE = "app_theme_mode"

        fun fromName(value: String?): AppThemeMode {
            return entries.find { it.name == value } ?: SYSTEM
        }

        fun loadFromPreferences(context: Context): AppThemeMode {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return fromName(prefs.getString(KEY_APP_THEME_MODE, null))
        }
    }
}
