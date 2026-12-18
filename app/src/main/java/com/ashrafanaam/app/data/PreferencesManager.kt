package com.ashrafanaam.app.data

import android.content.Context

object PreferencesManager {
    private const val PREFS_NAME = "smart_recorder_prefs"
    private const val KEY_DARK_MODE = "dark_mode"
    private const val KEY_WELCOME_SHOWN = "welcome_shown_v1"

    fun isDarkMode(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getBoolean(KEY_DARK_MODE, false)

    fun setDarkMode(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putBoolean(KEY_DARK_MODE, enabled).apply()
    }

    fun isWelcomeShown(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getBoolean(KEY_WELCOME_SHOWN, false)

    fun markWelcomeShown(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putBoolean(KEY_WELCOME_SHOWN, true).apply()
    }
}
