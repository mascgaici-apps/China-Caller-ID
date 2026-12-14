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
    fun unsupportedAppPackageNamesAreNeverPersistedOrExported() {
        val context = context()
        CallerRegionOverlayDiagnostics.reset(context)
        context.getSharedPreferences("caller_region_overlay_diagnostics", Context.MODE_PRIVATE)
            .edit().putString("last_event_package", "com.example.legacy").commit()

        CallerRegionOverlayDiagnostics.recordEvent(
            context,
            eventType = 32,
            supported = false
        )

        val report = CallerRegionOverlayDiagnostics.report(context)
        assertFalse(report.contains("com.example.privateapp"))
        assertFalse(report.contains("com.example.legacy"))
        assertFalse(
            context.getSharedPreferences("caller_region_overlay_diagnostics", Context.MODE_PRIVATE)
                .contains("last_event_package")
        )
        assertTrue(report.contains("最近事件类型"))
        assertTrue(report.contains("受支持应用事件：0"))
        assertTrue(report.contains("其他应用事件：1"))
    }

    @Test
    fun supportedPhonePackageNamesAreAlsoExcludedFromDiagnostics() {
        val context = context()
        CallerRegionOverlayDiagnostics.reset(context)

        CallerRegionOverlayDiagnostics.recordEvent(
            context,
            eventType = 32,
            supported = true
        )

        val report = CallerRegionOverlayDiagnostics.report(context)
        assertFalse(report.contains("com.samsung.android.dialer"))
        assertTrue(report.contains("受支持应用事件：1"))
        assertTrue(report.contains("其他应用事件：0"))
    }
}
