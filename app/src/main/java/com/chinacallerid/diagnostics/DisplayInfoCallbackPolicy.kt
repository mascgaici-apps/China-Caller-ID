package com.chinacallerid.diagnostics

/** Rejects queued callbacks from stopped listeners and previous SIM subscriptions. */
internal object DisplayInfoCallbackPolicy {
    fun shouldApply(
        activityStarted: Boolean,
        currentSubscriptionId: Int,
        listenerSubscriptionId: Int,
        currentGeneration: Long,
        listenerGeneration: Long
    ): Boolean =
        activityStarted &&
            currentSubscriptionId == listenerSubscriptionId &&
            currentGeneration == listenerGeneration
}
