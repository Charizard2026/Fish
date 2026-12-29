package com.luis.asciifish

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.View
import kotlin.math.sin
import kotlin.math.cos

class AquariumView(context: Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = android.graphics.Typeface.MONOSPACE; textSize = 25f }
    private var frame = 0
    private var running = false
    private var hunger = 0
    private var cleanliness = 100
    private val handler = android.os.Handler(android.os.Looper.getMainLooper())
    private val tick = object : Runnable {
        override fun run() {
            if (!running) return
            frame++
            if (frame % 900 == 0) hunger = (hunger + 1).coerceAtMost(10)
            if (frame % 1400 == 0) cleanliness = (cleanliness - 1).coerceAtLeast(0)
            invalidate()
            handler.postDelayed(this, 45)
        }
    }
    fun start() { if (!running) { running = true; handler.post(tick) } }
    fun stop() { running = false; handler.removeCallbacks(tick) }
    fun feed() { hunger = (hunger - 3).coerceAtLeast(0) }
    fun play() { frame += 30 }
    fun clean() { cleanliness = 100 }
    fun status() = "Hambre: $hunger/10 · Limpieza: $cleanliness%"
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(Color.rgb(23, 27, 56))
        val cw = paint.measureText("M")
        val line = paint.textSize * 1.25f
        val bottom = height * 0.91f
        paint.color = Color.rgb(45, 224, 207)
        val xs = listOf(0.13f, 0.79f, 0.91f)
        val hs = listOf(4, 6, 3)
        for (i in xs.indices) for (j in 0 until hs[i]) {
            val sway = (sin(frame * 0.035 + i + j * 0.55) * cw * 0.55f).toFloat()
            val y = bottom - (hs[i] - j) * line * 0.72f
            val glyph = if ((j + i) % 2 == 0) "(" else ")"
            canvas.drawText(glyph, width * xs[i] + sway, y, paint)
        }
        val phase = frame * 0.018f
        val cx = (width * 0.5f + sin(phase) * width * 0.29f).toFloat()
        val cy = (height * 0.49f + sin(phase * 0.63f) * height * 0.11f).toFloat()
        val direction = if (cos(phase) >= 0) 1 else -1
        val chars = if (direction > 0) listOf(">", "(", "(", "(", "o", ">") else listOf("<", ")", ")", ")", "o", "<")
        paint.color = Color.rgb(111, 239, 238); paint.textSize = 31f
        val fw = paint.measureText("M")
        for (i in chars.indices) {
            val bend = (sin(phase * 2.2f - i * 0.72f) * 13f).toFloat()
            val x = cx + (i - 2.5f) * fw * direction
            canvas.drawText(chars[i], x, cy + bend, paint)
        }
        paint.textSize = 18f; paint.color = Color.rgb(92, 161, 210)
        for (i in 0..4) {
            val bx = (width * (0.25f + i * 0.12f) + sin(frame * 0.04f + i) * 8).toFloat()
            val by = (bottom - ((frame * 1.7f + i * 83) % (height * 0.48f))).toFloat()
            canvas.drawText("o", bx, by, paint)
        }
    }
}
