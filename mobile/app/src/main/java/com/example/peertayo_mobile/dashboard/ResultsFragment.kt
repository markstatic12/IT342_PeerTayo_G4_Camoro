package com.example.peertayo_mobile.dashboard

import android.view.View
import android.widget.LinearLayout
import androidx.core.view.isVisible
import com.example.peertayo_mobile.R
import com.example.peertayo_mobile.data.model.FormResult
import com.example.peertayo_mobile.data.model.IDENTIFIED
import com.example.peertayo_mobile.data.model.MyResults
import com.example.peertayo_mobile.data.model.WaitingResult
import com.example.peertayo_mobile.databinding.FragmentResultsBinding
import com.example.peertayo_mobile.databinding.ItemChoiceBinding
import com.example.peertayo_mobile.evaluation.EvaluationResultsActivity
import com.example.peertayo_mobile.shared.*
import com.example.peertayo_mobile.ui.*

/** How this person was rated: all forms together, or one at a time. */
class ResultsFragment : PageFragment<MyResults>(R.layout.fragment_results) {
    override val viewModel: ResultsViewModel by activityVm()
    override val what = "your results"
    private lateinit var ui: FragmentResultsBinding

    override fun bind(view: View) { ui = FragmentResultsBinding.bind(view) }
    override fun showContent(visible: Boolean) { ui.content.isVisible = visible }

    override fun render(data: MyResults) {
        val forms = data.evaluations.orEmpty()
        val archived = forms.filter { it.archived }
        if (archived.isEmpty()) viewModel.showArchived = false
        val inArchive = viewModel.showArchived
        val listed = if (inArchive) archived else forms - archived.toSet()
        val picked = listed.firstOrNull { it.evaluationId == viewModel.pickedId } ?: listed.firstOrNull().takeIf { inArchive || listed.size == 1 }
        val hasResults = (data.totalResponses ?: 0) > 0

        showWaiting(data.waiting.orEmpty())

        ui.tabs.isVisible = hasResults && archived.isNotEmpty()
        ui.tabs.show(listOf("Current ${forms.size - archived.size}", "Archived ${archived.size}"), if (inArchive) 1 else 0) {
            viewModel.showArchived = it == 1
            viewModel.pickedId = null
            render(data)
            ui.result.fadeIn()
        }

        // A few forms are a row of cards. More than that, and it's the one in view plus a list to search.
        val many = listed.size > FEW
        ui.guideChoices.isVisible = hasResults && listed.size > 1 && !many
        ui.choices.removeAllViews()
        if (ui.guideChoices.isVisible) {
            if (!inArchive) choice(null, "All forms", data.totalResponses ?: 0, data.overallAverage, picked == null)
            listed.forEach { choice(it, it.title, it.responses, it.overallAverage, it == picked) }
        }
        ui.browse.isVisible = hasResults && many
        ui.browseIcon.show(R.drawable.ph_list_magnifying, 0)
        ui.browseTitle.text = "See all ${listed.size} forms"
        ui.browse.setOnClickListener { FormBrowser(requireContext(), listed, session.getUserId(), allowAll = !inArchive) { pick(it?.evaluationId) }.show() }

        ui.result.isVisible = hasResults && listed.isNotEmpty()
        if (picked != null) {
            val named = picked.evaluationMode == IDENTIFIED
            ui.result.show(picked.title, madeBy(session.getUserId(), picked.createdById, picked.createdByName), picked.overallAverage, picked.responses, picked.criteriaAverages.toScores(),
                picked.comments.orEmpty().filter { !it.comment.isNullOrBlank() }.map { c -> Said(c.comment!!, c.evaluatorName.takeIf { named }, c.submittedAt.takeIf { named }) },
                action = if (picked.archived) "Restore" else "Archive") { viewModel.move(picked) }
        } else if (ui.result.isVisible) {
            ui.result.show("All forms together", plural(listed.size, "form"), data.overallAverage, data.totalResponses ?: 0, data.questionAverages.toScores(), data.comments.orEmpty().filter { it.isNotBlank() }.map { Said(it) })
        }

        ui.guideEmpty.isVisible = false
        if (!hasResults && data.waiting.isNullOrEmpty()) ui.guideEmpty.show("No ratings yet", "After your groupmates rate you, your averages show up here once the results are released.")
        else if (hasResults && listed.isEmpty()) ui.guideEmpty.show("All your results are archived", "Open the other tab to see the rest.")
    }

    private fun pick(id: Long?) {
        viewModel.pickedId = id
        viewModel.data?.let(::render)
        ui.result.fadeIn()
    }

    private fun choice(form: FormResult?, title: String, ratings: Int, average: Double?, on: Boolean) {
        ItemChoiceBinding.inflate(layoutInflater, ui.choices, true).apply {
            if (form == null) icon.show(R.drawable.ph_chart_bar_fill, root.color(R.color.accent), root.color(R.color.paper)) else icon.form(form.evaluationId)
            this.title.text = title; note.text = plural(ratings, "rating"); score.text = score(average)
            root.isSelected = on
            (root.layoutParams as LinearLayout.LayoutParams).marginEnd = root.dp(12)
            root.setOnClickListener { pick(form?.evaluationId) }
        }
    }

    /** Forms with ratings about this person that nobody has released. Whoever made one is the one everyone is waiting for. */
    private fun showWaiting(forms: List<WaitingResult>) {
        fun notOut(list: List<WaitingResult>, many: String) = if (list.size == 1) "${list[0].title} isn’t out yet" else "${list.size} $many aren’t out yet"
        val (mine, others) = forms.partition { it.createdById == session.getUserId() }
        ui.guideRelease.isVisible = forms.isNotEmpty()
        ui.mine.isVisible = false; ui.others.isVisible = false
        if (mine.isNotEmpty()) ui.mine.show(NoticeView.Kind.BLUE, notOut(mine, "of your forms"),
            "You made ${if (mine.size == 1) "this form" else "them"}, so you decide when everyone sees the results.", "See and release") {
            if (mine.size == 1) EvaluationResultsActivity.start(requireContext(), mine[0].evaluationId) else shell.show(Tab.FORMS)
        }
        if (others.isNotEmpty()) ui.others.show(NoticeView.Kind.BLUE, notOut(others, "forms"), "Your groupmates have rated you. We’ll notify you when the results are released.")
    }

    private companion object { const val FEW = 3 }
}
