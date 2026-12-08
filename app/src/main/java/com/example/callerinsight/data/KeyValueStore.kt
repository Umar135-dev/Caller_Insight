package com.example.callerinsight.data

/** Small string-set storage. The app uses SharedPreferences; unit tests use an in-memory fake. */
interface KeyValueStore {
    fun readStrings(key: String): Set<String>
    fun writeStrings(key: String, values: Set<String>)
}
