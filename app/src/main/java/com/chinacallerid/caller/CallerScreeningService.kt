package com.chinacallerid.caller

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.telecom.Call
import android.telecom.CallScreeningService
import android.util.Log
import java.util.concurrent.Executors

/** Passes every call through immediately; region lookup runs asynchronously and never blocks ringing. */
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
            Log.e(TAG, "Could not complete screening response", error)
            return
        }

        if (details.callDirection == Call.Details.DIRECTION_INCOMING) {
            val number = details.handle?.schemeSpecificPart ?: return
            lookupExecutor.execute {
                runCatching { CallerRegionDatabase.getInstance(applicationContext).lookup(number) }
                    .onSuccess { region -> if (region != null) showRegionNotification(region) }
                    .onFailure { Log.w(TAG, "Caller region lookup failed", it) }
            }
        }
    }

    private fun showRegionNotification(region: CallerRegion) {
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "来电归属地", NotificationManager.IMPORTANCE_HIGH)
            )
        }
        val notification = if (Build.VERSION.SDK_INT >= 26) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }.setSmallIcon(android.R.drawable.sym_call_incoming)
            .setContentTitle("来电归属地")
            .setContentText(region.displayName())
            .setCategory(Notification.CATEGORY_CALL)
            .setAutoCancel(true)
            .build()
        runCatching { manager.notify((System.nanoTime() and 0x7fffffff).toInt(), notification) }
            .onFailure { Log.w(TAG, "Could not show caller region notification", it) }
    }

    companion object {
        private const val TAG = "ChinaCallerID"
        private const val CHANNEL_ID = "caller_region"
        private val lookupExecutor = Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "caller-region-lookup").apply { isDaemon = true }
        }
    }
}
