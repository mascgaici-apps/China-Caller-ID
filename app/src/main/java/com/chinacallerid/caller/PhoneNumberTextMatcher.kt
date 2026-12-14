package com.chinacallerid.caller

/**
 * Extracts a single mainland mobile/fixed-line candidate or exact curated
 * customer-service short code. Arbitrary short numbers are never accepted.
 */
object PhoneNumberTextMatcher {
    private val tokenPattern = Regex("""(?<![A-Za-z0-9])\\+?[0-9][0-9+().\\s\\u00A0\\u2000-\\u200A\\u202F\\u205F\\u3000\\-\\u2010-\\u2015\\u2212\\uFF0D]{5,22}[0-9](?![A-Za-z0-9])""")
    private val serviceCodePattern = Regex("""(?<![0-9])(?:10086|10010|10000|10099|95338|950616|11183|11185|95311|95554|95543|95546|95353|956025|956160)(?![0-9])""")

    fun extractMainlandMobileNumbers(text: String?): List<String> {
        if (text.isNullOrBlank()) return emptyList()
        return tokenPattern.findAll(text).mapNotNull {
            PhoneNumberNormalizer.toMobileLookupNumber(it.value)
        }.distinct().toList()
    }

    fun extractSingleMainlandPhoneNumber(text: String?): String? {
        if (text.isNullOrBlank()) return null
        val candidates = buildList {
            tokenPattern.findAll(text).forEach { match ->
                (PhoneNumberNormalizer.toMobileLookupNumber(match.value)
                    ?: PhoneNumberNormalizer.toLandlineLookupNumber(match.value))?.let(::add)
            }
            serviceCodePattern.findAll(text).forEach { match ->
                match.value.takeIf(CallerIdentityDirectory::isKnownServiceNumber)?.let(::add)
            }
        }.distinct()
        return candidates.singleOrNull()
    }

    fun extractSingleMainlandMobileNumber(text: String?): String? =
        extractMainlandMobileNumbers(text).singleOrNull()
}
