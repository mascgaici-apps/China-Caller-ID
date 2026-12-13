package com.chinacallerid.caller

/**
 * Restricts accessibility traversal to known phone, dialer, messaging, and
 * lock-screen call surfaces. SystemUI is included because some Samsung builds
 * host incoming-call UI there; arbitrary foreground apps are never traversed.
 */
internal object CallerRegionOverlayWindowPolicy {
    private val supportedPackages = setOf(
        "com.samsung.android.dialer",
        "com.samsung.android.incallui",
        "com.samsung.android.app.telephonyui",
        "com.android.dialer",
        "com.android.incallui",
        "com.android.phone",
        "com.samsung.android.contacts",
        "com.samsung.android.app.contacts",
        "com.google.android.contacts",
        "com.android.contacts",
        "com.samsung.android.messaging",
        "com.google.android.apps.messaging",
        "com.android.systemui",
        "com.samsung.android.systemui"
    )

    fun isSupported(packageName: String?): Boolean =
        packageName != null && packageName in supportedPackages
}
