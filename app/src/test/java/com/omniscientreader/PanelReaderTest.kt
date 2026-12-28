package com.omniscientreader

import com.omniscientreader.reader.BubbleMath
import com.omniscientreader.reader.CropMath
import com.omniscientreader.reader.FrameCheck
import com.omniscientreader.reader.PxBox
import com.omniscientreader.reader.ReaderSetup
import com.omniscientreader.reader.SetupStep
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PanelReaderTest {
    @Test fun dragInAnyDirectionGivesTheSameBox() {
        val want = PxBox(10, 20, 110, 220)
        assertEquals(want, CropMath.fromDrag(10f, 20f, 110f, 220f))
        assertEquals(want, CropMath.fromDrag(110f, 220f, 10f, 20f))
        assertEquals(want, CropMath.fromDrag(110f, 20f, 10f, 220f))
    }

    @Test fun cropMatchesTheBoxWhenTheOverlayFillsTheScreen() {
        val box = PxBox(100, 300, 500, 700)
        assertEquals(box, CropMath.toFrame(box, 0, 0, 1080, 2400))      // upright
        assertEquals(box, CropMath.toFrame(box, 0, 0, 2400, 1080))      // on its side
    }

    @Test fun cropAllowsForANotchInEveryRotation() {
        val box = PxBox(100, 300, 500, 700)
        assertEquals(PxBox(100, 390, 500, 790), CropMath.toFrame(box, 0, 90, 1080, 2400))    // notch on top
        assertEquals(PxBox(190, 300, 590, 700), CropMath.toFrame(box, 90, 0, 2400, 1080))    // notch on the left
        assertEquals(box, CropMath.toFrame(box, 0, 0, 2400, 1080))                           // notch on the right: no shift
    }

    @Test fun cropNeverLeavesTheFrame() {
        assertEquals(PxBox(0, 0, 1080, 2400), CropMath.toFrame(PxBox(-50, -50, 2000, 3000), 0, 0, 1080, 2400))
        assertNull(CropMath.toFrame(PxBox(1200, 10, 1300, 90), 0, 0, 1080, 2400))
    }

    @Test fun tinyBoxesAreRejected() {
        assertTrue(CropMath.isTooSmall(PxBox(0, 0, 5, 200), 40))
        assertFalse(CropMath.isTooSmall(PxBox(0, 0, 40, 40), 40))
    }

    @Test fun bubbleSnapsToTheNearestEdgeAndStaysOnScreen() {
        assertFalse(BubbleMath.isRightSide(200, 150, 1080))
        assertTrue(BubbleMath.isRightSide(600, 150, 1080))
        assertEquals(10, BubbleMath.edgeX(false, 150, 1080, 10))
        assertEquals(920, BubbleMath.edgeX(true, 150, 1080, 10))
        assertEquals(100, BubbleMath.clampY(-40, 150, 2400, 100, 200))
        assertEquals(2050, BubbleMath.clampY(9000, 150, 2400, 100, 200))
        assertEquals(100, BubbleMath.clampY(50, 150, 300, 100, 200))     // very short window must not crash
    }

    @Test fun bubbleKeepsItsRelativeHeightWhenTurned() {
        assertEquals(540, BubbleMath.afterRotation(1200, 2400, 1080))
        assertEquals(7, BubbleMath.afterRotation(7, 0, 1080))
    }

    @Test fun onlyAFullyBlackScreenCountsAsBlocked() {
        val black = 0xFF000000.toInt()
        assertTrue(FrameCheck.looksBlocked(IntArray(100) { black }))
        assertFalse(FrameCheck.looksBlocked(IntArray(100) { if (it == 50) 0xFFFFFFFF.toInt() else black }))
        assertFalse(FrameCheck.looksBlocked(IntArray(100) { 0xFF121212.toInt() }))    // a dark theme is not blocked
        assertFalse(FrameCheck.looksBlocked(IntArray(0)))
    }

    @Test fun setupAsksForOneThingAtATime() {
        assertEquals(SetupStep.UNSUPPORTED, ReaderSetup.next(28, true, true))
        assertEquals(SetupStep.OVERLAY, ReaderSetup.next(29, false, false))
        assertEquals(SetupStep.NOTIFICATIONS, ReaderSetup.next(33, true, false))
        assertEquals(SetupStep.READY, ReaderSetup.next(36, true, true))
        assertTrue(ReaderSetup.canStart(33, canOverlay = true))
        assertFalse(ReaderSetup.canStart(33, canOverlay = false))
    }
}
