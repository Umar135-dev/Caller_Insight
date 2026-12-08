package com.example.callerinsight.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class LookupHistoryRepositoryTest {

    private class MemoryStore : KeyValueStore {
        private val data = HashMap<String, Set<String>>()
        override fun readStrings(key: String): Set<String> = data[key].orEmpty()
        override fun writeStrings(key: String, values: Set<String>) {
            data[key] = values.toSet()
        }
    }

    // Each call advances the clock by one second, so the order of searches is unambiguous.
    private var now = 0L
    private val repository = LookupHistoryRepository(MemoryStore()) {
        now += 1_000L
        now
    }

    @Test
    fun newestSearchComesFirstAndRepeatedNumberMovesToTheTop() {
        repository.record("03001234567")
        repository.record("+92 321 1111111")
        repository.record("0300-1234567")

        assertEquals(listOf("+923001234567", "+923211111111"), repository.recent().map { it.e164 })
    }

    @Test
    fun invalidInputIsNotRecorded() {
        assertNull(repository.record("12345"))
        assertEquals(emptyList<LookupHistoryRepository.LookupRecord>(), repository.recent())
    }

    @Test
    fun historyKeepsOnlyTheMostRecentRecords() {
        repeat(LookupHistoryRepository.MAX_RECORDS + 5) { index ->
            repository.record("0300" + (1_000_000 + index).toString())
        }

        val recent = repository.recent().map { it.e164 }
        assertEquals(LookupHistoryRepository.MAX_RECORDS, recent.size)
        assertEquals("+923001000024", recent.first())
        assertFalse(recent.contains("+923001000000"))
    }

    @Test
    fun clearRemovesEverything() {
        repository.record("03001234567")
        repository.clear()

        assertEquals(emptyList<LookupHistoryRepository.LookupRecord>(), repository.recent())
    }
}
