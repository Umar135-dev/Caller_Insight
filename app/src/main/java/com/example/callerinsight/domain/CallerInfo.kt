package com.example.callerinsight.domain

/**
 * Where a piece of caller information came from. Every result carries one of these, so the
 * UI never shows a name or a claim without saying where it came from.
 */
enum class IdentificationSource {
    /** Confirmed by a verification service. No verification provider is connected yet. */
    VERIFIED,

    /** Saved by the user on this phone, for example a label on a blocklist entry. */
    LOCALLY_KNOWN,

    /** Returned by a connected remote provider. No provider is connected yet. */
    REMOTELY_IDENTIFIED,

    /** A source reported a name that has not been verified. */
    UNVERIFIED,

    /** No source has information about this number. */
    UNKNOWN,

    /** The caller hid their number, so there is nothing to look up. */
    RESTRICTED,
}

data class CallerInfo(
    val e164: String,
    val displayName: String?,
    val source: IdentificationSource,
) {
    companion object {
        fun unknown(e164: String): CallerInfo =
            CallerInfo(e164 = e164, displayName = null, source = IdentificationSource.UNKNOWN)
    }
}

/** A place that can answer "who is this number?". Implementations must never invent an answer. */
interface CallerLookupDataSource {
    /** Returns null when this source has no information about [e164]. */
    fun lookup(e164: String): CallerInfo?
}

/**
 * A caller-identification provider. A real provider must be asynchronous and must never be
 * called on the call-screening path, because screening has a strict time limit.
 */
interface RemoteCallerLookupDataSource : CallerLookupDataSource

/** Asks each source in priority order. The first source with an answer wins. */
class CallerRepository(
    private val sources: List<CallerLookupDataSource>,
) {
    fun lookup(e164: String): CallerInfo {
        for (source in sources) {
            source.lookup(e164)?.let { return it }
        }
        return CallerInfo.unknown(e164)
    }
}
