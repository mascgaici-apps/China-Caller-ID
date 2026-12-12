package com.chinacallerid.caller

object PhoneNumberNormalizer {
    /** Returns the national significant number for mainland-China mobile/landline prefixes. */
    fun toNationalNumber(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        var digits = raw.filter(Char::isDigit)
        if (digits.startsWith("0086")) digits = digits.removePrefix("0086")
        else if (digits.startsWith("86") && digits.length > 11) digits = digits.removePrefix("86")
        if (digits.length !in 7..13) return null
        return digits
    }
}
