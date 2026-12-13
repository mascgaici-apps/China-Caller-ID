package com.chinacallerid.caller

data class CallerRegionOverlayPosition(val x: Int, val y: Int)

/** A screen-space rectangle that a badge must not cover. */
data class CallerRegionOverlayObstacle(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int
) {
    fun intersects(x: Int, y: Int, width: Int, height: Int): Boolean =
        x < right && x + width > left && y < bottom && y + height > top
}

/**
 * Places a compact label beside a number without covering its anchor, another
 * visible number, or a previously placed label. Returns null when no safe
 * non-overlapping position is available.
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
        verticalGap: Int,
        obstacles: List<CallerRegionOverlayObstacle> = emptyList()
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
        val candidates = buildList {
            val rightX = numberRight + gapX
            if (rightX >= 0 && rightX <= xMax) {
                add(CallerRegionOverlayPosition(rightX, numberTop.coerceIn(0, yMax)))
            }

            val belowY = numberBottom + gapY
            if (belowY >= 0 && belowY <= yMax) {
                add(CallerRegionOverlayPosition(numberLeft.coerceIn(0, xMax), belowY))
            }

            val aboveY = numberTop - gapY - safeLabelHeight
            if (aboveY >= 0 && aboveY <= yMax) {
                add(CallerRegionOverlayPosition(numberLeft.coerceIn(0, xMax), aboveY))
            }

            val leftX = numberLeft - gapX - safeLabelWidth
            if (leftX >= 0 && leftX <= xMax) {
                add(CallerRegionOverlayPosition(leftX, numberTop.coerceIn(0, yMax)))
            }
        }

        return candidates.firstOrNull { candidate ->
            obstacles.none {
                it.intersects(candidate.x, candidate.y, safeLabelWidth, safeLabelHeight)
            }
        }
    }
}
