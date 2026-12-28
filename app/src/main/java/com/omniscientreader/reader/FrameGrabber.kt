package com.omniscientreader.reader

import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.Image
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper

sealed interface Grab {
    class Frame(val bitmap: Bitmap) : Grab
    data object Blocked : Grab
    data object Failed : Grab
}

/**
 * Takes single still frames from a screen capture session.
 * The virtual display is created once (Android 14+ allows only one per approval) and has no surface while idle,
 * so nothing is captured or copied until [grab] is called. Frames live in memory only.
 */
class FrameGrabber(projection: MediaProjection, width: Int, height: Int, private val dpi: Int) {
    private val thread = HandlerThread("panel-capture").apply { start() }
    private val worker = Handler(thread.looper)
    private val main = Handler(Looper.getMainLooper())
    private var w = width
    private var h = height
    private val display: VirtualDisplay = projection.createVirtualDisplay(
        "EasyReadPanel", w, h, dpi, DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, null, null, worker)
        ?: error("No virtual display")

    /** Captures the screen at its current size and reports back once, on the main thread. */
    fun grab(width: Int, height: Int, onResult: (Grab) -> Unit) {
        worker.post {
            runCatching { capture(width, height, onResult) }.onFailure { main.post { onResult(Grab.Failed) } }
        }
    }

    private fun capture(width: Int, height: Int, onResult: (Grab) -> Unit) {
        if (width != w || height != h) { w = width; h = height; display.resize(w, h, dpi) }
        val reader = ImageReader.newInstance(w, h, PixelFormat.RGBA_8888, 2)
        var done = false
        var sawBlack = false
        var timeout: Runnable? = null

        fun finish(result: Grab) {
            if (done) return
            done = true
            timeout?.let { worker.removeCallbacks(it) }
            runCatching { display.surface = null }
            reader.close()
            main.post { onResult(result) }
        }

        reader.setOnImageAvailableListener({ r ->
            if (done) return@setOnImageAvailableListener
            runCatching {
                val image = r.acquireLatestImage() ?: return@setOnImageAvailableListener
                val bitmap = image.use { toBitmap(it) }
                // The very first frame can be empty, so a black one only counts if nothing better follows.
                if (FrameCheck.looksBlocked(sample(bitmap))) { sawBlack = true; bitmap.recycle() } else finish(Grab.Frame(bitmap))
            }.onFailure { finish(Grab.Failed) }
        }, worker)
        display.surface = reader.surface
        timeout = Runnable { finish(if (sawBlack) Grab.Blocked else Grab.Failed) }.also { worker.postDelayed(it, WAIT_MS) }
    }

    private fun toBitmap(image: Image): Bitmap {
        val plane = image.planes[0]
        val rowPixels = plane.rowStride / plane.pixelStride      // rows can be padded wider than the screen
        val padded = Bitmap.createBitmap(rowPixels, image.height, Bitmap.Config.ARGB_8888)
        padded.copyPixelsFromBuffer(plane.buffer)
        if (rowPixels == image.width) return padded
        return Bitmap.createBitmap(padded, 0, 0, image.width, image.height).also { padded.recycle() }
    }

    /** A coarse grid from the middle of the screen; the system bars are skipped because they stay visible over blocked apps. */
    private fun sample(b: Bitmap): IntArray {
        val cols = 24; val rows = 40
        return IntArray(cols * rows) { i ->
            val x = ((i % cols) + 0.5f) / cols * b.width
            val y = (0.12f + 0.74f * ((i / cols) + 0.5f) / rows) * b.height
            b.getPixel(x.toInt(), y.toInt())
        }
    }

    fun release() {
        worker.post { runCatching { display.surface = null }; display.release(); thread.quitSafely() }
    }

    private companion object {
        const val WAIT_MS = 900L
    }
}
