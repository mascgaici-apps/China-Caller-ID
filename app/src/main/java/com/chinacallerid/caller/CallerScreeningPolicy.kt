package com.chinacallerid.caller

import android.telecom.CallScreeningService

/** The app is informational only: it must never alter the user's incoming-call behavior. */
internal object CallerScreeningPolicy {
    fun passThroughResponse(): CallScreeningService.CallResponse =
        CallScreeningService.CallResponse.Builder()
            .setDisallowCall(false)
            .setRejectCall(false)
            .setSkipCallLog(false)
            .setSkipNotification(false)
            .setSilenceCall(false)
            .build()
}
