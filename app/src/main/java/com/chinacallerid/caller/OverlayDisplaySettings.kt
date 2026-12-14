package com.chinacallerid.caller

import android.content.Context
import android.content.Intent

/** One user-controlled switch shared by the app, the accessibility overlay and Quick Settings. */
object OverlayDisplaySettings {
    const val ACTION_CHANGED = "com.chinacallerid.action.OVERLAY_DISPLAY_CHANGED"
    private const val PREFS = "overlay_display"
    private const val KEY_ENABLED = "enabled"

    fun isEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_ENABLED, true)

    fun setEnabled(context: Context, enabled: Boolean) {
        val app = context.applicationContext
        app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_ENABLED, enabled).apply()
        if (!enabled) CallerRegionNotification.cancelCurrent(app)
        app.sendBroadcast(Intent(ACTION_CHANGED).setPackage(app.packageName))
    }
}
