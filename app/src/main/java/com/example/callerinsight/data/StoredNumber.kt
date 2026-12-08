package com.example.callerinsight.data

import java.net.URLDecoder
import java.net.URLEncoder

/** Separates fields in a stored row. Labels are URL-encoded, so this character never appears inside a field. */
internal const val STORED_SEPARATOR = "|"

/** Normalized Pakistan numbers, for example +923001234567. Stored rows must match this pattern. */
internal val PAKISTAN_E164 = Regex("""\+92\d{9,10}""")

internal fun urlEncode(value: String): String = URLEncoder.encode(value, Charsets.UTF_8.name())

/** Returns null when the text cannot be decoded, so a damaged row is skipped instead of crashing. */
internal fun urlDecode(value: String): String? =
    runCatching { URLDecoder.decode(value, Charsets.UTF_8.name()) }.getOrNull()
