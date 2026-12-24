package com.pouya.povia.services

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SweepGradient
import android.graphics.Typeface
import android.view.View
import android.view.animation.LinearInterpolator
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sin

/** Modern floating orb: soft glow, rotating ring, breathing animation; equalizer bars while listening. */
class BubbleView(context: Context) : View(context) {

    var listening: Boolean = false
        set(value) {
            field = value
            invalidate()
        }

    private val density = resources.displayMetrics.density
    private var phase = 0f
    private val glow = Paint(Paint.ANTI_ALIAS_FLAG)
    private val orb = Paint(Paint.ANTI_ALIAS_FLAG)
    private val shine = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.2f * density
        strokeCap = Paint.Cap.ROUND
    }
    private val bar = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFE6FFF4.toInt() }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFE6FFF4.toInt()
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }
    private val rect = RectF()

    private val animator = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 2400
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener {
            phase = it.animatedValue as Float
            invalidate()
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        animator.start()
    }

    override fun onDetachedFromWindow() {
        animator.cancel()
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        val cx = width / 2f
        val cy = height / 2f
        val r = min(width, height) / 2f - 7f * density
        val breathe = 1f + 0.05f * sin(phase * 2 * PI).toFloat()
        val glowAlpha = if (listening) 0x88 else 0x44

        glow.shader = RadialGradient(
            cx, cy, r * 1.45f,
            intArrayOf((glowAlpha shl 24) or 0x7CF5C8, 0x007CF5C8), null, Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, r * 1.45f * breathe, glow)

        orb.shader = LinearGradient(
            cx - r, cy - r, cx + r, cy + r,
            intArrayOf(0xFF3DDBA4.toInt(), 0xFF0E5A41.toInt(), 0xFF052016.toInt()),
            floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, r * (if (listening) breathe else 1f), orb)

        shine.shader = RadialGradient(
            cx - r * 0.35f, cy - r * 0.4f, r * 0.8f,
            intArrayOf(0x66FFFFFF, 0x00FFFFFF), null, Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, r, shine)

        canvas.save()
        canvas.rotate(phase * 360f, cx, cy)
        ring.shader = SweepGradient(
            cx, cy,
            intArrayOf(0x007CF5C8, 0xFF7CF5C8.toInt(), 0x007CF5C8, 0x007CF5C8), floatArrayOf(0f, 0.25f, 0.5f, 1f)
        )
        canvas.drawCircle(cx, cy, r, ring)
        canvas.restore()

        if (listening) {
            val bw = r * 0.16f
            for (i in -2..2) {
                val h = r * (0.22f + 0.42f * abs(sin((phase * 2 * PI + i * 0.9).toFloat())))
                rect.set(cx + i * bw * 1.7f - bw / 2, cy - h / 2, cx + i * bw * 1.7f + bw / 2, cy + h / 2)
                canvas.drawRoundRect(rect, bw / 2, bw / 2, bar)
            }
        } else {
            text.textSize = r * 1.1f
            canvas.drawText("P", cx, cy - (text.descent() + text.ascent()) / 2f, text)
        }
    }
}
