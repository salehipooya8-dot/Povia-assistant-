package com.pouya.povia.services

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import android.view.View
import kotlin.math.min

/** Round green floating bubble with a "P" logo. */
class BubbleView(context: Context) : View(context) {

    var listening: Boolean = false
        set(value) {
            field = value
            invalidate()
        }

    private val density = resources.displayMetrics.density
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.5f * density
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF7CF5C8.toInt()
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }

    override fun onDraw(canvas: Canvas) {
        val cx = width / 2f
        val cy = height / 2f
        val r = min(width, height) / 2f - 4f * density
        fillPaint.shader = RadialGradient(
            cx, cy, r, intArrayOf(0xFF1C6B4C.toInt(), 0xFF082016.toInt()), null, Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, r, fillPaint)
        ringPaint.color = if (listening) 0xFFFFFFFF.toInt() else 0xFF7CF5C8.toInt()
        canvas.drawCircle(cx, cy, r, ringPaint)
        textPaint.textSize = r * 1.15f
        val y = cy - (textPaint.descent() + textPaint.ascent()) / 2f
        canvas.drawText("P", cx, y, textPaint)
    }
}
