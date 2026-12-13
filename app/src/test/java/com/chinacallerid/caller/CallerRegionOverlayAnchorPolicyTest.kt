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
    fun rejectsAggregateContainersWithChildren() {
        assertFalse(CallerRegionOverlayAnchorPolicy.isTextAnchor("android.view.ViewGroup", 3))
        assertFalse(CallerRegionOverlayAnchorPolicy.isTextAnchor("android.widget.LinearLayout", 2))
        assertFalse(CallerRegionOverlayAnchorPolicy.isTextAnchor(null, 1))
    }
}
