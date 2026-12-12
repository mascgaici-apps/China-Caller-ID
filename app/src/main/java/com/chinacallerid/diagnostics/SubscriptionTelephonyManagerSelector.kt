package com.chinacallerid.diagnostics

/**
 * Selects the TelephonyManager for the requested data subscription.
 *
 * Falling back to the base manager when a valid subscription-specific manager cannot
 * be created can silently attribute another SIM's network state to the selected SIM.
 * In that case return null so the report clearly shows unavailable data instead.
 */
internal object SubscriptionTelephonyManagerSelector {
    fun <T : Any> select(
        subscriptionId: Int,
        invalidSubscriptionId: Int,
        baseManager: T,
        createForSubscription: (Int) -> T?
    ): T? {
        if (subscriptionId == invalidSubscriptionId) return baseManager
        return runCatching { createForSubscription(subscriptionId) }.getOrNull()
    }
}
