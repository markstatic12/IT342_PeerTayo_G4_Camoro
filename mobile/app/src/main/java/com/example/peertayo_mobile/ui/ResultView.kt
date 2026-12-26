package com.example.peertayo_mobile.ui

import android.content.Context
import android.util.AttributeSet
import android.widget.LinearLayout
import com.example.peertayo_mobile.databinding.ViewResultBinding
import com.example.peertayo_mobile.shared.Scores
import com.example.peertayo_mobile.shared.highLow
import com.example.peertayo_mobile.shared.plural
import com.example.peertayo_mobile.shared.score

/** One set of results: the average, the ten criteria, and the comments. */
class ResultView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : LinearLayout(context, attrs) {
    private val ui: ViewResultBinding

    init {
        orientation = VERTICAL
        clipChildren = false
        ui = ViewResultBinding.inflate(inflater, this)
    }

    fun show(title: String, by: String?, average: Double?, count: Int, scores: Scores, comments: List<Said>, action: String? = null, onAction: () -> Unit = {}) {
        ui.resultTitle.text = title
        ui.resultBy.showText(by)
        ui.resultScore.text = score(average, 2)
        ui.resultDots.show(average, onBlue = true)
        ui.resultFrom.text = "out of 5, from ${plural(count, "rating")}"
        ui.resultNote.showText(highLow(scores))
        ui.resultAction.showText(action)
        ui.resultAction.setOnClickListener { onAction() }
        ui.resultChart.show(scores)
        ui.resultList.showComments(comments)
    }
}
