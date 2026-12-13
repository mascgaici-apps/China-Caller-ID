package com.chinacallerid.caller

/**
 * Extracts a single mainland mobile candidate from a visible text node.
 * Seven digits are sufficient to resolve the allocation prefix; partial
 * numbers are intentionally never treated as complete dialable numbers.
 */
object PhoneNumberTextMatcher {
    private val tokenPattern = Regex("""(?<![A-Za-z0-9])\+?[0-9][0-9+().\s\u00A0\u2000-\u200A\u202F\u205F\u3000\-\u2010-\u2015\u2212\uFF0D]{5,22}[0-9](?![A-Za-z0-9])""")

    fun extractMainlandMobileNumbers(text: String?): List<String> {
        if (text.isNullOrBlank()) return emptyList()
        return tokenPattern.findAll(text)
            .mapNotNull { PhoneNumberNormalizer.toMobileLookupNumber(it.value) }
            .distinct()
            .toList()
    }

    /** Return one mobile-prefix or fixed-line candidate for a precise visual anchor. */
    fun extractSingleMainlandPhoneNumber(text: String?): String? {
        if (text.isNullOrBlank()) return null
        return tokenPattern.findAll(text)
            .mapNotNull { match ->
                PhoneNumberNormalizer.toMobileLookupNumber(match.value)
                    ?: PhoneNumberNormalizer.toLandlineLookupNumber(match.value)
            }
            .distinct()
            .singleOrNull()
    }

    /** A node must identify exactly one mobile number to be used as a visual anchor. */
    fun extractSingleMainlandMobileNumber(text: String?): String? =
        extractMainlandMobileNumbers(text).singleOrNull()
}
