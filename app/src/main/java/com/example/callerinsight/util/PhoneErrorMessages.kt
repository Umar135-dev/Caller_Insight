package com.example.callerinsight.util

import androidx.annotation.StringRes
import com.example.callerinsight.R
import com.example.callerinsight.util.PakistanPhoneNumber.Reason

/** The message for a phone-number problem. Home and Blocklist share it, so the wording matches. */
@StringRes
fun phoneErrorRes(reason: Reason): Int = when (reason) {
    Reason.EMPTY -> R.string.error_empty
    Reason.INVALID_CHARACTERS -> R.string.error_invalid_characters
    Reason.INVALID_FORMAT -> R.string.error_invalid_format
    Reason.TOO_SHORT -> R.string.error_too_short
    Reason.TOO_LONG -> R.string.error_too_long
    Reason.OTHER_COUNTRY -> R.string.error_other_country
}
