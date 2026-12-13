package com.chinacallerid.caller

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CallerRegionOverlayWindowPolicyTest {
    @Test
    fun allowsSamsungAndAndroidCallSurfaces() {
        assertTrue(CallerRegionOverlayWindowPolicy.isSupported("com.samsung.android.dialer"))
        assertTrue(CallerRegionOverlayWindowPolicy.isSupported("com.samsung.android.incallui"))
        assertTrue(CallerRegionOverlayWindowPolicy.isSupported("com.android.phone"))
    }

    @Test
    fun allowsSystemUiHostsUsedByLockScreenCalls() {
        assertTrue(CallerRegionOverlayWindowPolicy.isSupported("com.android.systemui"))
        assertTrue(CallerRegionOverlayWindowPolicy.isSupported("com.samsung.android.systemui"))
    }

    @Test
    fun rejectsUnrelatedAppsAndMissingPackageNames() {
        assertFalse(CallerRegionOverlayWindowPolicy.isSupported("com.example.social"))
        assertFalse(CallerRegionOverlayWindowPolicy.isSupported("com.android.settings"))
        assertFalse(CallerRegionOverlayWindowPolicy.isSupported(null))
    }
}
