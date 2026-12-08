package com.example.callerinsight.data

import android.content.Context

/** [KeyValueStore] backed by a private SharedPreferences file. Data stays on this device. */
class SharedPrefsKeyValueStore(context: Context) : KeyValueStore {

    private val prefs = context.applicationContext.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    override fun readStrings(key: String): Set<String> =
        prefs.getStringSet(key, null)?.toSet() ?: emptySet()

    override fun writeStrings(key: String, values: Set<String>) {
        // SharedPreferences keeps the set it is given, so a copy is stored to avoid aliasing.
        prefs.edit().putStringSet(key, HashSet(values)).apply()
    }

    private companion object {
        const val FILE_NAME = "caller_insight"
    }
}
