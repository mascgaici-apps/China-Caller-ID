package com.chinacallerid.caller

/**
 * Rejects aggregate accessibility containers as badge anchors. Their text may
 * include a descendant phone number even though their bounds cover an entire row.
 */
internal object CallerRegionOverlayAnchorPolicy {
    fun isTextAnchor(className: String?, childCount: Int): Boolean {
        val simpleName = className?.substringAfterLast('.')?.substringAfterLast(36.toChar()).orEmpty()
        val isTextWidget = simpleName.endsWith("TextView") ||
            simpleName.endsWith("EditText") ||
            simpleName == "Button"
        return isTextWidget || childCount == 0
    }

    /**
     * Gives every visible occurrence its own identity. Phone apps commonly recycle the
     * same TextView resource ID for every call-log row, so number + view ID alone
     * incorrectly collapses repeated calls from the same number into one badge.
     */
    fun stableOverlayKey(number: String, identity: String, left: Int, top: Int, right: Int, bottom: Int): String =
        "$number|$identity|$left,$top,$right,$bottom"

    /** Identifies compact interactive controls whose screen area must stay unobstructed. */
    fun isInteractiveObstacle(className: String?, clickable: Boolean, focusable: Boolean): Boolean {
        val simpleName = className?.substringAfterLast('.')?.substringAfterLast(36.toChar()).orEmpty()
        val knownControl = simpleName in setOf(
            "Button", "ImageButton", "CompoundButton", "CheckBox", "RadioButton",
            "Switch", "SwitchCompat", "ToggleButton", "Spinner", "SeekBar"
        )
        // Vendor call controls are not always focusable in Samsung's accessibility tree.
        // A clickable node with a compact, on-screen bound is still protected by the
        // caller before it is added as an obstacle; do not require focusability here.
        return knownControl || clickable
    }
}
