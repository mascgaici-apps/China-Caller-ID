package com.chinacallerid.caller

import android.telecom.Call
import android.telecom.CallScreeningService
import android.util.Log

/** Safe first milestone: pass every call through; never block or silence callers. */
class CallerScreeningService : CallScreeningService() {
    override fun onScreenCall(details: Call.Details) {
        val response = CallResponse.Builder()
            .setDisallowCall(false)
            .setRejectCall(false)
            .setSkipCallLog(false)
            .setSkipNotification(false)
            .setSilenceCall(false)
            .build()
        try {
            respondToCall(details, response)
        } catch (error: RuntimeException) {
            Log.e("ChinaCallerID", "Could not complete screening response", error)
        }
    }
}
