package com.chinacallerid.caller

import android.telecom.Call
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CallerScreeningPolicyTest {
    @Test
    fun passThroughResponsePreservesEveryIncomingCallBehavior() {
        val response = CallerScreeningPolicy.passThroughResponse()

        assertFalse("The service must not disallow calls", response.disallowCall)
        assertFalse("The service must not reject calls", response.rejectCall)
        assertFalse("The service must not skip the call log", response.skipCallLog)
        assertFalse("The service must not skip the system call notification", response.skipNotification)
        assertFalse("The service must not silence calls", response.silenceCall)
    }

    @Test
    fun androidNineAndOlderNeverAttemptCallerRegionLookup() {
        assertFalse(
            CallerScreeningPolicy.shouldLookupCallerRegion(28, Call.Details.DIRECTION_INCOMING)
        )
        assertFalse(
            CallerScreeningPolicy.shouldLookupCallerRegion(26, Call.Details.DIRECTION_INCOMING)
        )
    }

    @Test
    fun androidTenAndNewerOnlyLookupIncomingCalls() {
        assertTrue(
            CallerScreeningPolicy.shouldLookupCallerRegion(29, Call.Details.DIRECTION_INCOMING)
        )
        assertFalse(
            CallerScreeningPolicy.shouldLookupCallerRegion(35, Call.Details.DIRECTION_OUTGOING)
        )
    }
}
