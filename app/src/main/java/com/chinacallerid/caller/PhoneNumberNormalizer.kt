package com.chinacallerid.caller

object PhoneNumberNormalizer {
    /** Returns an 11-digit mainland-China mobile number, or null for unsupported input. */
    fun toNationalNumber(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val value = raw.trim()
        val firstDigit = value.indexOfFirst { it in '0'..'9' }
        val plusIndex = value.indexOf('+')
        if (value.isEmpty() || value.count { it == '+' } > 1 ||
            (plusIndex >= 0 && (firstDigit < 0 || plusIndex > firstDigit)) ||
            value.count { it == '(' } != value.count { it == ')' } ||
            value.any { !it.isAsciiDigit() && it !in "+-(). " }
        ) return null

        var digits = value.filter { it in '0'..'9' }
        if (digits.startsWith("0086")) digits = digits.removePrefix("0086")
        else if (digits.startsWith("86") && digits.length == 13) digits = digits.removePrefix("86")
        return digits.takeIf { it.length == 11 && it.first() == '1' }
    }

    private fun Char.isAsciiDigit(): Boolean = this in '0'..'9'
}
