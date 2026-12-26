package com.example.peertayo_mobile.evaluation

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.isVisible
import com.example.peertayo_mobile.R
import com.example.peertayo_mobile.ui.*

/** The steps of a new form, joined by a line that fills in as each one is done. Pressing one goes back to it. */
class StepsView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : LinearLayout(context, attrs) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeWidth = dp(3).toFloat(); strokeCap = Paint.Cap.ROUND }
    private var done = listOf<Boolean>()
    var onPick: (Int) -> Unit = {}

    init {
        setWillNotDraw(false)
        listOf("About", "The group", "Names", "Check, send").forEachIndexed { i, name ->
            val dot = FrameLayout(context).apply {
                addView(text(context, R.style.Text_Strong, "${i + 1}"), FrameLayout.LayoutParams(WRAP, WRAP, Gravity.CENTER))
                addView(ImageView(context).apply { setImageResource(R.drawable.ph_check); setColorFilter(color(R.color.ink)) }, FrameLayout.LayoutParams(dp(18), dp(18), Gravity.CENTER))
            }
            addView(LinearLayout(context).apply {
                orientation = VERTICAL; gravity = Gravity.CENTER_HORIZONTAL; setPadding(0, dp(2), 0, dp(4))
                addView(dot, LayoutParams(dp(DOT), dp(DOT)))
                addView(text(context, R.style.Text_Strong, name).apply { setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 13.5f); gravity = Gravity.CENTER; setPadding(0, dp(5), 0, 0) }, LayoutParams(WRAP, WRAP))
                setOnClickListener { onPick(i + 1) }
            }, LayoutParams(0, WRAP, 1f))
        }
    }

    fun show(current: Int, done: List<Boolean>) {
        this.done = done
        done.forEachIndexed { i, ok ->
            val step = getChildAt(i) as LinearLayout
            val dot = step.getChildAt(0) as FrameLayout
            val here = i + 1 == current
            val tick = ok && !here
            dot.background = rounded(if (here) color(R.color.paper) else if (ok) color(R.color.yellow) else 0xFF3A74F4.toInt(), dp(DOT / 2f).toFloat())
            (dot.getChildAt(0) as TextView).apply { isVisible = !tick; setTextColor(color(if (here) R.color.accent_dark else R.color.paper)) }
            dot.getChildAt(1).isVisible = tick
            (step.getChildAt(1) as TextView).setTextColor(color(if (here || ok) R.color.paper else R.color.on_blue_2))
            step.contentDescription = "Step ${i + 1}, ${(step.getChildAt(1) as TextView).text}${if (ok) ", done" else ""}"
            step.isSelected = here
        }
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val y = dp(2 + DOT / 2f).toFloat()
        val gap = dp(DOT / 2f + 6)
        for (i in 0 until childCount - 1) {
            fun middle(v: View) = v.left + v.width / 2f
            paint.color = color(if (done.getOrElse(i) { false }) R.color.yellow else R.color.on_blue_line)
            canvas.drawLine(middle(getChildAt(i)) + gap, y, middle(getChildAt(i + 1)) - gap, y, paint)
        }
    }

    private companion object { const val DOT = 36 }
}
