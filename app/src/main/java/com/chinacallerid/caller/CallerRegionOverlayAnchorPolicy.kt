package com.chinacallerid.caller

/**
 * Rejects aggregate accessibility containers as badge anchors. Their text may
 * include a descendant phone number even though their bounds cover an entire row.
 */
internal object CallerRegionOverlayAnchorPolicy {
    fun isTextAnchor(className: String?, childCount: Int): Boolean {
        val simpleName = className?.substringAfterLast('.')?.substringAfterLast('$').orEmpty()
        val isTextWidget = simpleName.endsWith("TextView") ||
            simpleName.endsWith("EditText") ||
            simpleName == "Button"
        return isTextWidget || childCount == 0
    }
}
