package com.chinacallerid.caller

data class CallerRegionOverlayPosition(val x: Int, val y: Int)

/** Places a compact label beside a number, falling below it only when the right edge is crowded. */
object CallerRegionOverlayPlacement {
    fun calculate(
        numberLeft: Int,
        numberTop: Int,
        numberRight: Int,
        numberBottom: Int,
        screenWidth: Int,
        labelWidth: Int,
        horizontalGap: Int,
        verticalGap: Int
    ): CallerRegionOverlayPosition {
        val safeScreenWidth = screenWidth.coerceAtLeast(0)
        val safeLabelWidth = labelWidth.coerceAtLeast(0)
        val gap = horizontalGap.coerceAtLeast(0)
        val placeRight = numberRight + gap + safeLabelWidth <= safeScreenWidth
        val x = if (placeRight) {
            (numberRight + gap).coerceAtLeast(0)
        } else {
            numberLeft.coerceAtLeast(0).coerceAtMost(
                (safeScreenWidth - safeLabelWidth).coerceAtLeast(0)
            )
        }
        val y = if (placeRight) numberTop else numberBottom + verticalGap.coerceAtLeast(0)
        return CallerRegionOverlayPosition(x, y.coerceAtLeast(0))
    }
}
