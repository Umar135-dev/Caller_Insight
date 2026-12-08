package com.example.callerinsight.data

import com.example.callerinsight.util.PakistanPhoneNumber


data class BlockedNumber(
    val e164: String,
    val label: String,
    val addedAtMillis: Long,
)


class BlocklistRepository(
    private val store: KeyValueStore,
    private val clock: () -> Long = { System.currentTimeMillis() },
) {

    sealed interface AddResult {
        data class Added(val entry: BlockedNumber) : AddResult
        data object AlreadyBlocked : AddResult
        data object InvalidNumber : AddResult
        data object LimitReached : AddResult
    }

    /** Newest first. Damaged stored rows are skipped rather than crashing the screen. */
    fun entries(): List<BlockedNumber> =
        store.readStrings(KEY_ENTRIES)
            .mapNotNull { decode(it) }
            .sortedByDescending { it.addedAtMillis }

    fun isBlocked(rawNumber: String): Boolean {
        val e164 = normalize(rawNumber) ?: return false
        return entries().any { it.e164 == e164 }
    }

    fun add(rawNumber: String, label: String = ""): AddResult {
        val e164 = normalize(rawNumber) ?: return AddResult.InvalidNumber
        val current = entries()
        if (current.any { it.e164 == e164 }) return AddResult.AlreadyBlocked
        if (current.size >= MAX_ENTRIES) return AddResult.LimitReached

        val entry = BlockedNumber(
            e164 = e164,
            label = label.trim().take(MAX_LABEL_LENGTH),
            addedAtMillis = clock(),
        )
        save(current + entry)
        return AddResult.Added(entry)
    }

    fun remove(e164: String): Boolean {
        val current = entries()
        val remaining = current.filterNot { it.e164 == e164 }
        if (remaining.size == current.size) return false
        save(remaining)
        return true
    }

    fun clear() {
        store.writeStrings(KEY_ENTRIES, emptySet())
    }

    private fun save(entries: List<BlockedNumber>) {
        store.writeStrings(KEY_ENTRIES, entries.mapTo(HashSet()) { encode(it) })
    }

    companion object {
        internal const val KEY_ENTRIES = "blocked_numbers"
        const val MAX_ENTRIES = 500
        const val MAX_LABEL_LENGTH = 60

        internal fun normalize(rawNumber: String): String? =
            (PakistanPhoneNumber.parse(rawNumber) as? PakistanPhoneNumber.ParseResult.Valid)?.e164

        /** Stored as "e164|addedAtMillis|urlEncodedLabel". */
        internal fun encode(entry: BlockedNumber): String =
            listOf(entry.e164, entry.addedAtMillis.toString(), urlEncode(entry.label))
                .joinToString(STORED_SEPARATOR)

        internal fun decode(line: String): BlockedNumber? {
            val parts = line.split(STORED_SEPARATOR)
            if (parts.size != 3 || !PAKISTAN_E164.matches(parts[0])) return null
            val addedAt = parts[1].toLongOrNull() ?: return null
            val label = urlDecode(parts[2]) ?: return null
            return BlockedNumber(e164 = parts[0], label = label, addedAtMillis = addedAt)
        }
    }
}
