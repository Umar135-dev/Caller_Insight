package com.example.callerinsight.domain

import com.example.callerinsight.data.BlockedNumber
import org.junit.Assert.assertEquals
import org.junit.Test

class BlocklistFilterTest {

    private val spam = BlockedNumber(e164 = "+923001234567", label = "Spam calls", addedAtMillis = 3L)
    private val bank = BlockedNumber(e164 = "+923217654321", label = "Bank", addedAtMillis = 2L)
    private val office = BlockedNumber(e164 = "+923001111111", label = "", addedAtMillis = 1L)
    private val all = listOf(spam, bank, office)

    @Test
    fun blankQueryReturnsEveryEntry() {
        assertEquals(all, BlocklistFilter.filter(all, "   "))
    }

    @Test
    fun nationalDigitsMatchWithOrWithoutTrunkZeroOrCountryCode() {
        assertEquals(listOf(spam), BlocklistFilter.filter(all, "1234"))
        assertEquals(listOf(spam), BlocklistFilter.filter(all, "0300 1234"))
        assertEquals(listOf(spam), BlocklistFilter.filter(all, "+92 300 1234"))
    }

    @Test
    fun prefixSearchFindsEveryNumberWithThatPrefix() {
        assertEquals(listOf(spam, office), BlocklistFilter.filter(all, "0300"))
    }

    @Test
    fun labelsMatchIgnoringCase() {
        assertEquals(listOf(spam), BlocklistFilter.filter(all, "SPAM"))
    }

    @Test
    fun noMatchReturnsAnEmptyList() {
        assertEquals(emptyList<BlockedNumber>(), BlocklistFilter.filter(all, "xyz"))
    }

    @Test
    fun aLoneZeroOrCountryPrefixMatchesEveryNumber() {
        assertEquals(all, BlocklistFilter.filter(all, "0"))
        assertEquals(all, BlocklistFilter.filter(all, "+92"))
    }
}
