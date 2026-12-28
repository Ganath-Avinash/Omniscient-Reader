package com.omniscientreader.reader

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** A box in whole pixels. right and bottom are exclusive. */
data class PxBox(val left: Int, val top: Int, val right: Int, val bottom: Int) {
    val width get() = right - left
    val height get() = bottom - top
    val centerX get() = (left + right) / 2
    val centerY get() = (top + bottom) / 2
    fun contains(x: Int, y: Int) = x in left until right && y in top until bottom
}

/** Turns the reader's drag into the exact pixels to cut out of the captured frame. No Android classes, so it is unit tested. */
object CropMath {
    /** A drag can go in any direction; this always gives left < right and top < bottom. */
    fun fromDrag(x0: Float, y0: Float, x1: Float, y1: Float) =
        PxBox(min(x0, x1).roundToInt(), min(y0, y1).roundToInt(), max(x0, x1).roundToInt(), max(y0, y1).roundToInt())

    fun isTooSmall(box: PxBox, minSide: Int) = box.width < minSide || box.height < minSide

    /**
     * [offsetX]/[offsetY] is where the selection view sits on the screen. It is not always 0,0 (notch, system bars),
     * and ignoring it is what makes a crop land slightly off. Returns null if the box misses the frame completely.
     */
    fun toFrame(box: PxBox, offsetX: Int, offsetY: Int, frameW: Int, frameH: Int): PxBox? {
        val out = PxBox(
            (box.left + offsetX).coerceIn(0, frameW), (box.top + offsetY).coerceIn(0, frameH),
            (box.right + offsetX).coerceIn(0, frameW), (box.bottom + offsetY).coerceIn(0, frameH),
        )
        return if (out.width <= 0 || out.height <= 0) null else out
    }
}

object BubbleMath {
    fun isRightSide(x: Int, bubble: Int, screenW: Int) = x + bubble / 2 >= screenW / 2
    fun edgeX(right: Boolean, bubble: Int, screenW: Int, margin: Int) = if (right) screenW - bubble - margin else margin
    fun clampY(y: Int, bubble: Int, screenH: Int, top: Int, bottom: Int) =
        y.coerceIn(top, max(top, screenH - bubble - bottom))
    /** Keeps the bubble at the same relative height when the phone is turned. */
    fun afterRotation(y: Int, oldH: Int, newH: Int) = if (oldH <= 0) y else (y.toFloat() / oldH * newH).roundToInt()
}

object FrameCheck {
    /** Apps that forbid screenshots come out pure black. [pixels] are ARGB samples from the middle of the screen. */
    fun looksBlocked(pixels: IntArray): Boolean = pixels.isNotEmpty() && pixels.all {
        ((it shr 16) and 0xFF) <= 2 && ((it shr 8) and 0xFF) <= 2 && (it and 0xFF) <= 2
    }
}

/** What the setup screen should ask for next. Notifications are helpful but never block reading. */
enum class SetupStep { UNSUPPORTED, OVERLAY, NOTIFICATIONS, READY }

object ReaderSetup {
    const val MIN_SDK = 29      // Android 10
    fun next(sdk: Int, canOverlay: Boolean, canNotify: Boolean): SetupStep = when {
        sdk < MIN_SDK -> SetupStep.UNSUPPORTED
        !canOverlay -> SetupStep.OVERLAY
        !canNotify -> SetupStep.NOTIFICATIONS
        else -> SetupStep.READY
    }
    fun canStart(sdk: Int, canOverlay: Boolean) = sdk >= MIN_SDK && canOverlay
}
