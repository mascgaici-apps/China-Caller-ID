package com.chinacallerid.caller

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CallerRegionOverlayPlacementTest {
    @Test
    fun placesLabelToRightWhenThereIsRoom() {
        assertEquals(
            CallerRegionOverlayPosition(226, 410),
            CallerRegionOverlayPlacement.calculate(
                numberLeft = 80, numberTop = 410, numberRight = 220, numberBottom = 438,
                screenWidth = 720, screenHeight = 1600,
                labelWidth = 130, labelHeight = 28, horizontalGap = 6, verticalGap = 2
            )
        )
    }

    @Test
    fun movesLabelBelowAndClampsItWhenRightEdgeIsCrowded() {
        assertEquals(
            CallerRegionOverlayPosition(540, 502),
            CallerRegionOverlayPlacement.calculate(
                numberLeft = 570, numberTop = 470, numberRight = 690, numberBottom = 500,
                screenWidth = 720, screenHeight = 1600,
                labelWidth = 180, labelHeight = 30, horizontalGap = 6, verticalGap = 2
            )
        )
    }

    @Test
    fun movesLabelAboveWhenThereIsNoRoomBelow() {
        assertEquals(
            CallerRegionOverlayPosition(40, 1468),
            CallerRegionOverlayPlacement.calculate(
                numberLeft = 40, numberTop = 1500, numberRight = 690, numberBottom = 1530,
                screenWidth = 720, screenHeight = 1536,
                labelWidth = 120, labelHeight = 30, horizontalGap = 6, verticalGap = 2
            )
        )
    }

    @Test
    fun hidesLabelWhenItCannotFitWithoutOverlappingTheNumber() {
        assertNull(
            CallerRegionOverlayPlacement.calculate(
                numberLeft = 20, numberTop = 35, numberRight = 90, numberBottom = 65,
                screenWidth = 120, screenHeight = 100,
                labelWidth = 110, labelHeight = 40, horizontalGap = 6, verticalGap = 2
            )
        )
    }

    @Test
    fun avoidsCoveringAnotherVisibleNumber() {
        assertEquals(
            CallerRegionOverlayPosition(20, 62),
            CallerRegionOverlayPlacement.calculate(
                numberLeft = 20, numberTop = 40, numberRight = 100, numberBottom = 60,
                screenWidth = 300, screenHeight = 200,
                labelWidth = 100, labelHeight = 20, horizontalGap = 6, verticalGap = 2,
                obstacles = listOf(CallerRegionOverlayObstacle(108, 35, 190, 60))
            )
        )
    }

    @Test
    fun hidesLabelWhenEveryCandidateWouldCoverAnotherNumber() {
        assertNull(
            CallerRegionOverlayPlacement.calculate(
                numberLeft = 20, numberTop = 40, numberRight = 100, numberBottom = 60,
                screenWidth = 300, screenHeight = 100,
                labelWidth = 100, labelHeight = 30, horizontalGap = 6, verticalGap = 2,
                obstacles = listOf(
                    CallerRegionOverlayObstacle(108, 35, 190, 65),
                    CallerRegionOverlayObstacle(0, 70, 150, 100),
                    CallerRegionOverlayObstacle(0, 0, 150, 38)
                )
            )
        )
    }

    @Test
    fun avoidsCoveringAnInteractiveCallControl() {
        assertEquals(
            CallerRegionOverlayPosition(20, 122),
            CallerRegionOverlayPlacement.calculate(
                numberLeft = 20, numberTop = 100, numberRight = 100, numberBottom = 120,
                screenWidth = 300, screenHeight = 200,
                labelWidth = 100, labelHeight = 20, horizontalGap = 6, verticalGap = 2,
                obstacles = listOf(CallerRegionOverlayObstacle(105, 90, 230, 120))
            )
        )
    }

    @Test
    fun hidesLabelWhenEveryCandidateWouldCoverAnInteractiveControl() {
        assertNull(
            CallerRegionOverlayPlacement.calculate(
                numberLeft = 20, numberTop = 100, numberRight = 100, numberBottom = 120,
                screenWidth = 300, screenHeight = 200,
                labelWidth = 100, labelHeight = 20, horizontalGap = 6, verticalGap = 2,
                obstacles = listOf(
                    CallerRegionOverlayObstacle(105, 90, 230, 130),
                    CallerRegionOverlayObstacle(0, 122, 130, 150),
                    CallerRegionOverlayObstacle(0, 78, 130, 98)
                )
            )
        )
    }

    @Test
    fun hidesLabelWhenItIsLargerThanTheScreen() {
        assertNull(
            CallerRegionOverlayPlacement.calculate(
                numberLeft = -12, numberTop = -8, numberRight = 30, numberBottom = 0,
                screenWidth = 100, screenHeight = 150,
                labelWidth = 140, labelHeight = 180, horizontalGap = 6, verticalGap = 2
            )
        )
    }
}
