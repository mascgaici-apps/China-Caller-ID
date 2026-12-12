package com.chinacallerid

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SubscriptionTelephonyManagerSelectorTest {
    @Test
    fun selectsOnlyTheRequestedSubscriptionManager() {
        val selected = SubscriptionTelephonyManagerSelector.select(
            "base", 12, -1
        ) { manager, subscriptionId -> "$manager-$subscriptionId" }

        assertEquals("base-12", selected)
    }

    @Test
    fun doesNotFallBackToBaseManagerWhenSubscriptionLookupFails() {
        val selected = SubscriptionTelephonyManagerSelector.select<String>(
            "base", 12, -1
        ) { _, _ -> null }

        assertNull(selected)
    }

    @Test
    fun doesNotUseBaseManagerWhenDefaultSubscriptionIsUnknown() {
        val selected = SubscriptionTelephonyManagerSelector.select(
            "base", -1, -1
        ) { manager, _ -> manager }

        assertNull(selected)
    }

    @Test
    fun containsVendorExceptionsAndReturnsUnavailable() {
        val selected = SubscriptionTelephonyManagerSelector.select<String>(
            "base", 12, -1
        ) { _, _ -> throw SecurityException("blocked") }

        assertNull(selected)
    }
}
