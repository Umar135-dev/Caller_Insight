package com.example.callerinsight.service

import android.os.Build
import android.telecom.Call
import android.telecom.CallScreeningService
import android.telecom.CallScreeningService.CallResponse
import android.util.Log
import androidx.annotation.RequiresApi
import com.example.callerinsight.data.AppPreferences
import com.example.callerinsight.data.BlocklistRepository
import com.example.callerinsight.data.SharedPrefsKeyValueStore
import com.example.callerinsight.domain.ScreeningInput
import com.example.callerinsight.domain.ScreeningPolicy
import com.example.callerinsight.util.PakistanPhoneNumber

/**
 * Receives incoming calls while Caller Insight holds the call screening role.
 *
 * Android expects a decision within a few seconds, so this class does only local, synchronous
 * work: read two small preference values, and check the local blocklist only when blocking is
 * on. It makes no network calls and never logs phone numbers.
 *
 * Calls are allowed by default. A call is rejected only when the user has turned on blocking
 * and the number is on their blocklist. A rejected call stays in the system call log.
 */
@RequiresApi(Build.VERSION_CODES.Q)
class CallerScreeningService : CallScreeningService() {

    override fun onScreenCall(callDetails: Call.Details) {
        val response = try {
            buildResponse(callDetails)
        } catch (e: RuntimeException) {
            // A failure here must never block a call. Allow it, and log only the exception type.
            Log.w(TAG, "Screening failed, allowing call: ${e.javaClass.simpleName}")
            CallResponse.Builder().build()
        }
        respondToCall(callDetails, response)
    }

    private fun buildResponse(callDetails: Call.Details): CallResponse {
        val number = normalizedNumber(callDetails)
        val decision = ScreeningPolicy.decide(
            ScreeningInput(
                isIncoming = callDetails.callDirection == Call.Details.DIRECTION_INCOMING,
                e164 = number,
                blockingEnabled = AppPreferences(this).blockingEnabled,
                isOnBlocklist = {
                    number != null && BlocklistRepository(SharedPrefsKeyValueStore(this)).isBlocked(number)
                },
            ),
        )

        return if (decision.blocked) {
            CallResponse.Builder()
                .setDisallowCall(true)
                .setRejectCall(true)
                // Keep the call in the call log, so a rejected call is never hidden from the user.
                .setSkipCallLog(false)
                .setSkipNotification(false)
                .build()
        } else {
            CallResponse.Builder().build()
        }
    }

    /** The caller's number as a normalized Pakistan number, or null when no usable number is available. */
    private fun normalizedNumber(callDetails: Call.Details): String? {
        val handle = callDetails.handle ?: return null
        if (handle.scheme != "tel") return null
        val raw = handle.schemeSpecificPart ?: return null
        return (PakistanPhoneNumber.parse(raw) as? PakistanPhoneNumber.ParseResult.Valid)?.e164
    }

    private companion object {
        const val TAG = "CallerScreening"
    }
}
