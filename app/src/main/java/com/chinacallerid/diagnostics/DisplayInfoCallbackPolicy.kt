package com.chinacallerid.diagnostics

/** Prevents queued callbacks from a previous SIM or stopped Activity overwriting current diagnostics. */
internal object DisplayInfoCallbackPolicy {
    fun shouldApply(
        activityStarted: Boolean,
        currentSubscriptionId: Int,
        listenerSubscriptionId: Int
    ): Boolean =
        activityStarted && currentSubscriptionId == listenerSubscriptionId
}
