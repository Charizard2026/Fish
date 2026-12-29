package com.luis.asciifish

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import android.view.View
import kotlin.math.cos
import kotlin.math.sin

class AquariumView(context: Context) : View(context) {
    private data class Fish(
        val phase: Float,
        val speed: Float,
        val depth: Float,
        val size: Float,
        val color: Int
    )

    private var frame = 0
    private var running = false
    private var hunger = 2
    private var cleanliness = 100
    private var playBoost = 0
    private val density = resources.displayMetrics.density
    private val handler = android.os.Handler(android.os.Looper.getMainLooper())
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val fish = mutableListOf(
        Fish(0f, 0.016f, 0.49f, 1f, Color.rgb(143, 247, 239))
    )
    private val fishColors = intArrayOf(
        Color.rgb(143, 247, 239),
        Color.rgb(255, 190, 112),
        Color.rgb(174, 166, 255),
        Color.rgb(255, 145, 180),
        Color.rgb(151, 231, 167),
        Color.rgb(255, 225, 139),
        Color.rgb(124, 201, 255),
        Color.rgb(235, 180, 255)
    )

    private val tick = object : Runnable {
        override fun run() {
            if (!running) return
            frame++
            if (frame % 1100 == 0) hunger = (hunger + 1).coerceAtMost(10)
            if (frame % 1600 == 0) cleanliness = (cleanliness - 1).coerceAtLeast(0)
            if (playBoost > 0) playBoost--
            invalidate()
            handler.postDelayed(this, 40)
        }
    }

    fun start() { if (!running) { running = true; handler.post(tick) } }
    fun stop() { running = false; handler.removeCallbacks(tick) }
    fun feed() { hunger = (hunger - 3).coerceAtLeast(0) }
    fun play() { playBoost = 180; frame += 18 }
    fun clean() { cleanliness = 100 }

    fun addFish(): Boolean {
        if (fish.size >= 8) return false
        val index = fish.size
        fish.add(
            Fish(
                phase = index * 1.71f + 0.8f,
                speed = 0.012f + index * 0.0015f,
                depth = 0.34f + (index % 4) * 0.105f,
                size = 0.78f + (index % 3) * 0.09f,
                color = fishColors[index % fishColors.size]
            )
        )
        invalidate()
        return true
    }

    fun status() = "Peces  ${fish.size} / 8\nHambre  $hunger / 10\nAgua  $cleanliness%\n\nTu pequeño acuario está " +
        if (cleanliness > 60) "en calma." else "pidiendo una limpieza."

    private fun dp(v: Float) = v * density

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        paint.shader = LinearGradient(0f, 0f, w, h,
            intArrayOf(Color.rgb(8, 15, 31), Color.rgb(13, 30, 55), Color.rgb(8, 20, 39)),
            null, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = RadialGradient(w * 0.5f, h * 0.48f, w * 0.7f,
            intArrayOf(Color.argb(28, 49, 194, 210), Color.TRANSPARENT),
            null, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null

        paint.color = Color.argb(9, 110, 226, 232)
        for (i in 0..3) {
            val x = w * (0.12f + i * 0.27f)
            val sway = sin(frame * 0.006f + i) * dp(18f)
            val path = android.graphics.Path().apply {
                moveTo(x + sway, 0f)
                lineTo(x + dp(34f) + sway, 0f)
                lineTo(x + dp(92f) + sway, h * 0.78f)
                lineTo(x + dp(48f) + sway, h * 0.78f)
                close()
            }
            canvas.drawPath(path, paint)
        }

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create("monospace", Typeface.NORMAL)
            textSize = dp(25f)
            color = Color.rgb(51, 218, 210)
            setShadowLayer(dp(9f), 0f, 0f, Color.argb(110, 31, 220, 218))
        }
        val cw = textPaint.measureText("M")
        val line = textPaint.textSize * 1.18f
        val bottom = h * 0.91f

        val plantXs = floatArrayOf(0.10f, 0.22f, 0.80f, 0.92f)
        val plantHeights = intArrayOf(5, 3, 6, 4)
        for (i in plantXs.indices) {
            for (j in 0 until plantHeights[i]) {
                val sway = (sin(frame * 0.025f + i * 1.3f + j * 0.48f) * cw * 0.42f).toFloat()
                val y = bottom - (plantHeights[i] - j) * line * 0.72f
                textPaint.textSize = dp(24f)
                textPaint.color = Color.rgb(43, 190 + j * 5, 174 + j * 5)
                canvas.drawText(if ((j + i) % 2 == 0) "(" else ")", w * plantXs[i] + sway, y, textPaint)
            }
        }

        textPaint.textSize = dp(17f)
        textPaint.color = Color.argb(145, 111, 205, 224)
        textPaint.clearShadowLayer()
        for (i in 0..8) {
            val bx = w * (0.17f + i * 0.083f) + sin(frame * 0.018f + i * 1.7f) * dp(9f)
            val travel = (frame * (0.72f + (i % 3) * 0.13f) + i * 91f) % (h * 0.64f)
            canvas.drawText(if (i % 3 == 0) "o" else "·", bx, bottom - travel, textPaint)
        }

        // Every fish swims on its own path and keeps its own colour.
        for (swimmer in fish) {
            val phase = frame * swimmer.speed + swimmer.phase +
                if (playBoost > 0) sin(frame * 0.12f + swimmer.phase) * 0.45f else 0f
            val cx = w * (0.5f + sin(phase) * 0.29f)
            val cy = h * swimmer.depth + sin(phase * 0.61f) * h * 0.055f
            drawFish(canvas, textPaint, cx, cy, if (cos(phase) >= 0f) 1f else -1f,
                swimmer.size, swimmer.color)
        }

        paint.shader = LinearGradient(0f, bottom, 0f, h,
            Color.TRANSPARENT, Color.argb(35, 57, 191, 194), Shader.TileMode.CLAMP)
        canvas.drawRect(0f, bottom, w, h, paint)
        paint.shader = null
    }

    private fun drawFish(
        canvas: Canvas,
        textPaint: Paint,
        cx: Float,
        cy: Float,
        direction: Float,
        size: Float,
        color: Int
    ) {
        val chars = if (direction > 0f) arrayOf(">", "(", "(", "(", "o", ">")
                    else arrayOf("<", ")", ")", ")", "o", "<")
        textPaint.textSize = dp(32f) * size
        textPaint.color = color
        textPaint.setShadowLayer(dp(13f), 0f, 0f, Color.argb(125, Color.red(color), Color.green(color), Color.blue(color)))
        val fishWidth = textPaint.measureText("M")
        for (i in chars.indices) {
            val bend = sin(frame * 0.033f - i * 0.68f + cx * 0.002f) * dp(12f) * size
            val x = cx + (i - 2.5f) * fishWidth * direction
            canvas.drawText(chars[i], x, cy + bend, textPaint)
        }
    }
}
