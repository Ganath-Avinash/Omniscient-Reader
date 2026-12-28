package com.omniscientreader.reader

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View

private const val DARK = 0xFF1A1A1A.toInt()

/** The floating bubble: an accent circle with a hard shadow and a magnifying glass. Drawn by hand to match the manga look. */
class BubbleView(context: Context) : View(context) {
    var accent: Int = Color.RED
        set(v) { field = v; invalidate() }
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onDraw(c: Canvas) {
        val d = resources.displayMetrics.density
        val r = (width - 6 * d) / 2
        val cx = r + 1.5f * d; val cy = r + 1.5f * d
        p.style = Paint.Style.FILL
        p.color = DARK; c.drawCircle(cx + 3 * d, cy + 3 * d, r, p)
        p.color = accent; c.drawCircle(cx, cy, r, p)
        p.style = Paint.Style.STROKE; p.color = DARK; p.strokeCap = Paint.Cap.ROUND
        p.strokeWidth = 2 * d; c.drawCircle(cx, cy, r, p)
        p.strokeWidth = 3 * d
        val g = r * 0.34f
        c.drawCircle(cx - g * .3f, cy - g * .3f, g, p)
        c.drawLine(cx + g * .45f, cy + g * .45f, cx + g * 1.35f, cy + g * 1.35f, p)
    }
}

/** The frozen screen, dimmed, with a clear window where the reader is dragging. */
@SuppressLint("ViewConstructor")
class SelectionView(
    context: Context,
    private val frame: Bitmap,
    private val accent: Int,
    private val onTap: (x: Int, y: Int) -> Unit,
    private val onTooSmall: () -> Unit,
    private val onSelected: (PxBox) -> Unit,
) : View(context) {
    private val d = resources.displayMetrics.density
    private val dim = Paint().apply { color = 0x80000000.toInt() }
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 3 * d; color = accent }
    private val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = 3 * d; color = DARK; pathEffect = DashPathEffect(floatArrayOf(8 * d, 8 * d), 0f)
    }
    private val where = IntArray(2)
    private val window = RectF()
    private var x0 = 0f; private var y0 = 0f; private var x1 = 0f; private var y1 = 0f
    private var dragging = false
    private var locked = false

    override fun onDraw(c: Canvas) {
        if (frame.isRecycled) return
        getLocationOnScreen(where)
        c.drawBitmap(frame, -where[0].toFloat(), -where[1].toFloat(), null)
        val w = width.toFloat(); val h = height.toFloat()
        if (!dragging && !locked) { c.drawRect(0f, 0f, w, h, dim); return }
        val r = window.apply { set(minOf(x0, x1), minOf(y0, y1), maxOf(x0, x1), maxOf(y0, y1)) }
        c.drawRect(0f, 0f, w, r.top, dim)
        c.drawRect(0f, r.bottom, w, h, dim)
        c.drawRect(0f, r.top, r.left, r.bottom, dim)
        c.drawRect(r.right, r.top, w, r.bottom, dim)
        c.drawRect(r, line); c.drawRect(r, edge)
    }

    @SuppressLint("ClickableViewAccessibility")     // a drag has no click equivalent
    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (locked) return true
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> { x0 = e.x; y0 = e.y; x1 = e.x; y1 = e.y; dragging = true }
            MotionEvent.ACTION_MOVE -> { x1 = e.x; y1 = e.y }
            MotionEvent.ACTION_CANCEL -> dragging = false
            MotionEvent.ACTION_UP -> {
                x1 = e.x; y1 = e.y; dragging = false
                val box = CropMath.fromDrag(x0, y0, x1, y1)
                getLocationOnScreen(where)
                val crop = if (CropMath.isTooSmall(box, (16 * d).toInt())) null
                    else CropMath.toFrame(box, where[0], where[1], frame.width, frame.height)
                when {
                    crop != null -> { locked = true; onSelected(crop) }
                    // A touch that hardly moved is a tap on one word, not a failed drag.
                    box.width < 16 * d && box.height < 16 * d -> { locked = true; onTap(e.x.toInt() + where[0], e.y.toInt() + where[1]) }
                    else -> onTooSmall()
                }
            }
        }
        invalidate()
        return true
    }

    /** Shows the clear window around [box], given in frame pixels. */
    fun mark(box: PxBox) {
        getLocationOnScreen(where)
        x0 = (box.left - where[0]).toFloat(); x1 = (box.right - where[0]).toFloat()
        y0 = (box.top - where[1]).toFloat(); y1 = (box.bottom - where[1]).toFloat()
        locked = true
        invalidate()
    }

    fun again() { locked = false; dragging = false; invalidate() }
}
