package com.example.callerinsight.domain

import com.example.callerinsight.data.BlockedNumber

/**
 * Matches blocklist rows against the text the user typed. Pure logic, so it can be unit tested.
 *
 * Digits match the national part of the number, so "0300 1234", "300 1234" and "+92 300 1234"
 * all find +923001234567. Letters match the label, ignoring case.
 */
object BlocklistFilter {

    fun filter(entries: List<BlockedNumber>, query: String): List<BlockedNumber> {
        val text = query.trim()
        if (text.isEmpty()) return entries

        val digits = text.filter { it in '0'..'9' }
        val needle = digits.trimStart('0').removePrefix("92")

        return entries.filter { entry ->
            val numberMatch = digits.isNotEmpty() &&
                (needle.isEmpty() || entry.e164.removePrefix("+92").contains(needle))
            val labelMatch = entry.label.contains(text, ignoreCase = true)
            numberMatch || labelMatch
        }
    }
}
