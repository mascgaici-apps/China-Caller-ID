package com.chinacallerid.caller

data class CallerRegionOverlayPosition(val x: Int, val y: Int)

/**
 * Places a compact label beside a number without covering its anchor.
 * Returns null when the label cannot fit in a non-overlapping position.
 */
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
    ): CallerRegionOverlayPosition? {
        val safeWidth = screenWidth.coerceAtLeast(0)
        val safeHeight = screenHeight.coerceAtLeast(0)
        val safeLabelWidth = labelWidth.coerceAtLeast(0)
        val safeLabelHeight = labelHeight.coerceAtLeast(0)
        if (safeWidth == 0 || safeHeight == 0 ||
            safeLabelWidth > safeWidth || safeLabelHeight > safeHeight
        ) return null

        val xMax = safeWidth - safeLabelWidth
        val yMax = safeHeight - safeLabelHeight
        val gapX = horizontalGap.coerceAtLeast(0)
        val gapY = verticalGap.coerceAtLeast(0)
        val placeRight = numberRight + gapX + safeLabelWidth <= safeWidth
        val x = if (placeRight) {
            (numberRight + gapX).coerceAtLeast(0).coerceAtMost(xMax)
        } else {
            numberLeft.coerceAtLeast(0).coerceAtMost(xMax)
        }
        val y = when {
            placeRight -> numberTop.coerceAtLeast(0).coerceAtMost(yMax)
            numberBottom + gapY + safeLabelHeight <= safeHeight -> numberBottom + gapY
            numberTop - gapY - safeLabelHeight >= 0 -> numberTop - gapY - safeLabelHeight
            else -> return null
        }
        return CallerRegionOverlayPosition(x, y)
    }
}
