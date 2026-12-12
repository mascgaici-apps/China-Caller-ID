package com.chinacallerid.caller

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PhoneNumberNormalizerTest {
    @Test fun stripsMainlandCountryCode() {
        assertEquals("13800138000", PhoneNumberNormalizer.toNationalNumber("+86 138-0013-8000"))
    }
    @Test fun stripsInternationalAccessPrefix() {
        assertEquals("13800138000", PhoneNumberNormalizer.toNationalNumber("008613800138000"))
    }
    @Test fun rejectsEmptyAndTooShortValues() {
        assertNull(PhoneNumberNormalizer.toNationalNumber(null))
        assertNull(PhoneNumberNormalizer.toNationalNumber("123"))
    }
}
