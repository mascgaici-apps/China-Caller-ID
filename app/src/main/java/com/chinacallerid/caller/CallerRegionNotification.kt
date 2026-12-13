package com.chinacallerid.caller

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context

/** Centralizes notification privacy and respects notification-channel choices made by the user. */
internal object CallerRegionNotification {
    const val CHANNEL_ID = "caller_region"

    /**
     * Creates the channel only when it does not exist. Existing importance is user-owned:
     * never raise a user's downgraded channel or re-enable a channel they disabled.
     */
    fun ensureChannel(manager: NotificationManager): Boolean {
        val existing = manager.getNotificationChannel(CHANNEL_ID)
        if (existing == null) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "来电归属地", NotificationManager.IMPORTANCE_HIGH)
            )
            return true
        }
        return existing.importance != NotificationManager.IMPORTANCE_NONE
    }

    fun build(context: Context, region: CallerRegion): Notification =
        Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.sym_call_incoming)
            .setContentTitle("来电归属地")
            .setContentText(region.displayName())
            .setCategory(Notification.CATEGORY_CALL)
            // The notification contains only the resolved region, never the caller's
            // phone number. Make that limited information available on the lock screen
            // so incoming calls can still show a useful region when overlays are hidden.
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setPublicVersion(
                Notification.Builder(context, CHANNEL_ID)
                    .setSmallIcon(android.R.drawable.sym_call_incoming)
                    .setContentTitle("来电归属地")
                    .setContentText(region.displayName())
                    .setCategory(Notification.CATEGORY_CALL)
                    .build()
            )
            .setAutoCancel(true)
            .build()
}
