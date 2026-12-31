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
        var x: Float,
        var y: Float,
        var vx: Float,
        var phase: Float,
        var size: Float,
        var targetSize: Float,
        val color: Int,
        var facing: Int = 1,
        var turning: Float = 0f,
        var transferMode: Int = 0
    )

    private data class Food(var x: Float, var y: Float, val symbol: String, val speed: Float)

    private var frame = 0
    private var running = false
    private var hunger = 2
    private var cleanliness = 100
    private val density = resources.displayMetrics.density
    private val handler = android.os.Handler(android.os.Looper.getMainLooper())
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val food = mutableListOf<Food>()
    private val fish = mutableListOf(
        Fish(0.28f, 0.49f, 0.0025f, 0f, 1f, 1f, Color.rgb(143, 247, 239), 1)
    )
    private val fishColors = intArrayOf(
        Color.rgb(143, 247, 239), Color.rgb(255, 190, 112),
        Color.rgb(174, 166, 255), Color.rgb(255, 145, 180),
        Color.rgb(151, 231, 167), Color.rgb(255, 225, 139),
        Color.rgb(124, 201, 255), Color.rgb(235, 180, 255)
    )
    private val foodSymbols = arrayOf("*", "+", "o", ".", "°", "✦")

    private val tick = object : Runnable {
        override fun run() {
            if (!running) return
            frame++
            if (frame % 1100 == 0) hunger = (hunger + 1).coerceAtMost(10)
            if (frame % 1600 == 0) cleanliness = (cleanliness - 1).coerceAtLeast(0)
            updateFish()
            updateFood()
            invalidate()
            handler.postDelayed(this, 32)
        }
    }

    fun start() { if (!running) { running = true; handler.post(tick) } }
    fun stop() { running = false; handler.removeCallbacks(tick) }

    fun feed() {
        hunger = (hunger - 3).coerceAtLeast(0)
        val count = 18
        repeat(count) { i ->
            food.add(Food(
                x = 0.12f + (i % 6) * 0.15f,
                y = -0.04f - (i / 6) * 0.06f,
                symbol = foodSymbols[i % foodSymbols.size],
                speed = 0.0025f + (i % 4) * 0.0007f
            ))
        }
        fish.forEach { it.targetSize = (it.targetSize + 0.24f).coerceAtMost(2.15f) }
    }

    fun clean() { cleanliness = 100 }

    fun addFish(): Boolean {
        if (fish.size >= 8) return false
        val index = fish.size
        fish.add(Fish(
            x = 0.18f + (index % 4) * 0.19f,
            y = 0.34f + (index % 3) * 0.12f,
            vx = if (index % 2 == 0) 0.0022f else -0.0022f,
            phase = index * 1.71f + 0.8f,
            size = 0.82f,
            targetSize = 0.82f,
            color = fishColors[index % fishColors.size],
            facing = if (index % 2 == 0) 1 else -1
        ))
        invalidate()
        return true
    }

    // A transfer is a one-way migration. The sender removes the fish after it swims off-screen.
    fun exportFish(): String? {
        val swimmer = fish.firstOrNull { it.transferMode == 0 } ?: return null
        return "FISH1,${swimmer.color},${swimmer.size},${swimmer.targetSize}"
    }

    fun beginOutgoingTransfer(): Boolean {
        val swimmer = fish.firstOrNull { it.transferMode == 0 } ?: return false
        swimmer.transferMode = 1
        swimmer.vx = 0.018f
        swimmer.facing = 1
        invalidate()
        return true
    }

    fun importFish(code: String): Boolean {
        if (fish.size >= 8) return false
        return try {
            val parts = code.trim().split(",")
            if (parts.size != 4 || parts[0] != "FISH1") return false
            val color = parts[1].toInt()
            val size = parts[2].toFloat().coerceIn(0.65f, 1.8f)
            val target = parts[3].toFloat().coerceIn(0.65f, 1.8f)
            val index = fish.size
            fish.add(Fish(
                x = -0.18f,
                y = 0.42f,
                vx = 0.018f,
                phase = index * 1.71f + 0.8f,
                size = size,
                targetSize = target,
                color = color,
                facing = 1,
                transferMode = 2
            ))
            invalidate()
            true
        } catch (_: Exception) {
            false
        }
    }

    fun status() = "Peces  ${fish.size} / 8\nHambre  $hunger / 10\nAgua  $cleanliness%\n\nTu pequeño acuario está " +
        if (cleanliness > 60) "en calma." else "pidiendo una limpieza."

    private fun updateFish() {
        val iterator = fish.iterator()
        while (iterator.hasNext()) {
            val swimmer = iterator.next()
            swimmer.phase += 0.035f
            if (swimmer.transferMode != 0) {
                swimmer.x += swimmer.vx
                if (swimmer.transferMode == 1 && swimmer.x > 1.22f) {
                    iterator.remove()
                    continue
                }
                if (swimmer.transferMode == 2 && swimmer.x >= 0.28f) {
                    swimmer.transferMode = 0
                    swimmer.vx = 0.0022f
                }
                continue
            }
            swimmer.size += (swimmer.targetSize - swimmer.size) * 0.012f
            if (swimmer.size > 1.75f) {
                // A very full fish briefly squishes, shows its @ eye, then returns to normal.
                swimmer.targetSize = 1f
            }
            if (swimmer.turning > 0f) {
                swimmer.turning = (swimmer.turning - 0.12f).coerceAtLeast(0f)
            }
            swimmer.x += swimmer.vx
            if (swimmer.x > 0.84f || swimmer.x < 0.16f) {
                swimmer.vx = -swimmer.vx
                swimmer.facing = if (swimmer.vx >= 0f) 1 else -1
                swimmer.turning = 1f
            }
        }
    }

    private fun updateFood() {
        val iterator = food.iterator()
        while (iterator.hasNext()) {
            val item = iterator.next()
            item.y += item.speed
            if (item.y > 0.78f) iterator.remove()
        }
    }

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

        // Food falls from the top after tapping Feed.
        textPaint.textSize = dp(22f)
        food.forEach { item ->
            textPaint.color = Color.rgb(255, 218, 128)
            canvas.drawText(item.symbol, w * item.x, h * item.y, textPaint)
        }

        fish.forEach { swimmer ->
            val bob = sin(swimmer.phase) * h * 0.025f
            val cx = w * swimmer.x
            val cy = h * swimmer.y + bob
            drawFish(canvas, textPaint, cx, cy, swimmer.facing, swimmer.size, swimmer.color, swimmer.turning)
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
        direction: Int,
        size: Float,
        color: Int,
        turning: Float
    ) {
        // Seven-character fish: tail, tail edge, three flexible body segments,
        // eye and mouth. The left-facing version is a true horizontal mirror.
        val chars = if (direction > 0) {
            arrayOf(">", "<", "(", "(", "(", "o", ">")
        } else {
            arrayOf("<", "o", ")", ")", ")", ">", "<")
        }
        val squish = if (size > 1.65f) 0.68f else 1f
        val turnScale = if (turning > 0f) (1f - turning * 0.85f).coerceAtLeast(0.12f) else 1f
        val fishSize = dp(32f) * size
        textPaint.textSize = fishSize
        textPaint.color = color
        textPaint.setShadowLayer(dp(13f), 0f, 0f,
            Color.argb(125, Color.red(color), Color.green(color), Color.blue(color)))
        val charWidth = textPaint.measureText("M")
        canvas.save()
        canvas.translate(cx, cy)
        canvas.scale(turnScale, squish)
        for (i in chars.indices) {
            val bend = sin(frame * 0.033f - i * 0.68f + cx * 0.002f) * dp(12f) * size
            val char = if (i == 4 && size > 1.65f) "@" else chars[i]
            val x = (i - 3f) * charWidth
            canvas.drawText(char, x, bend, textPaint)
        }
        canvas.restore()
    }
}
