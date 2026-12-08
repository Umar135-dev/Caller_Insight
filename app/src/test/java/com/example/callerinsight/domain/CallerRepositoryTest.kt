package com.example.callerinsight.domain

import com.example.callerinsight.data.BlocklistRepository
import com.example.callerinsight.data.DisabledRemoteCallerLookup
import com.example.callerinsight.data.KeyValueStore
import com.example.callerinsight.data.LocalCallerLookupDataSource
import com.example.callerinsight.data.defaultCallerRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CallerRepositoryTest {

    private val number = "+923001234567"

    private class FixedSource(private val info: CallerInfo?) : CallerLookupDataSource {
        override fun lookup(e164: String): CallerInfo? = info
    }

    private class MemoryStore : KeyValueStore {
        private val data = HashMap<String, Set<String>>()
        override fun readStrings(key: String): Set<String> = data[key].orEmpty()
        override fun writeStrings(key: String, values: Set<String>) {
            data[key] = values.toSet()
        }
    }

    @Test
    fun returnsUnknownWhenNoSourceAnswers() {
        assertEquals(
            CallerInfo(number, null, IdentificationSource.UNKNOWN),
            CallerRepository(emptyList()).lookup(number),
        )
    }

    @Test
    fun firstSourceWithAnAnswerWins() {
        val local = CallerInfo(number, "Work", IdentificationSource.LOCALLY_KNOWN)
        val other = CallerInfo(number, "Other", IdentificationSource.UNVERIFIED)
        val repository = CallerRepository(listOf(FixedSource(null), FixedSource(local), FixedSource(other)))

        assertEquals(local, repository.lookup(number))
    }

    @Test
    fun disabledRemoteSourceNeverInventsAnIdentity() {
        assertEquals(
            CallerInfo.unknown(number),
            CallerRepository(listOf(DisabledRemoteCallerLookup)).lookup(number),
        )
    }

    @Test
    fun localSourceAnswersOnlyWhenANameIsSaved() {
        val blocklist = BlocklistRepository(MemoryStore()) { 1L }
        blocklist.add(number, "   ")

        assertNull(LocalCallerLookupDataSource(blocklist).lookup(number))
    }

    @Test
    fun savedNameIsReportedAsLocallyKnown() {
        val store = MemoryStore()
        BlocklistRepository(store) { 1L }.add(number, "Work")

        assertEquals(
            CallerInfo(number, "Work", IdentificationSource.LOCALLY_KNOWN),
            defaultCallerRepository(store).lookup(number),
        )
    }
}
