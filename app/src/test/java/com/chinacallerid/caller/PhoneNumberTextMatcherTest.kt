package com.chinacallerid.caller

import org.junit.Assert.assertEquals
import org.junit.Test

class PhoneNumberTextMatcherTest {
    @Test
    fun extractsPlainAndFormattedMainlandMobileNumbers() {
        assertEquals(
            listOf("13800138000", "13900139000"),
            PhoneNumberTextMatcher.extractMainlandMobileNumbers(
                "来电：13800138000；备用号码 +86 139-0013-9000"
            )
        )
    }

    @Test
    fun extractsOneFixedLineNumberForTheDialerOverlay() {
        assertEquals(
            "01012345678",
            PhoneNumberTextMatcher.extractSingleMainlandPhoneNumber("座机：010-1234-5678")
        )
    }

    @Test
    fun refusesToAnchorSeveralNumbersToOneAccessibilityNode() {
        assertEquals(
            null,
            PhoneNumberTextMatcher.extractSingleMainlandMobileNumber(
                "来电 13800138000，备用号码 13900139000"
            )
        )
    }

    @Test
    fun returnsOneUnambiguousNumberForAnAccessibilityNode() {
        assertEquals(
            "13800138000",
            PhoneNumberTextMatcher.extractSingleMainlandMobileNumber("来电：+86 138-0013-8000")
        )
    }

    @Test
    fun acceptsCommonUnicodePhoneSeparatorsButNotFullWidthDigits() {
        assertEquals(
            listOf("13800138000"),
            PhoneNumberTextMatcher.extractMainlandMobileNumbers("号码：138\u30000013\uFF0D8000")
        )
        assertEquals(
            emptyList<String>(),
            PhoneNumberTextMatcher.extractMainlandMobileNumbers("号码：１３８００１３８０００")
        )
    }

    @Test
    fun doesNotExtractMainlandLookingTailFromForeignInternationalNumber() {
        assertEquals(
            emptyList<String>(),
            PhoneNumberTextMatcher.extractMainlandMobileNumbers("International caller +1 13800138000")
        )
    }

    @Test
    fun resolvesMobilePrefixAfterSevenDigitsButIgnoresShortCodes() {
        assertEquals(
            listOf("1380013"),
            PhoneNumberTextMatcher.extractMainlandMobileNumbers("10086 / 1380013")
        )
    }

    @Test
    fun extractsOnlyExactCuratedCourierAndOperatorServiceCodes() {
        assertEquals("95338", PhoneNumberTextMatcher.extractSingleMainlandPhoneNumber("来电：95338"))
        assertEquals("10086", PhoneNumberTextMatcher.extractSingleMainlandPhoneNumber("客服 10086"))
        assertEquals(null, PhoneNumberTextMatcher.extractSingleMainlandPhoneNumber("陌生短号 12345"))
        assertEquals(null, PhoneNumberTextMatcher.extractSingleMainlandPhoneNumber("95338 / 10086"))
    }

    @Test
    fun ignoresUnrelatedText() {
        assertEquals(emptyList<String>(), PhoneNumberTextMatcher.extractMainlandMobileNumbers("未知号码"))
    }
}
