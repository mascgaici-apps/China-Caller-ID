package com.chinacallerid.caller

import android.content.Context
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class CallerRegionOverlayDiagnosticsTest {
    private fun context(): Context = RuntimeEnvironment.getApplication()

    @Test
    fun unsupportedAppPackageNamesAreNotPersistedInDiagnostics() {
        val context = context()
        CallerRegionOverlayDiagnostics.reset(context)

        CallerRegionOverlayDiagnostics.recordEvent(
            context,
            eventType = 32,
            packageName = "com.example.privateapp",
            supported = false
        )

        val report = CallerRegionOverlayDiagnostics.report(context)
        assertFalse(report.contains("com.example.privateapp"))
        assertTrue(report.contains("包名"))
    }

    @Test
    fun supportedPhonePackageNameRemainsAvailableForTroubleshooting() {
        val context = context()
        CallerRegionOverlayDiagnostics.reset(context)

        CallerRegionOverlayDiagnostics.recordEvent(
            context,
            eventType = 32,
            packageName = "com.samsung.android.dialer",
            supported = true
        )

        assertTrue(
            CallerRegionOverlayDiagnostics.report(context)
                .contains("com.samsung.android.dialer")
        )
    }
}
