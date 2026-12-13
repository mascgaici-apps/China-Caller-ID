package com.chinacallerid.caller

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LandlineAreaCodeLookupTest {
    private val codes = mapOf("010" to "北京市", "0311" to "石家庄市")

    @Test fun resolvesTwoAndThreeDigitAreaCodeForms() {
        assertEquals("北京市 · 座机区号 010", LandlineAreaCodeLookup.lookupNormalized("01012345678", codes))
        assertEquals("石家庄市 · 座机区号 0311", LandlineAreaCodeLookup.lookupNormalized("03111234567", codes))
    }

    @Test fun refusesUnknownOrTooShortFixedLineNumbers() {
        assertNull(LandlineAreaCodeLookup.lookupNormalized("09991234567", codes))
        assertNull(LandlineAreaCodeLookup.lookupNormalized("01012", codes))
        assertNull(LandlineAreaCodeLookup.lookupNormalized("13800138000", codes))
    }
}
