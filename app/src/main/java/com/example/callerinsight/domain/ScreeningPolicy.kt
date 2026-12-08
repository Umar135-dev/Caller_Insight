package com.example.callerinsight.domain

/**
 * Everything the screening decision depends on. It is built only from the call itself and
 * from local settings. No network access is involved.
 */
data class ScreeningInput(
    val isIncoming: Boolean,
    /** Normalized Pakistan number (+92...), or null when the call has no usable number. */
    val e164: String?,
    /** True only when the user has turned on blocking in Settings. */
    val blockingEnabled: Boolean,
    /** Called only when every earlier check has passed, so the blocklist is not read needlessly. */
    val isOnBlocklist: () -> Boolean,
)

enum class ScreeningReason {
    NOT_INCOMING,
    NO_USABLE_NUMBER,
    BLOCKING_OFF,
    NOT_ON_BLOCKLIST,
    ON_BLOCKLIST,
}

data class ScreeningDecision(
    val blocked: Boolean,
    val reason: ScreeningReason,
)

object ScreeningPolicy {

    /**
     * Calls are allowed by default. A call is rejected only when every condition for
     * blocking is met: it is incoming, it has a usable number, the user has turned blocking
     * on, and the number is on the user's blocklist.
     */
    fun decide(input: ScreeningInput): ScreeningDecision = when {
        !input.isIncoming -> ScreeningDecision(blocked = false, reason = ScreeningReason.NOT_INCOMING)
        input.e164 == null -> ScreeningDecision(blocked = false, reason = ScreeningReason.NO_USABLE_NUMBER)
        !input.blockingEnabled -> ScreeningDecision(blocked = false, reason = ScreeningReason.BLOCKING_OFF)
        input.isOnBlocklist() -> ScreeningDecision(blocked = true, reason = ScreeningReason.ON_BLOCKLIST)
        else -> ScreeningDecision(blocked = false, reason = ScreeningReason.NOT_ON_BLOCKLIST)
    }
}
