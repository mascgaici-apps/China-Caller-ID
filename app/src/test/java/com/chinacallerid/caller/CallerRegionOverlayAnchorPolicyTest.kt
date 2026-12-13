package com.chinacallerid.caller

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CallerRegionOverlayAnchorPolicyTest {
    @Test
    fun acceptsAndroidTextWidgetsEvenWhenTheyExposeChildren() {
        assertTrue(CallerRegionOverlayAnchorPolicy.isTextAnchor("android.widget.TextView", 0))
        assertTrue(CallerRegionOverlayAnchorPolicy.isTextAnchor("androidx.appcompat.widget.AppCompatTextView", 1))
        assertTrue(CallerRegionOverlayAnchorPolicy.isTextAnchor("android.widget.EditText", 1))
    }

    @Test
    fun acceptsLeafCustomAccessibilityNodes() {
        assertTrue(CallerRegionOverlayAnchorPolicy.isTextAnchor("android.view.View", 0))
        assertTrue(CallerRegionOverlayAnchorPolicy.isTextAnchor(null, 0))
    }

    @Test
    fun repeatedCallsWithSameNumberAndViewIdHaveDistinctOverlayKeys() {
        val first = CallerRegionOverlayAnchorPolicy.stableOverlayKey(
            "13800138000", "com.samsung.dialer:id/phone_number", 20, 120, 260, 160
        )
        val second = CallerRegionOverlayAnchorPolicy.stableOverlayKey(
            "13800138000", "com.samsung.dialer:id/phone_number", 20, 180, 260, 220
        )
        assertTrue(first != second)
    }

    @Test
    fun sameCallRowProducesStableOverlayKeyAcrossRepeatedScans() {
        val first = CallerRegionOverlayAnchorPolicy.stableOverlayKey(
            "13800138000", "phone_number", 20, 120, 260, 160
        )
        val second = CallerRegionOverlayAnchorPolicy.stableOverlayKey(
            "13800138000", "phone_number", 20, 120, 260, 160
        )
        assertTrue(first == second)
    }

    @Test
    fun recognizesStandardInteractiveControlsAsProtectedAreas() {
        assertTrue(CallerRegionOverlayAnchorPolicy.isInteractiveObstacle("android.widget.Button", false, false))
        assertTrue(CallerRegionOverlayAnchorPolicy.isInteractiveObstacle("android.widget.ImageButton", false, false))
        assertTrue(CallerRegionOverlayAnchorPolicy.isInteractiveObstacle("android.widget.Switch", false, false))
    }

    @Test
    fun recognizesCustomFocusableClickableControls() {
        assertTrue(CallerRegionOverlayAnchorPolicy.isInteractiveObstacle("android.view.View", true, true))
        // Samsung/vendor call controls may be clickable without exposing focusability.
        assertTrue(CallerRegionOverlayAnchorPolicy.isInteractiveObstacle("android.view.View", true, false))
        assertFalse(CallerRegionOverlayAnchorPolicy.isInteractiveObstacle("android.view.View", false, true))
        assertFalse(CallerRegionOverlayAnchorPolicy.isInteractiveObstacle("android.view.ViewGroup", false, false))
    }

    @Test
    fun rejectsAggregateContainersWithChildren() {
        assertFalse(CallerRegionOverlayAnchorPolicy.isTextAnchor("android.view.ViewGroup", 3))
        assertFalse(CallerRegionOverlayAnchorPolicy.isTextAnchor("android.widget.LinearLayout", 2))
        assertFalse(CallerRegionOverlayAnchorPolicy.isTextAnchor(null, 1))
    }
}
