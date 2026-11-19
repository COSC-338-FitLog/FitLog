package com.example.fitlog

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max

/** Line chart with labeled axes, hollow points and a shaded area, revealed over 250 ms on new data. */
class LineChartView(context: Context, attrs: AttributeSet?) : View(context, attrs) {
    private val density = resources.displayMetrics.density
    private val accent = ContextCompat.getColor(context, R.color.fitlog_accent)
    private val surface = ContextCompat.getColor(context, R.color.fitlog_surface)
    private val fill = ContextCompat.getColor(context, R.color.fitlog_chart_fill)
    private val grid = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.fitlog_border); strokeWidth = density
    }
    private val label = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.fitlog_muted)
        textSize = resources.displayMetrics.scaledDensity * 13
    }
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accent; style = Paint.Style.STROKE; strokeWidth = 2.5f * density
        strokeJoin = Paint.Join.ROUND; strokeCap = Paint.Cap.ROUND
    }
    private val area = Paint(Paint.ANTI_ALIAS_FLAG)
    private val dot = Paint(Paint.ANTI_ALIAS_FLAG)

    private var labels = emptyList<String>()
    private var values = emptyList<Float>()
    private var reveal = 1f

    fun setData(labels: List<String>, values: List<Float>, key: String) {
        this.labels = labels
        this.values = values
        if (shownKeys.add(key)) {
            ValueAnimator.ofFloat(0f, 1f).apply {
                duration = Ui.METER_MS
                addUpdateListener { reveal = it.animatedValue as Float; invalidate() }
            }.start()
        } else {
            reveal = 1f
        }
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        if (values.isEmpty()) return
        val step = max(5f, ceil((values.max() - values.min()) / 4f / 5f) * 5f)
        val low = floor(values.min() / step) * step - if (values.size == 1) step * 2 else 0f
        val high = low + step * 4
        val left = label.measureText(Ui.number(high.toDouble())) + 12 * density
        val right = width - 12 * density
        val top = label.textSize / 2
        val bottom = height - label.textSize - 12 * density
        fun y(v: Float) = bottom - (v - low) / (high - low) * (bottom - top)
        for (i in 0..4) {
            val v = low + step * i
            canvas.drawLine(left, y(v), width.toFloat(), y(v), grid)
            canvas.drawText(Ui.number(v.toDouble()), 0f, y(v) + label.textSize / 3, label)
        }
        canvas.drawLine(left, top, left, bottom, grid)
        val inset = 16 * density
        val xs = values.indices.map {
            if (values.size == 1) (left + right) / 2
            else left + inset + it * (right - left - 2 * inset) / (values.size - 1)
        }
        labels.forEachIndexed { i, text ->
            val w = label.measureText(text)
            val x = (xs[i] - w / 2).coerceIn(left, width - w)
            canvas.drawText(text, x, height.toFloat() - 4 * density, label)
        }
        canvas.save()
        canvas.clipRect(0f, 0f, left + (width - left) * reveal, height.toFloat())
        val path = Path().apply { xs.forEachIndexed { i, x -> if (i == 0) moveTo(x, y(values[i])) else lineTo(x, y(values[i])) } }
        val shade = Path(path).apply { lineTo(xs.last(), bottom); lineTo(xs.first(), bottom); close() }
        area.shader = LinearGradient(0f, top, 0f, bottom, fill, fill and 0x00FFFFFF, Shader.TileMode.CLAMP)
        canvas.drawPath(shade, area)
        canvas.drawPath(path, line)
        xs.forEachIndexed { i, x ->
            dot.style = Paint.Style.FILL; dot.color = surface
            canvas.drawCircle(x, y(values[i]), 5 * density, dot)
            canvas.drawCircle(x, y(values[i]), 5 * density, line)
        }
        canvas.restore()
    }

    private companion object {
        val shownKeys = mutableSetOf<String>()
    }
}
