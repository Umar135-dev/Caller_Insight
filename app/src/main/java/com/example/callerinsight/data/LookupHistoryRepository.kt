package com.example.callerinsight.data

import com.example.callerinsight.util.PakistanPhoneNumber


class LookupHistoryRepository(
    private val store: KeyValueStore,
    private val clock: () -> Long = { System.currentTimeMillis() },
) {

    data class LookupRecord(val e164: String, val searchedAtMillis: Long)

    fun recent(): List<LookupRecord> =
        store.readStrings(KEY_HISTORY)
            .mapNotNull { decode(it) }
            .sortedByDescending { it.searchedAtMillis }

    /** Records a lookup. Returns null, and stores nothing, when the input is not a valid number. */
    fun record(rawNumber: String): LookupRecord? {
        val parsed = PakistanPhoneNumber.parse(rawNumber) as? PakistanPhoneNumber.ParseResult.Valid ?: return null
        val record = LookupRecord(e164 = parsed.e164, searchedAtMillis = clock())
        val updated = listOf(record) + recent().filterNot { it.e164 == parsed.e164 }
        store.writeStrings(KEY_HISTORY, updated.take(MAX_RECORDS).mapTo(HashSet()) { encode(it) })
        return record
    }

    fun clear() {
        store.writeStrings(KEY_HISTORY, emptySet())
    }

    companion object {
        internal const val KEY_HISTORY = "lookup_history"
        const val MAX_RECORDS = 20

        internal fun encode(record: LookupRecord): String =
            "${record.e164}$STORED_SEPARATOR${record.searchedAtMillis}"

        internal fun decode(line: String): LookupRecord? {
            val parts = line.split(STORED_SEPARATOR)
            if (parts.size != 2 || !PAKISTAN_E164.matches(parts[0])) return null
            val searchedAt = parts[1].toLongOrNull() ?: return null
            return LookupRecord(e164 = parts[0], searchedAtMillis = searchedAt)
        }
    }
}
