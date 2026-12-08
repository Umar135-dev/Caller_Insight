package com.example.callerinsight.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BlocklistRepositoryTest {

    private class MemoryStore : KeyValueStore {
        private val data = HashMap<String, Set<String>>()
        override fun readStrings(key: String): Set<String> = data[key].orEmpty()
        override fun writeStrings(key: String, values: Set<String>) {
            data[key] = values.toSet()
        }
    }

    private val store = MemoryStore()
    private val repository = BlocklistRepository(store) { 1_000L }

    @Test
    fun addStoresNormalizedNumberWithTrimmedLabel() {
        val added = repository.add("0300-1234567", " Spam calls ") as BlocklistRepository.AddResult.Added

        assertEquals("+923001234567", added.entry.e164)
        assertEquals("Spam calls", added.entry.label)
        assertEquals(1_000L, added.entry.addedAtMillis)
        assertEquals(1, repository.entries().size)
    }

    @Test
    fun sameNumberInAnyFormatIsStoredOnlyOnce() {
        repository.add("+92 300 1234567")

        assertTrue(repository.add("03001234567") is BlocklistRepository.AddResult.AlreadyBlocked)
        assertEquals(1, repository.entries().size)
    }

    @Test
    fun invalidAndForeignNumbersAreRejected() {
        assertTrue(repository.add("12345") is BlocklistRepository.AddResult.InvalidNumber)
        assertTrue(repository.add("+44 20 7946 0958") is BlocklistRepository.AddResult.InvalidNumber)
        assertTrue(repository.entries().isEmpty())
    }

    @Test
    fun isBlockedMatchesAcrossFormats() {
        repository.add("03001234567")

        assertTrue(repository.isBlocked("+92 300 1234567"))
        assertFalse(repository.isBlocked("+92 300 7654321"))
        assertFalse(repository.isBlocked("not a number"))
    }

    @Test
    fun removeDeletesOnlyTheMatchingNumber() {
        repository.add("03001234567")
        repository.add("03007654321")

        assertTrue(repository.remove("+923001234567"))
        assertFalse(repository.remove("+923001234567"))
        assertEquals(listOf("+923007654321"), repository.entries().map { it.e164 })
    }

    @Test
    fun labelWithSpecialCharactersSurvivesStorage() {
        val label = "Bank|Fraud 100% & ü"
        repository.add("03001234567", label)

        assertEquals(label, repository.entries().single().label)
    }

    @Test
    fun damagedStoredRowsAreSkipped() {
        store.writeStrings(
            BlocklistRepository.KEY_ENTRIES,
            setOf("garbage", "+923001234567|not-a-time|Label", "+923007654321|2000|Good"),
        )

        assertEquals(listOf("Good"), repository.entries().map { it.label })
    }

    @Test
    fun listIsCappedAtMaxEntries() {
        repeat(BlocklistRepository.MAX_ENTRIES) { index ->
            val number = "0300" + (1_000_000 + index).toString()
            assertTrue(repository.add(number) is BlocklistRepository.AddResult.Added)
        }

        assertTrue(repository.add("03009999999") is BlocklistRepository.AddResult.LimitReached)
        assertEquals(BlocklistRepository.MAX_ENTRIES, repository.entries().size)
    }
}
