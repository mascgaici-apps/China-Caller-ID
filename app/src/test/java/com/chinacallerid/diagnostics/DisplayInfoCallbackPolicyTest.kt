package com.chinacallerid.diagnostics

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DisplayInfoCallbackPolicyTest {
    @Test
    fun acceptsCallbackForCurrentDefaultDataSubscriptionAndListener() {
        assertTrue(DisplayInfoCallbackPolicy.shouldApply(true, 7, 7, 4L, 4L))
    }

    @Test
    fun rejectsCallbackFromPreviousSimAfterSwitch() {
        assertFalse(DisplayInfoCallbackPolicy.shouldApply(true, 9, 7, 5L, 4L))
    }

    @Test
    fun rejectsCallbackAfterActivityStops() {
        assertFalse(DisplayInfoCallbackPolicy.shouldApply(false, 7, 7, 4L, 4L))
    }

    @Test
    fun rejectsQueuedCallbackFromEarlierListenerForSameSim() {
        assertFalse(DisplayInfoCallbackPolicy.shouldApply(true, 7, 7, 6L, 4L))
    }
}
