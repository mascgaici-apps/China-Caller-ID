package com.chinacallerid.caller

object PhoneNumberNormalizer {
    /** Returns an 11-digit mainland-China mobile number, or null for unsupported input. */
    fun toNationalNumber(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        var digits = raw.filter(Char::isDigit)
        if (digits.startsWith("0086")) digits = digits.removePrefix("0086")
        else if (digits.startsWith("86") && digits.length == 13) digits = digits.removePrefix("86")
        return digits.takeIf { it.length == 11 && it.first() == '1' }
    }
}
