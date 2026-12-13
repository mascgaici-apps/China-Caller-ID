package com.chinacallerid.caller

object PhoneNumberNormalizer {
    /** Returns an 11-digit mainland-China mobile number, or null for unsupported input. */
    fun toNationalNumber(raw: String?): String? =
        normalizeDigits(raw)?.takeIf { it.length == 11 && isMainlandMobile(it) }

    /**
     * Returns the seven-digit allocation prefix as soon as it is knowable.
     * Dial-pad input can therefore resolve from digit seven without waiting
     * for the remaining four subscriber digits.
     */
    fun toMobileLookupNumber(raw: String?): String? {
        val digits = normalizeDigits(raw) ?: return null
        return digits.takeIf { it.length in 7..11 && isMainlandMobile(it) }
    }

    fun toMobileLookupPrefix(raw: String?): String? =
        toMobileLookupNumber(raw)?.take(7)

    /** Normalize a domestic fixed-line number, including +86 / 0086 international form. */
    fun toLandlineLookupNumber(raw: String?): String? {
        val digits = normalizeDigits(raw) ?: return null
        val hasChinaCountryCode = raw?.trim()?.let {
            it.startsWith("+86") || it.startsWith("0086") || (it.startsWith("86") && it.length > 10)
        } == true
        val national = if (digits.startsWith("0")) digits else if (hasChinaCountryCode) "0$digits" else return null
        return national.takeIf { it.length in 7..12 && it[0] == '0' }
    }

    private fun normalizeDigits(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val value = raw.trim()
        val firstDigit = value.indexOfFirst { it in '0'..'9' }
        val plusIndex = value.indexOf('+')
        val openIndex = value.indexOf('(')
        val closeIndex = value.indexOf(')')
        val hasOnePair = openIndex >= 0 && closeIndex > openIndex &&
            value.lastIndexOf('(') == openIndex && value.lastIndexOf(')') == closeIndex
        val plusIsPrefix = plusIndex == 0 || (hasOnePair && plusIndex == openIndex + 1)

        if (value.isEmpty() || value.count { it == '+' } > 1 ||
            (plusIndex >= 0 && (!plusIsPrefix || firstDigit < 0 || plusIndex > firstDigit)) ||
            value.count { it == '(' } != value.count { it == ')' } ||
            value.count { it == '(' } > 1 ||
            (openIndex >= 0 && !hasOnePair) ||
            value.any { !it.isAsciiDigit() && it !in "+-()." && !it.isWhitespace() && !it.isUnicodePhoneDash() }
        ) return null

        var digits = value.filter { it.isAsciiDigit() }
        if (plusIndex >= 0) {
            // A leading plus denotes an international number. Never interpret +1…,
            // +44…, etc. as a mainland mobile merely because its tail looks similar.
            if (!digits.startsWith("86") || digits.length !in 9..14) return null
            digits = digits.removePrefix("86")
        } else if (digits.startsWith("0086")) {
            digits = digits.removePrefix("0086")
        } else if (digits.startsWith("86") && digits.length in 9..14) {
            digits = digits.removePrefix("86")
        }
        return digits.takeIf { it.isNotEmpty() }
    }

    private fun isMainlandMobile(digits: String): Boolean =
        digits.length >= 2 && digits[0] == '1' && digits[1] in '3'..'9'

    private fun Char.isAsciiDigit(): Boolean = this in '0'..'9'

    private fun Char.isUnicodePhoneDash(): Boolean =
        this in '\u2010'..'\u2015' || this == '\u2212' || this == '\uFF0D'
}
