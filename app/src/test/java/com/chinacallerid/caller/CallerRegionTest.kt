package com.chinacallerid.caller

import org.junit.Assert.assertEquals
import org.junit.Test

class CallerRegionTest {
    @Test
    fun displaysProvinceCityAndCarrier() {
        val region = CallerRegion("1380013", "广东省", "深圳市", "中国联通", "")
        assertEquals("广东省 · 深圳市 · 中国联通", region.displayName())
    }

    @Test
    fun includesVirtualOperatorWhenPresent() {
        val region = CallerRegion("1700000", "广东省", "深圳市", "中国联通", "沃派")
        assertEquals("广东省 · 深圳市 · 中国联通（沃派）", region.displayName())
    }

    @Test
    fun omitsBlankLocationPartsInsteadOfAddingSeparators() {
        val region = CallerRegion("1380013", "", "深圳市", "中国联通", "")
        assertEquals("深圳市 · 中国联通", region.displayName())
    }
}
