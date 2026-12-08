package com.example.callerinsight.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreeningPolicyTest {

    private val number = "+923001234567"

    /** Counts reads of the blocklist, so tests can prove it is skipped when the answer is not needed. */
    private class BlocklistProbe(private val listed: Boolean) {
        var reads = 0
        val lookup: () -> Boolean = {
            reads++
            listed
        }
    }

    @Test
    fun allowsCallsThatAreNotIncoming() {
        val probe = BlocklistProbe(listed = true)
        val decision = ScreeningPolicy.decide(
            ScreeningInput(isIncoming = false, e164 = number, blockingEnabled = true, isOnBlocklist = probe.lookup),
        )

        assertFalse(decision.blocked)
        assertEquals(ScreeningReason.NOT_INCOMING, decision.reason)
        assertEquals(0, probe.reads)
    }

    @Test
    fun allowsCallsWithoutAUsableNumber() {
        val probe = BlocklistProbe(listed = true)
        val decision = ScreeningPolicy.decide(
            ScreeningInput(isIncoming = true, e164 = null, blockingEnabled = true, isOnBlocklist = probe.lookup),
        )

        assertFalse(decision.blocked)
        assertEquals(ScreeningReason.NO_USABLE_NUMBER, decision.reason)
        assertEquals(0, probe.reads)
    }

    @Test
    fun allowsEveryCallWhenBlockingIsOff() {
        val probe = BlocklistProbe(listed = true)
        val decision = ScreeningPolicy.decide(
            ScreeningInput(isIncoming = true, e164 = number, blockingEnabled = false, isOnBlocklist = probe.lookup),
        )

        assertFalse(decision.blocked)
        assertEquals(ScreeningReason.BLOCKING_OFF, decision.reason)
        assertEquals(0, probe.reads)
    }

    @Test
    fun allowsNumbersThatAreNotOnTheBlocklist() {
        val probe = BlocklistProbe(listed = false)
        val decision = ScreeningPolicy.decide(
            ScreeningInput(isIncoming = true, e164 = number, blockingEnabled = true, isOnBlocklist = probe.lookup),
        )

        assertFalse(decision.blocked)
        assertEquals(ScreeningReason.NOT_ON_BLOCKLIST, decision.reason)
        assertEquals(1, probe.reads)
    }

    @Test
    fun blocksOnlyWhenEveryConditionIsMet() {
        val probe = BlocklistProbe(listed = true)
        val decision = ScreeningPolicy.decide(
            ScreeningInput(isIncoming = true, e164 = number, blockingEnabled = true, isOnBlocklist = probe.lookup),
        )

        assertTrue(decision.blocked)
        assertEquals(ScreeningReason.ON_BLOCKLIST, decision.reason)
    }
}
