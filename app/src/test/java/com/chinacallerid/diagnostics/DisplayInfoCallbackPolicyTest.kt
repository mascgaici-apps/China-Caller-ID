package com.chinacallerid.diagnostics

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DisplayInfoCallbackPolicyTest {
    @Test
    fun acceptsCallbackForCurrentDefaultDataSubscription() {
        assertTrue(DisplayInfoCallbackPolicy.shouldApply(true, 7, 7))
    }

    @Test
    fun rejectsCallbackFromPreviousSimAfterSwitch() {
        assertFalse(DisplayInfoCallbackPolicy.shouldApply(true, 9, 7))
    }

    @Test
    fun rejectsCallbackAfterActivityStops() {
        assertFalse(DisplayInfoCallbackPolicy.shouldApply(false, 7, 7))
    }
}
