package com.example.callerinsight.util

import com.example.callerinsight.util.PakistanPhoneNumber.ParseResult
import com.example.callerinsight.util.PakistanPhoneNumber.Reason
import org.junit.Assert.assertEquals
import org.junit.Test

class PakistanPhoneNumberTest {

    @Test
    fun acceptsEveryCommonPakistaniFormat() {
        val expected = ParseResult.Valid(e164 = "+923001234567", formatted = "+92 300 1234567")

        assertEquals(expected, PakistanPhoneNumber.parse("+92 300 1234567"))
        assertEquals(expected, PakistanPhoneNumber.parse("0092 300 1234567"))
        assertEquals(expected, PakistanPhoneNumber.parse("0300-1234567"))
        assertEquals(expected, PakistanPhoneNumber.parse("03001234567"))
        assertEquals(expected, PakistanPhoneNumber.parse("300 1234567"))
        assertEquals(expected, PakistanPhoneNumber.parse("923001234567"))
    }

    @Test
    fun reportsEmptyInput() {
        assertEquals(ParseResult.Invalid(Reason.EMPTY), PakistanPhoneNumber.parse(""))
        assertEquals(ParseResult.Invalid(Reason.EMPTY), PakistanPhoneNumber.parse("   "))
    }

    @Test
    fun reportsNumbersThatAreTooShortOrTooLong() {
        assertEquals(ParseResult.Invalid(Reason.TOO_SHORT), PakistanPhoneNumber.parse("12345"))
        assertEquals(ParseResult.Invalid(Reason.TOO_LONG), PakistanPhoneNumber.parse("+923001234567890"))
    }

    @Test
    fun rejectsOtherCountries() {
        assertEquals(ParseResult.Invalid(Reason.OTHER_COUNTRY), PakistanPhoneNumber.parse("+44 20 7946 0958"))
        assertEquals(ParseResult.Invalid(Reason.OTHER_COUNTRY), PakistanPhoneNumber.parse("00442079460958"))
    }

    @Test
    fun rejectsLettersAndOtherSymbols() {
        assertEquals(ParseResult.Invalid(Reason.INVALID_CHARACTERS), PakistanPhoneNumber.parse("03a00123456"))
        assertEquals(ParseResult.Invalid(Reason.INVALID_CHARACTERS), PakistanPhoneNumber.parse("+"))
    }

    @Test
    fun explainsIncompleteAndMalformedInputWithoutBlamingTheCountry() {
        assertEquals(ParseResult.Invalid(Reason.TOO_SHORT), PakistanPhoneNumber.parse("00"))
        assertEquals(ParseResult.Invalid(Reason.INVALID_FORMAT), PakistanPhoneNumber.parse("+0300 1234567"))
    }

    @Test
    fun formatsNormalizedNumbersForDisplayAndLeavesOtherInputAlone() {
        assertEquals("+92 300 1234567", PakistanPhoneNumber.formatForDisplay("+923001234567"))
        assertEquals("+923001234", PakistanPhoneNumber.formatForDisplay("+923001234"))
    }
}
