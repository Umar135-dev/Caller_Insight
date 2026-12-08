package com.example.callerinsight.data

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate

/** The theme the user chooses in Settings. SYSTEM follows the phone's light or dark setting. */
enum class ThemeMode(val nightMode: Int) {
    SYSTEM(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM),
    LIGHT(AppCompatDelegate.MODE_NIGHT_NO),
    DARK(AppCompatDelegate.MODE_NIGHT_YES);

    companion object {
        fun fromStored(value: String?): ThemeMode =
            entries.firstOrNull { it.name == value } ?: SYSTEM
    }
}

/**
 * User settings stored on this device only. Nothing here is sent anywhere.
 *
 * SharedPreferences keeps its values in memory after the first load. Writes use apply(),
 * which does not block the main thread.
 */
class AppPreferences(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    var themeMode: ThemeMode
        get() = ThemeMode.fromStored(prefs.getString(KEY_THEME, null))
        set(value) {
            prefs.edit().putString(KEY_THEME, value.name).apply()
        }

    /** Off by default. Calls are rejected only when the user turns this on. */
    var blockingEnabled: Boolean
        get() = prefs.getBoolean(KEY_BLOCKING, false)
        set(value) {
            prefs.edit().putBoolean(KEY_BLOCKING, value).apply()
        }

    private companion object {
        const val FILE_NAME = "caller_insight_settings"
        const val KEY_THEME = "theme_mode"
        const val KEY_BLOCKING = "block_blocklisted_calls"
    }
}