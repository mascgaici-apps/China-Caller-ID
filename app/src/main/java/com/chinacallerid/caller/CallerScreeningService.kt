package com.chinacallerid.caller

import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.telecom.Call
import android.telecom.CallScreeningService
import android.util.Log
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit

/** Passes every call through immediately; region lookup runs asynchronously and never blocks ringing. */
class CallerScreeningService : CallScreeningService() {
    override fun onScreenCall(details: Call.Details) {
        // Keep the pass-through policy in one testable place so future screening changes
        // cannot accidentally start rejecting, silencing, or hiding calls.
        try {
            respondToCall(details, CallerScreeningPolicy.passThroughResponse())
        } catch (error: RuntimeException) {
            Log.e(TAG, "Could not complete screening response", error)
            return
        }

        // The call has already been passed through. Both the master switch and the
        // region category switch suppress the optional notification lookup.
        if (!OverlayDisplaySettings.isEnabled(applicationContext) ||
            !CallerInfoSettings.showRegion(applicationContext)
        ) return

        // Call.Details.callDirection was added in Android 10 (API 29). The app
        // supports API 26+, so older devices must still pass calls through without
        // touching this newer getter; caller-region lookup is simply unavailable there.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        if (!CallerScreeningPolicy.shouldLookupCallerRegion(
                Build.VERSION.SDK_INT, details.callDirection
            )
        ) return

        // Only interpret telephone URIs as phone numbers. SIP and other handles are
        // deliberately ignored after the call has already been passed through.
        val number = CallerHandleParser.phoneNumber(
            details.handle?.scheme,
            details.handle?.schemeSpecificPart
        ) ?: return
        try {
            lookupExecutor.execute {
                if (!OverlayDisplaySettings.isEnabled(applicationContext) ||
                    !CallerInfoSettings.showRegion(applicationContext)
                ) return@execute
                runCatching { CallerRegionDatabase.getInstance(applicationContext).lookup(number) }
                    .onSuccess { region ->
                        if (region != null &&
                            OverlayDisplaySettings.isEnabled(applicationContext) &&
                            CallerInfoSettings.showRegion(applicationContext)
                        ) {
                            runCatching { showRegionNotification(region) }
                                .onFailure { Log.w(TAG, "Could not show caller region notification", it) }
                        }
                    }
                    .onFailure { Log.w(TAG, "Caller region lookup failed", it) }
            }
        } catch (rejected: RejectedExecutionException) {
            // The call has already been passed through. Drop only the optional lookup;
            // never run database work on the telecom callback thread.
            Log.w(TAG, "Caller lookup queue is full; skipping this optional lookup")
        }
    }

    private fun showRegionNotification(region: CallerRegion) {
        if (!OverlayDisplaySettings.isEnabled(this) || !CallerInfoSettings.showRegion(this)) return
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (!manager.areNotificationsEnabled()) return
        if (!CallerRegionNotification.ensureChannel(manager)) return

        val notification = CallerRegionNotification.build(this, region)
        runCatching {
            manager.notify(CallerRegionNotification.CURRENT_NOTIFICATION_ID, notification)
        }.onFailure { Log.w(TAG, "Could not show caller region notification", it) }
    }

    companion object {
        private const val TAG = "ChinaCallerID"

        // A bounded queue prevents an unusual burst of calls from growing memory forever.
        // AbortPolicy is intentional: rejection is handled above without blocking telecom.
        private val lookupExecutor = ThreadPoolExecutor(
            1, 1, 0L, TimeUnit.MILLISECONDS,
            ArrayBlockingQueue(32),
            { runnable -> Thread(runnable, "caller-region-lookup").apply { isDaemon = true } },
            ThreadPoolExecutor.AbortPolicy()
        )
    }
}
