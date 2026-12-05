package com.sharitabyad.whitebar

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ColorLogicTest {
    private val white = 0xFFFFFFFF.toInt()
    private val black = 0xFF000000.toInt()
    private val gray = 0xFF888888.toInt()

    @Test fun whiteScreenGivesBlackBar() =
        assertTrue(ColorLogic.shouldBeBlack(List(20) { white }, false))

    @Test fun darkScreenGivesWhiteBar() =
        assertFalse(ColorLogic.shouldBeBlack(List(20) { black }, true))

    @Test fun midGrayKeepsCurrentColor() {
        assertTrue(ColorLogic.shouldBeBlack(List(5) { gray }, true))
        assertFalse(ColorLogic.shouldBeBlack(List(5) { gray }, false))
    }

    @Test fun iconsDoNotFlipTheResult() =
        assertTrue(ColorLogic.shouldBeBlack(List(15) { white } + List(5) { black }, false))

    @Test fun noSamplesKeepsCurrentColor() =
        assertTrue(ColorLogic.shouldBeBlack(emptyList(), true))

    @Test fun samplesAvoidTheBarAndStayOnScreen() {
        val points = ColorLogic.samplePoints(100, 2000, 300, 15, 10, 1080, 2020)
        assertEquals(48, points.size) // الصف السفلي خارج الشاشة
        assertTrue(points.all { (x, y) -> x in 100 until 400 && (y < 2000 || y >= 2015) })
    }
}
