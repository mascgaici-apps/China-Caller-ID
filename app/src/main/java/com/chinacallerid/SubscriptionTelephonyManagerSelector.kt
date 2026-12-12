package com.chinacallerid

/**
 * Resolves a TelephonyManager for one explicit subscription.
 *
 * Falling back to the process-wide manager after a subscription lookup fails is
 * unsafe on dual-SIM devices: its data can belong to a different SIM.
 */
internal object SubscriptionTelephonyManagerSelector {
    fun <T> select(
        baseManager: T,
        subscriptionId: Int,
        invalidSubscriptionId: Int,
        createForSubscription: (T, Int) -> T?
    ): T? {
        if (subscriptionId == invalidSubscriptionId) return null
        return runCatching { createForSubscription(baseManager, subscriptionId) }.getOrNull()
    }
}
