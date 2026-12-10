package com.example.buildtrack

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.View
import kotlin.math.max

/** Small original chart illustration; its orange bars represent actual project completion data. */
class ProgressSparkView(context: Context, attrs: android.util.AttributeSet? = null) : View(context, attrs) {
    private var points: List<Int> = emptyList()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    fun setValues(values: List<Int>) { points = values.takeLast(9).map { it.coerceIn(0, 100) }; invalidate() }
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat(); val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val left = PremiumUi.dp(context, 14).toFloat()
        val top = PremiumUi.dp(context, 12).toFloat()
        val bottom = h - PremiumUi.dp(context, 14)
        val usable = bottom - top
        paint.color = Color.rgb(244, 240, 235); paint.strokeWidth = 1.1f
        for (j in 1..3) { val yy = top + usable * (j / 4f); canvas.drawLine(left, yy, w - left, yy, paint) }
        val samples = if (points.isEmpty()) listOf(12, 24, 30, 20, 36, 42, 29, 32, 38) else points
        val slot = (w - left * 2f) / max(samples.size, 1)
        val barW = slot * 0.52f
        for (i in samples.indices) {
            val x = left + slot * i + (slot - barW) / 2
            val sample = samples[i].toFloat().coerceIn(0f, 100f)
            val bh = usable * (0.17f + sample / 100f * 0.79f)
            paint.color = if (points.isEmpty()) Color.rgb(254, 209, 152) else
                if (i == samples.lastIndex) Color.rgb(253, 104, 7) else Color.rgb(255, 177, 74)
            paint.style = Paint.Style.FILL
            canvas.drawRoundRect(x, bottom - bh, x + barW, bottom, barW / 2f, barW / 2f, paint)
        }
    }
}
