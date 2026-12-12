package com.chinacallerid.caller

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CallerHandleParserTest {
    @Test
    fun acceptsTelephoneSchemeCaseInsensitively() {
        assertEquals("13800138000", CallerHandleParser.phoneNumber("tel", "13800138000"))
        assertEquals("13800138000", CallerHandleParser.phoneNumber("TEL", "13800138000"))
    }

    @Test
    fun ignoresNonTelephoneAndMissingHandles() {
        assertNull(CallerHandleParser.phoneNumber("sip", "user@example.com"))
        assertNull(CallerHandleParser.phoneNumber("sips", "user@example.com"))
        assertNull(CallerHandleParser.phoneNumber(null, "13800138000"))
        assertNull(CallerHandleParser.phoneNumber("tel", null))
        assertNull(CallerHandleParser.phoneNumber("tel", "  "))
    }
}
