package com.chinacallerid.caller

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context

/** Centralizes notification privacy and respects notification-channel choices made by the user. */
internal object CallerRegionNotification {
    const val CHANNEL_ID = "caller_region"
    const val CURRENT_NOTIFICATION_ID = 0x434944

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

    fun cancelCurrent(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        manager.cancel(CURRENT_NOTIFICATION_ID)
    }

    fun build(context: Context, region: CallerRegion): Notification =
        Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.sym_call_incoming)
            .setContentTitle("来电归属地")
            .setContentText(region.displayName())
            .setCategory(Notification.CATEGORY_CALL)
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
