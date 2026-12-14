package com.chinacallerid.caller

import android.content.Context
import android.content.Intent

/** Persistent per-category display preferences shared by the settings page and overlay service. */
object CallerInfoSettings {
    private const val PREFS = "caller_info_preferences"
    private const val KEY_REGION = "show_region"
    private const val KEY_ENTERPRISE = "show_enterprise"
    private const val KEY_COURIER = "show_courier"
    private const val KEY_TELECOM = "show_telecom"
    private const val KEY_RISK = "show_risk"

    // Keep verified-risk warnings unavailable until an authorized, traceable
    // dataset with expiry and revocation handling is bundled.
    private const val VERIFIED_RISK_DATA_AVAILABLE = false

    fun showRegion(context: Context): Boolean = store(context).getBoolean(KEY_REGION, true)
    fun showEnterprise(context: Context): Boolean = store(context).getBoolean(KEY_ENTERPRISE, true)
    fun showCourier(context: Context): Boolean = store(context).getBoolean(KEY_COURIER, true)
    fun showTelecom(context: Context): Boolean = store(context).getBoolean(KEY_TELECOM, true)
    fun showRisk(context: Context): Boolean =
        VERIFIED_RISK_DATA_AVAILABLE && store(context).getBoolean(KEY_RISK, false)

    fun setRegion(context: Context, value: Boolean) = update(context, KEY_REGION, value)
    fun setEnterprise(context: Context, value: Boolean) = update(context, KEY_ENTERPRISE, value)
    fun setCourier(context: Context, value: Boolean) = update(context, KEY_COURIER, value)
    fun setTelecom(context: Context, value: Boolean) = update(context, KEY_TELECOM, value)
    fun setRisk(context: Context, value: Boolean) {
        if (VERIFIED_RISK_DATA_AVAILABLE) update(context, KEY_RISK, value)
    }

    fun isVerifiedRiskDataAvailable(): Boolean = VERIFIED_RISK_DATA_AVAILABLE

    fun identityPreferences(context: Context) = CallerIdentityPreferences(
        showEnterprise = showEnterprise(context),
        showCourier = showCourier(context),
        showTelecomOperator = showTelecom(context),
        showRiskWarnings = showRisk(context)
    )

    private fun store(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun update(context: Context, key: String, value: Boolean) {
        val app = context.applicationContext
        app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(key, value).apply()
        if (key == KEY_REGION && !value) {
            CallerRegionNotification.cancelCurrent(app)
        }
        app.sendBroadcast(Intent(OverlayDisplaySettings.ACTION_CHANGED).setPackage(app.packageName))
    }
}
