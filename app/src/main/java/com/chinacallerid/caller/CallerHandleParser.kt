package com.chinacallerid.caller

/** Extracts a phone number only from a telephone URI; non-telephone handles are ignored. */
internal object CallerHandleParser {
    fun phoneNumber(scheme: String?, schemeSpecificPart: String?): String? =
        schemeSpecificPart?.takeIf { scheme.equals("tel", ignoreCase = true) && it.isNotBlank() }
}
