package com.omniscientreader.reader

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.os.SystemClock
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.suspendCoroutine

/** [firstTry] is what the first pass alone gave, kept so the reading test can show whether the second pass earns its time. */
class PanelReading(val words: List<CleanWord>, val firstTry: List<CleanWord>, val passes: Int, val millis: Long)

/**
 * Reads the text in part of a captured frame with Google ML Kit. The model is inside the app and runs on the phone.
 * Pictures made here are small copies that are recycled as soon as they have been read.
 */
class PanelTextReader(inDictionary: (String) -> Boolean) {
    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    private val cleaner = WordCleaner(inDictionary)

    /** Loads the model now, so the first real panel does not wait for it. */
    suspend fun warmUp() = withContext(Dispatchers.Default) {
        val blank = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        try { recognise(blank); cleaner.known("constellation") } finally { blank.recycle() }
        Unit
    }

    /**
     * Reads [region] of [source]. A second pass (grey, stronger contrast, dark letters on light) runs only when the first
     * one is unsure and time allows, and the better of the two is kept. [source] is not changed or recycled.
     */
    suspend fun read(source: Bitmap, region: PxBox): PanelReading = withContext(Dispatchers.Default) {
        val start = SystemClock.elapsedRealtime()
        val first = pass(source, region, enhanced = false)
        val spent = SystemClock.elapsedRealtime() - start
        if (ReadScore.isClean(first) || spent > SECOND_PASS_LIMIT_MS) return@withContext PanelReading(first, first, 1, spent)
        val second = pass(source, region, enhanced = true)
        val best = if (ReadScore.of(second) > ReadScore.of(first)) second else first
        PanelReading(best, first, 2, SystemClock.elapsedRealtime() - start)
    }

    private suspend fun pass(source: Bitmap, region: PxBox, enhanced: Boolean): List<CleanWord> {
        val scale = scaleFor(region, enhanced)
        val picture = prepare(source, region, scale, enhanced)
        try {
            val text = recognise(picture)
            val lines = text.textBlocks.sortedWith(compareBy({ it.boundingBox?.top ?: 0 }, { it.boundingBox?.left ?: 0 })).flatMap { it.lines }
            return cleaner.clean(TextRows.join(lines.map { line -> line.elements.map { RawWord(it.text, toFrame(it.boundingBox, region, scale)) } }))
        } finally { picture.recycle() }
    }

    private suspend fun recognise(picture: Bitmap): Text = suspendCoroutine { next ->
        // Deliberately not cancellable: the picture must stay alive until ML Kit lets go of it, so the caller waits for the result.
        recognizer.process(InputImage.fromBitmap(picture, 0))
            .addOnSuccessListener(Runnable::run) { next.resume(it) }
            .addOnFailureListener(Runnable::run) { next.resumeWithException(it) }
    }

    /** Small boxes are enlarged. The second pass uses another size on purpose, as that alone often fixes a misread letter. */
    private fun scaleFor(region: PxBox, enhanced: Boolean): Float {
        val base = if (minOf(region.width, region.height) < SMALL_SIDE) 2f else 1f
        val wanted = if (enhanced) base * 1.5f else base
        return minOf(wanted, MAX_SIDE / maxOf(region.width, region.height)).coerceAtLeast(0.5f)
    }

    private fun prepare(source: Bitmap, region: PxBox, scale: Float, enhanced: Boolean): Bitmap {
        val w = (region.width * scale).toInt() + 2 * PAD; val h = (region.height * scale).toInt() + 2 * PAD
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val edge = edgeColour(source, region)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG)
        val canvas = Canvas(out)
        if (enhanced) {
            // Grey times contrast, flipped when the background is dark, so letters end up dark on light either way.
            val c = if (luminance(edge) < 110) -1.6f else 1.6f
            val shift = 127f - 127f * c
            val r = 0.299f * c; val g = 0.587f * c; val b = 0.114f * c
            paint.colorFilter = ColorMatrixColorFilter(ColorMatrix(floatArrayOf(r, g, b, 0f, shift, r, g, b, 0f, shift, r, g, b, 0f, shift, 0f, 0f, 0f, 1f, 0f)))
        }
        // A margin in the background colour: letters touching the edge of the picture are often missed.
        paint.color = edge
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
        canvas.drawBitmap(source, Rect(region.left, region.top, region.right, region.bottom),
            RectF(PAD.toFloat(), PAD.toFloat(), (w - PAD).toFloat(), (h - PAD).toFloat()), paint)
        return out
    }

    /** The middle one (by brightness) of points around the border, so a corner of artwork does not decide it. */
    private fun edgeColour(b: Bitmap, r: PxBox): Int = (0..15).flatMap { i ->
        val x = r.left + (r.width - 1) * i / 15; val y = r.top + (r.height - 1) * i / 15
        listOf(b.getPixel(x, r.top), b.getPixel(x, r.bottom - 1), b.getPixel(r.left, y), b.getPixel(r.right - 1, y))
    }.sortedBy { luminance(it) }.let { it[it.size / 2] }

    private fun luminance(c: Int) = 0.299f * Color.red(c) + 0.587f * Color.green(c) + 0.114f * Color.blue(c)

    private fun toFrame(b: Rect?, region: PxBox, scale: Float): PxBox {
        if (b == null) return region
        fun x(v: Int) = region.left + ((v - PAD) / scale).toInt()
        fun y(v: Int) = region.top + ((v - PAD) / scale).toInt()
        return PxBox(x(b.left), y(b.top), x(b.right), y(b.bottom))
    }

    fun close() = recognizer.close()

    private companion object {
        const val PAD = 24
        const val SMALL_SIDE = 160
        const val MAX_SIDE = 2400f
        const val SECOND_PASS_LIMIT_MS = 600L
    }
}
