package com.chinacallerid.caller

import android.os.Build
import android.telecom.Call
import android.telecom.CallScreeningService

/** The app is informational only: it must never alter the user's incoming-call behavior. */
internal object CallerScreeningPolicy {
    fun passThroughResponse(): CallScreeningService.CallResponse {
        val builder = CallScreeningService.CallResponse.Builder()
            .setDisallowCall(false)
            .setRejectCall(false)
            .setSkipCallLog(false)
            .setSkipNotification(false)

        // setSilenceCall was added in API 29. Its default is false on API 26–28.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            builder.setSilenceCall(false)
        }
        return builder.build()
    }

    /**
     * callDirection is only safe to read on Android 10+ (API 29).
     * Keep the SDK gate testable so older supported versions always pass calls through
     * without attempting caller-region lookup through an unavailable platform API.
     */
    fun shouldLookupCallerRegion(sdkInt: Int, callDirection: Int): Boolean =
        sdkInt >= Build.VERSION_CODES.Q && callDirection == Call.Details.DIRECTION_INCOMING
}
