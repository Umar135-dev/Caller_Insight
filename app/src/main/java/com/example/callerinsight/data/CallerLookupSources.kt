package com.example.callerinsight.data

import com.example.callerinsight.domain.CallerInfo
import com.example.callerinsight.domain.CallerLookupDataSource
import com.example.callerinsight.domain.CallerRepository
import com.example.callerinsight.domain.IdentificationSource
import com.example.callerinsight.domain.RemoteCallerLookupDataSource

/**
 * Names the user has saved on this phone. It answers only when a label exists, and it never
 * guesses from the number itself.
 */
class LocalCallerLookupDataSource(
    private val blocklist: BlocklistRepository,
) : CallerLookupDataSource {

    override fun lookup(e164: String): CallerInfo? {
        val label = blocklist.entries()
            .firstOrNull { it.e164 == e164 }
            ?.label
            ?.takeIf { it.isNotBlank() }
            ?: return null
        return CallerInfo(e164 = e164, displayName = label, source = IdentificationSource.LOCALLY_KNOWN)
    }
}

/**
 * Stands in for a remote provider until one is configured, with its terms and credentials.
 * It always answers "no information", so the app never shows an identity it cannot support.
 */
object DisabledRemoteCallerLookup : RemoteCallerLookupDataSource {
    override fun lookup(e164: String): CallerInfo? = null
}

/**
 * The sources the app asks, in priority order. Screens call this so they share one definition.
 * The remote source is disabled, so it never adds an identity the app cannot support.
 */
fun defaultCallerRepository(store: KeyValueStore): CallerRepository =
    CallerRepository(
        listOf(
            LocalCallerLookupDataSource(BlocklistRepository(store)),
            DisabledRemoteCallerLookup,
        ),
    )
