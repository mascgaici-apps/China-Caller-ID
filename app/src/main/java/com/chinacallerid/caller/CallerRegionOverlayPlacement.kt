package com.chinacallerid.caller

data class CallerRegionOverlayPosition(val x: Int, val y: Int)

/** Places a compact label beside a number and keeps it inside the visible screen bounds. */
object CallerRegionOverlayPlacement {
    fun calculate(
        numberLeft: Int,
        numberTop: Int,
        numberRight: Int,
        numberBottom: Int,
        screenWidth: Int,
        screenHeight: Int,
        labelWidth: Int,
        labelHeight: Int,
        horizontalGap: Int,
        verticalGap: Int
    ): CallerRegionOverlayPosition {
        val safeWidth = screenWidth.coerceAtLeast(0)
        val safeHeight = screenHeight.coerceAtLeast(0)
        val safeLabelWidth = labelWidth.coerceAtLeast(0)
        val safeLabelHeight = labelHeight.coerceAtLeast(0)
        val xMax = (safeWidth - safeLabelWidth).coerceAtLeast(0)
        val yMax = (safeHeight - safeLabelHeight).coerceAtLeast(0)
        val gapX = horizontalGap.coerceAtLeast(0)
        val gapY = verticalGap.coerceAtLeast(0)
        val placeRight = numberRight + gapX + safeLabelWidth <= safeWidth
        val x = if (placeRight) {
            (numberRight + gapX).coerceAtLeast(0).coerceAtMost(xMax)
        } else {
            numberLeft.coerceAtLeast(0).coerceAtMost(xMax)
        }
        val preferredY = when {
            placeRight -> numberTop
            numberBottom + gapY + safeLabelHeight <= safeHeight -> numberBottom + gapY
            numberTop - gapY - safeLabelHeight >= 0 -> numberTop - gapY - safeLabelHeight
            else -> numberBottom + gapY
        }
        return CallerRegionOverlayPosition(x, preferredY.coerceAtLeast(0).coerceAtMost(yMax))
    }
}
