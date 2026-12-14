package com.chinacallerid.caller

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PhoneNumberNormalizerTest {
    @Test fun stripsMainlandCountryCode() {
        assertEquals("13800138000", PhoneNumberNormalizer.toNationalNumber("+86 138-0013-8000"))
        assertEquals("13800138000", PhoneNumberNormalizer.toNationalNumber("(+86) 138 0013 8000"))
    }

    @Test fun stripsInternationalAccessPrefix() {
        assertEquals("13800138000", PhoneNumberNormalizer.toNationalNumber("008613800138000"))
    }

    @Test fun resolvesSevenDigitMobileAllocationPrefixDuringDialing() {
        assertEquals("1380013", PhoneNumberNormalizer.toMobileLookupPrefix("1380013"))
        assertEquals("1380013", PhoneNumberNormalizer.toMobileLookupPrefix("+86 138-0013"))
        assertEquals("1380013", PhoneNumberNormalizer.toMobileLookupPrefix("13800138000"))
        assertNull(PhoneNumberNormalizer.toMobileLookupPrefix("138001"))
        assertNull(PhoneNumberNormalizer.toMobileLookupPrefix("+1 3800138"))
    }

    @Test fun normalizesDomesticAndInternationalFixedLineNumbers() {
        assertEquals("01012345678", PhoneNumberNormalizer.toLandlineLookupNumber("010-1234-5678"))
        assertEquals("03111234567", PhoneNumberNormalizer.toLandlineLookupNumber("+86 311 123 4567"))
        assertNull(PhoneNumberNormalizer.toLandlineLookupNumber("13800138000"))
        assertNull(PhoneNumberNormalizer.toLandlineLookupNumber("+1 212 555 1234"))
    }

    @Test fun acceptsOnlyMainlandMobileLength() {
        assertNull(PhoneNumberNormalizer.toNationalNumber("01012345678"))
        assertNull(PhoneNumberNormalizer.toNationalNumber("1380013"))
    }

    @Test fun acceptsCountryCodeWithCommonSeparators() {
        assertEquals("13800138000", PhoneNumberNormalizer.toNationalNumber("+86 (138) 0013-8000"))
        assertEquals("13800138000", PhoneNumberNormalizer.toNationalNumber("0086-138-0013-8000"))
    }

    @Test fun rejectsInternationalNumbersThatAreNotMainlandChina() {
        assertNull(PhoneNumberNormalizer.toNationalNumber("+1 380-013-8000"))
        assertNull(PhoneNumberNormalizer.toNationalNumber("+44 1380 013800"))
        assertNull(PhoneNumberNormalizer.toNationalNumber("(+1) 3800138000"))
        assertNull(PhoneNumberNormalizer.toNationalNumber("+0086 13800138000"))
    }

    @Test fun rejectsNonAsciiDigitsAndMisplacedPlusSigns() {
        assertNull(PhoneNumberNormalizer.toNationalNumber("＋8613800138000"))
        assertNull(PhoneNumberNormalizer.toNationalNumber("＋８６１３８００１３８０００"))
        assertNull(PhoneNumberNormalizer.toNationalNumber("86+13800138000"))
        assertNull(PhoneNumberNormalizer.toNationalNumber("++8613800138000"))
    }

    @Test fun rejectsEmptyAndMalformedValues() {
        assertNull(PhoneNumberNormalizer.toNationalNumber(null))
        assertNull(PhoneNumberNormalizer.toNationalNumber("abc"))
        assertNull(PhoneNumberNormalizer.toNationalNumber("123"))
        assertNull(PhoneNumberNormalizer.toNationalNumber("13800138000 ext 123"))
        assertNull(PhoneNumberNormalizer.toNationalNumber("13800138000;ext=123"))
        assertNull(PhoneNumberNormalizer.toNationalNumber("＋8613800138000"))
        assertNull(PhoneNumberNormalizer.toNationalNumber("86+13800138000"))
        assertNull(PhoneNumberNormalizer.toNationalNumber(")13800138000("))
        assertNull(PhoneNumberNormalizer.toNationalNumber("(13800138000"))
        assertNull(PhoneNumberNormalizer.toNationalNumber("13800138000)"))
        assertNull(PhoneNumberNormalizer.toNationalNumber("((+86))13800138000"))
        assertNull(PhoneNumberNormalizer.toNationalNumber("(+8(6))13800138000"))
        assertNull(PhoneNumberNormalizer.toNationalNumber("-+8613800138000"))
    }
}
