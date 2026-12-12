package com.chinacallerid.caller

import org.junit.Assert.assertEquals
import org.junit.Test

class CallerRegionOverlayPlacementTest {
    @Test
    fun placesLabelToRightWhenThereIsRoom() {
        assertEquals(
            CallerRegionOverlayPosition(226, 410),
            CallerRegionOverlayPlacement.calculate(
                numberLeft = 80, numberTop = 410, numberRight = 220, numberBottom = 438,
                screenWidth = 720, labelWidth = 130, horizontalGap = 6, verticalGap = 2
            )
        )
    }

    @Test
    fun movesLabelBelowAndClampsItWhenRightEdgeIsCrowded() {
        assertEquals(
            CallerRegionOverlayPosition(540, 502),
            CallerRegionOverlayPlacement.calculate(
                numberLeft = 570, numberTop = 470, numberRight = 690, numberBottom = 500,
                screenWidth = 720, labelWidth = 180, horizontalGap = 6, verticalGap = 2
            )
        )
    }

    @Test
    fun clampsLabelAtLeftEdgeAndNeverReturnsNegativeCoordinates() {
        assertEquals(
            CallerRegionOverlayPosition(0, 2),
            CallerRegionOverlayPlacement.calculate(
                numberLeft = -12, numberTop = -8, numberRight = 30, numberBottom = 0,
                screenWidth = 100, labelWidth = 140, horizontalGap = 6, verticalGap = 2
            )
        )
    }
}
