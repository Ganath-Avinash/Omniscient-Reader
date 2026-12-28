package com.omniscientreader.widget

import android.content.Context
import android.content.res.Configuration
import android.graphics.*
import androidx.compose.ui.graphics.toArgb
import com.omniscientreader.data.Character

/**
 * Draws the guide's portrait for a widget: the same art as the app, in a thick manga-panel frame.
 * Widgets cannot play animation, so the mood is a still picture: a calm face with a check and sparkles when the goal is
 * met, a slightly faded one with a sweat drop and "!" when the streak is at risk.
 * Guides bought in the shop (Haein, Doyun) use portraits that are still fan art awaiting replacement, so on a widget
 * they get a plain monogram until the final art exists.
 */
object WidgetArt {
    private const val GREEN = 0xFF2EC27E.toInt()
    private const val ALERT = 0xFFFF5A36.toInt()
    private const val SWEAT = 0xFF8FD0FF.toInt()
    private const val GOLD = 0xFFFFC23D.toInt()

    fun isDark(context: Context) =
        context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES

    fun portrait(context: Context, guide: Character, mood: Mood, px: Int): Bitmap {
        val bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val cv = Canvas(bmp)
        val stroke = px * 0.045f
        val rect = RectF(stroke / 2, stroke / 2, px - stroke / 2, px - stroke / 2)
        val corner = px * 0.16f
        val ink = if (isDark(context)) 0xFFF5EFE8.toInt() else 0xFF1A1A1A.toInt()

        cv.save()
        cv.clipPath(Path().apply { addRoundRect(rect, corner, corner, Path.Direction.CW) })
        val art = if (guide.price == 0) guide.artRes?.let { decode(context, it, px) } else null
        if (art != null) {
            val paint = Paint(Paint.FILTER_BITMAP_FLAG)
            if (mood == Mood.WORRIED) paint.colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0.55f) })
            val side = minOf(art.width, art.height)
            val left = ((art.width - side) * guide.focusX).toInt()
            val top = ((art.height - side) * 0.12f).toInt()
            cv.drawBitmap(art, Rect(left, top, left + side, top + side), Rect(0, 0, px, px), paint)
        } else {
            cv.drawColor(guide.bg.toArgb())
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE; textAlign = Paint.Align.CENTER; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); textSize = px * 0.5f
            }
            cv.drawText(guide.name.first().uppercase(), px / 2f, px / 2f - (p.ascent() + p.descent()) / 2f, p)
        }
        cv.restore()
        cv.drawRoundRect(rect, corner, corner, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = stroke; color = ink })

        when (mood) {
            Mood.RELAXED -> { drawBadge(cv, px, GREEN, ink) { c, cx, cy, r -> check(c, cx, cy, r, ink) }; sparkle(cv, px * 0.80f, px * 0.18f, px * 0.11f, ink); sparkle(cv, px * 0.64f, px * 0.10f, px * 0.06f, ink) }
            Mood.WORRIED -> { drawBadge(cv, px, ALERT, ink) { c, cx, cy, r -> bang(c, cx, cy, r) }; sweatDrop(cv, px * 0.82f, px * 0.24f, px * 0.075f, ink) }
            Mood.STEADY -> Unit
        }
        return bmp
    }

    private fun decode(context: Context, res: Int, target: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(context.resources, res, bounds)
        var sample = 1
        while (minOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= target) sample *= 2
        return BitmapFactory.decodeResource(context.resources, res, BitmapFactory.Options().apply { inSampleSize = sample })
    }

    private fun drawBadge(cv: Canvas, px: Int, fill: Int, ink: Int, glyph: (Canvas, Float, Float, Float) -> Unit) {
        val r = px * 0.2f
        val cx = px - r * 0.95f
        val cy = px - r * 0.95f
        cv.drawCircle(cx, cy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fill })
        cv.drawCircle(cx, cy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = px * 0.04f; color = ink })
        glyph(cv, cx, cy, r)
    }

    private fun check(cv: Canvas, cx: Float, cy: Float, r: Float, ink: Int) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = r * 0.28f; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND; color = 0xFF1A1A1A.toInt() }
        cv.drawPath(Path().apply { moveTo(cx - r * 0.45f, cy + r * 0.02f); lineTo(cx - r * 0.1f, cy + r * 0.38f); lineTo(cx + r * 0.5f, cy - r * 0.34f) }, p)
    }

    private fun bang(cv: Canvas, cx: Float, cy: Float, r: Float) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF1A1A1A.toInt(); style = Paint.Style.STROKE; strokeWidth = r * 0.3f; strokeCap = Paint.Cap.ROUND }
        cv.drawLine(cx, cy - r * 0.5f, cx, cy + r * 0.1f, p)
        cv.drawCircle(cx, cy + r * 0.45f, r * 0.12f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF1A1A1A.toInt() })
    }

    /** A four-point star, the manga "sparkle". */
    private fun sparkle(cv: Canvas, cx: Float, cy: Float, r: Float, ink: Int) {
        val path = Path().apply {
            moveTo(cx, cy - r); quadTo(cx + r * 0.15f, cy - r * 0.15f, cx + r, cy); quadTo(cx + r * 0.15f, cy + r * 0.15f, cx, cy + r)
            quadTo(cx - r * 0.15f, cy + r * 0.15f, cx - r, cy); quadTo(cx - r * 0.15f, cy - r * 0.15f, cx, cy - r); close()
        }
        cv.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = GOLD })
        cv.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = r * 0.18f; color = ink; strokeJoin = Paint.Join.ROUND })
    }

    private fun sweatDrop(cv: Canvas, cx: Float, cy: Float, r: Float, ink: Int) {
        val path = Path().apply { moveTo(cx, cy - r * 1.6f); quadTo(cx + r * 1.2f, cy, cx, cy + r); quadTo(cx - r * 1.2f, cy, cx, cy - r * 1.6f); close() }
        cv.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = SWEAT })
        cv.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = r * 0.35f; color = ink; strokeJoin = Paint.Join.ROUND })
    }
}
