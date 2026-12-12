package com.chinacallerid.diagnostics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SubscriptionTelephonyManagerSelectorTest {
    private val baseManager = "base"
    private val invalidSubscriptionId = -1

    @Test
    fun usesBaseManagerOnlyWhenNoDataSubscriptionIsSelected() {
        val selected = SubscriptionTelephonyManagerSelector.select(
            invalidSubscriptionId, invalidSubscriptionId, baseManager
        ) { "subscription-$it" }

        assertEquals(baseManager, selected)
    }

    @Test
    fun usesManagerForTheSelectedDataSubscription() {
        val selected = SubscriptionTelephonyManagerSelector.select(
            42, invalidSubscriptionId, baseManager
        ) { "subscription-$it" }

        assertEquals("subscription-42", selected)
    }

    @Test
    fun doesNotMisattributeBaseManagerWhenSelectedSubscriptionCannotBeOpened() {
        val selected = SubscriptionTelephonyManagerSelector.select<String>(
            42, invalidSubscriptionId, baseManager
        ) { null }

        assertNull(selected)
    }

    @Test
    fun treatsSubscriptionManagerFailureAsUnavailableInsteadOfFallingBack() {
        val selected = SubscriptionTelephonyManagerSelector.select<String>(
            42, invalidSubscriptionId, baseManager
        ) { throw SecurityException("restricted by platform") }

        assertNull(selected)
    }
}
