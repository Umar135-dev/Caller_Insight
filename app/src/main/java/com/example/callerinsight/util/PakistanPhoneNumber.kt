package com.example.callerinsight.util

/**
 * Normalizes Pakistan phone numbers typed by hand.
 *
 * Accepted forms: +92 300 1234567, 0092 300 1234567, 0300-1234567, 03001234567,
 * 300 1234567 and 923001234567.
 *
 * Validation checks the format and digit count only. It does not check carrier or
 * area-code ranges, and it does not accept other countries yet. Full international
 * support needs a phone-number library, which is planned for a later update.
 */
object PakistanPhoneNumber {

    private const val COUNTRY_CODE = "92"
    private const val MIN_NATIONAL_DIGITS = 9
    private const val MAX_NATIONAL_DIGITS = 10
    private val NORMALIZED = Regex("""\+92\d{9,10}""")

    sealed interface ParseResult {
        /** [e164] is the normalized key (for example +923001234567). [formatted] is for display. */
        data class Valid(val e164: String, val formatted: String) : ParseResult

        data class Invalid(val reason: Reason) : ParseResult
    }

    enum class Reason {
        EMPTY,
        INVALID_CHARACTERS,
        INVALID_FORMAT,
        TOO_SHORT,
        TOO_LONG,
        OTHER_COUNTRY,
    }

    fun parse(raw: String): ParseResult {
        // Spaces, dashes, dots and brackets are common in written numbers, so they are ignored.
        val cleaned = raw.filterNot { it.isWhitespace() || it == '-' || it == '.' || it == '(' || it == ')' }
        if (cleaned.isEmpty()) return ParseResult.Invalid(Reason.EMPTY)

        val hasPlus = cleaned.startsWith('+')
        val digits = if (hasPlus) cleaned.substring(1) else cleaned
        // Only ASCII digits count. Character.isDigit() also accepts other scripts.
        if (digits.isEmpty() || digits.any { it !in '0'..'9' }) {
            return ParseResult.Invalid(Reason.INVALID_CHARACTERS)
        }

        val national = when {
            hasPlus -> {
                // After a plus sign comes the country code, never the domestic trunk 0.
                if (digits.startsWith("0")) return ParseResult.Invalid(Reason.INVALID_FORMAT)
                if (!digits.startsWith(COUNTRY_CODE)) return ParseResult.Invalid(Reason.OTHER_COUNTRY)
                digits.removePrefix(COUNTRY_CODE)
            }
            digits.startsWith("00") -> {
                // "00" alone is incomplete, not a foreign number.
                if (digits.length < 4) return ParseResult.Invalid(Reason.TOO_SHORT)
                if (!digits.startsWith("0092")) return ParseResult.Invalid(Reason.OTHER_COUNTRY)
                digits.removePrefix("0092")
            }
            // 12 digits starting with 92 is the country code written without the plus sign.
            digits.length == 12 && digits.startsWith(COUNTRY_CODE) -> digits.removePrefix(COUNTRY_CODE)
            else -> digits
        }

        // Remove the national trunk prefix (the leading 0 used for domestic dialing).
        val significant = national.removePrefix("0")
        if (significant.isEmpty()) return ParseResult.Invalid(Reason.TOO_SHORT)
        if (significant.first() == '0') return ParseResult.Invalid(Reason.INVALID_FORMAT)
        if (significant.length < MIN_NATIONAL_DIGITS) return ParseResult.Invalid(Reason.TOO_SHORT)
        if (significant.length > MAX_NATIONAL_DIGITS) return ParseResult.Invalid(Reason.TOO_LONG)

        return ParseResult.Valid(
            e164 = "+$COUNTRY_CODE$significant",
            formatted = formatNational(significant),
        )
    }

    /** Display form of a normalized number, such as +92 300 1234567. Anything else is returned unchanged. */
    fun formatForDisplay(e164: String): String {
        if (!NORMALIZED.matches(e164)) return e164
        return formatNational(e164.removePrefix("+$COUNTRY_CODE"))
    }

    private fun formatNational(significant: String): String =
        "+$COUNTRY_CODE ${significant.take(3)} ${significant.drop(3)}"
}
