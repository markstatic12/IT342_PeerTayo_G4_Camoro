package com.example.peertayo_mobile.ui

import android.animation.ArgbEvaluator
import android.content.Context
import android.content.res.ColorStateList
import android.util.AttributeSet
import android.view.Gravity
import android.view.View
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import com.example.peertayo_mobile.R
import com.example.peertayo_mobile.shared.CRITERIA
import com.example.peertayo_mobile.shared.LOW_SCORE
import com.example.peertayo_mobile.shared.Scores
import com.example.peertayo_mobile.shared.hasScore
import com.example.peertayo_mobile.shared.score

class RecordRow(val name: String, val overall: Double?, val scores: Scores, val ratings: String? = null, val open: (() -> Unit)? = null)

/** Class-record style grid: one line per person, one column per criterion. Names stay put while the marks scroll sideways. */
class RecordTable @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : LinearLayout(context, attrs) {
    private val names = LinearLayout(context).apply { orientation = VERTICAL }
    private val marks = LinearLayout(context).apply { orientation = VERTICAL }

    init {
        addView(names, LayoutParams(dp(132), WRAP))
        addView(HorizontalScrollView(context).apply { isHorizontalScrollBarEnabled = false; addView(marks) }, LayoutParams(0, WRAP, 1f))
    }

    fun show(rows: List<RecordRow>, digits: Int = 1, nameHead: String = "Name") {
        names.removeAllViews(); marks.removeAllViews()
        val ratings = rows.any { it.ratings != null }

        names.addView(head(nameHead, Gravity.START), LayoutParams(MATCH, dp(HEAD)))
        marks.addView(LinearLayout(context).apply {
            gravity = Gravity.BOTTOM
            addView(head("Average"), LayoutParams(dp(68), dp(HEAD)))
            CRITERIA.forEach { c ->
                addView(LinearLayout(context).apply {
                    orientation = VERTICAL; gravity = Gravity.CENTER_HORIZONTAL or Gravity.BOTTOM; setPadding(0, 0, 0, dp(9)); contentDescription = c.name
                    addView(ImageView(context).apply { setImageResource(c.icon); imageTintList = ColorStateList.valueOf(color(R.color.accent)) }, LayoutParams(dp(22), dp(22)))
                    addView(text(context, R.style.Text_Sub, c.tick).apply { textSize = 13f; gravity = Gravity.CENTER; maxLines = 2; setLines(2); setPadding(0, dp(4), 0, 0) }, LayoutParams(MATCH, WRAP))
                }, LayoutParams(dp(66), dp(HEAD)))
            }
            if (ratings) addView(head("Ratings in"), LayoutParams(dp(82), dp(HEAD)))
        })

        rows.forEach { r ->
            names.addView(line()); marks.addView(line())
            names.addView(text(context, R.style.Text_Strong, r.name).apply {
                gravity = Gravity.CENTER_VERTICAL; maxLines = 2; textSize = 15.5f; setPadding(0, 0, dp(8), 0)
                r.open?.let { go -> setTextColor(color(R.color.accent_dark)); setBackgroundResource(R.drawable.row); setOnClickListener { go() } }
            }, LayoutParams(MATCH, dp(ROW)))
            marks.addView(LinearLayout(context).apply {
                gravity = Gravity.CENTER_VERTICAL
                val low = hasScore(r.overall) && r.overall!! < LOW_SCORE
                addView(text(context, R.style.Text_H2, if (hasScore(r.overall)) score(r.overall, 2) else "None").apply {
                    gravity = Gravity.CENTER; textSize = 17f; setTextColor(color(if (low) R.color.red else if (hasScore(r.overall)) R.color.ink else R.color.ink_3))
                }, LayoutParams(dp(68), WRAP))
                CRITERIA.forEach { c -> addView(mark(r.scores[c.id], digits), LayoutParams(dp(60), dp(38)).apply { marginStart = dp(3); marginEnd = dp(3) }) }
                if (ratings) addView(text(context, R.style.Text_Sub, r.ratings).apply { gravity = Gravity.CENTER; textSize = 15f }, LayoutParams(dp(82), WRAP))
                r.open?.let { go -> setOnClickListener { go() } }
            }, LayoutParams(WRAP, dp(ROW)))
        }
    }

    private fun head(label: String, align: Int = Gravity.CENTER_HORIZONTAL) =
        text(context, R.style.Text_Sub, label).apply { textSize = 13.5f; typeface = context.semibold(); gravity = align or Gravity.BOTTOM; setPadding(0, 0, 0, dp(9)) }

    private fun line() = View(context).apply { setBackgroundColor(color(R.color.line_strong)); layoutParams = LayoutParams(MATCH, maxOf(1, dp(0.75f))) }

    /** A tint that deepens towards 5, so high and low stand out before you read the numbers. */
    private fun mark(value: Double?, digits: Int) = text(context, R.style.Text_Strong, if (hasScore(value)) score(value, digits) else "").apply {
        gravity = Gravity.CENTER
        if (!hasScore(value)) return@apply
        val low = value!! < LOW_SCORE
        val depth = ((value - LOW_SCORE) / 2).coerceIn(0.0, 1.0).toFloat()
        background = rounded(if (low) 0xFFFFD9D2.toInt() else ArgbEvaluator().evaluate(depth, 0xFFEDF3FD.toInt(), 0xFFA4C5FF.toInt()) as Int, dp(10).toFloat())
        if (low) setTextColor(0xFFA3220F.toInt())
    }

    private companion object { const val HEAD = 82; const val ROW = 54 }
}
