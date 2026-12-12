package com.chinacallerid.caller

/**
 * Extracts complete phone-like tokens from UI text. Normalization is applied to the
 * whole token so an international number such as +1 13800138000 is never mistaken
 * for the mainland number embedded in its tail.
 */
object PhoneNumberTextMatcher {
    private val tokenPattern = Regex("""(?<![A-Za-z0-9])\+?[0-9][0-9+().\s\u00A0\u2000-\u200A\u202F\u205F\u3000\-\u2010-\u2015\u2212\uFF0D]{6,22}[0-9](?![A-Za-z0-9])""")

    fun extractMainlandMobileNumbers(text: String?): List<String> {
        if (text.isNullOrBlank()) return emptyList()
        return tokenPattern.findAll(text)
            .mapNotNull { PhoneNumberNormalizer.toNationalNumber(it.value) }
            .distinct()
            .toList()
    }

    /**
     * A single accessibility node may describe an entire message or conversation
     * containing several phone numbers. Its bounds cannot safely anchor multiple
     * labels, so only return a number when the node text identifies exactly one.
     */
    fun extractSingleMainlandMobileNumber(text: String?): String? =
        extractMainlandMobileNumbers(text).singleOrNull()
}
