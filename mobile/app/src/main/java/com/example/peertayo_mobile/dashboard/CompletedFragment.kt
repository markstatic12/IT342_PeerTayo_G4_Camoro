package com.example.peertayo_mobile.dashboard

import android.view.View
import android.widget.LinearLayout
import androidx.core.view.isVisible
import com.example.peertayo_mobile.R
import com.example.peertayo_mobile.data.model.CompletedEvaluatee
import com.example.peertayo_mobile.data.model.CompletedForm
import com.example.peertayo_mobile.data.model.IDENTIFIED
import com.example.peertayo_mobile.databinding.FragmentCompletedBinding
import com.example.peertayo_mobile.databinding.ItemGivenPersonBinding
import com.example.peertayo_mobile.databinding.ItemPickerBinding
import com.example.peertayo_mobile.shared.*
import com.example.peertayo_mobile.ui.*

/** The ratings this person gave, to look back at. */
class CompletedFragment : PageFragment<CompletedData>(R.layout.fragment_completed) {
    override val viewModel: CompletedViewModel by activityVm()
    override val what = "your submitted forms"
    private lateinit var ui: FragmentCompletedBinding

    override fun bind(view: View) {
        ui = FragmentCompletedBinding.bind(view)
        ui.search.placeholder = "Find a form"
        ui.search.onChange { viewModel.data?.let(::showForms) }
    }

    override fun showContent(visible: Boolean) { ui.content.isVisible = visible; ui.sub.isVisible = visible }

    private fun scores(person: CompletedEvaluatee): Scores = person.criteria.orEmpty().associate { it.criteriaId to it.rating.toDouble() }

    override fun render(data: CompletedData) {
        val all = data.completed.forms.orEmpty()
        val archived = all.count { it.archived }
        val total = data.completed.totalSubmitted
        ui.sub.showText(if (total > 0) "You’ve submitted ${plural(total, "rating")}. Ratings can’t be changed once they’re in." else null)
        if (archived == 0) viewModel.showArchived = false
        ui.tabs.isVisible = archived > 0
        ui.tabs.show(listOf("Submitted ${all.size - archived}", "Archived $archived"), if (viewModel.showArchived) 1 else 0) {
            viewModel.showArchived = it == 1
            showForms(data)
            ui.given.fadeIn()
        }
        ui.search.isVisible = all.size > 3
        showForms(data)
    }

    private fun showForms(data: CompletedData) {
        val q = ui.search.query.lowercase()
        val shown = data.completed.forms.orEmpty().filter { it.archived == viewModel.showArchived && it.title.lowercase().contains(q) }
        val picked = shown.firstOrNull { it.evaluationId == viewModel.pickedId } ?: shown.firstOrNull()

        ui.pickerScroll.isVisible = shown.size > 1
        ui.guidePicker.removeAllViews()
        shown.forEach { form ->
            ItemPickerBinding.inflate(layoutInflater, ui.guidePicker, true).apply {
                title.text = form.title
                maker.text = madeBy(session.getUserId(), form.creatorId, form.creatorName)
                people.show(form.evaluatees.orEmpty().map { it.evaluateeName }, size = 25, ring = root.color(if (form == picked) R.color.accent else R.color.paper))
                root.isSelected = form == picked
                (root.layoutParams as LinearLayout.LayoutParams).marginEnd = root.dp(12)
                root.setOnClickListener {
                    val at = ui.pickerScroll.scrollX
                    viewModel.pickedId = form.evaluationId; viewModel.personId = null
                    showForms(data)
                    ui.pickerScroll.post { ui.pickerScroll.scrollTo(at, 0) }
                    ui.given.fadeIn()
                }
            }
        }
        ui.given.isVisible = picked != null
        picked?.let { showGiven(it, data) }

        ui.noMatch.isVisible = shown.isEmpty() && q.isNotEmpty()
        ui.noMatch.text = "No forms match “${ui.search.query}”."
        ui.guideEmpty.isVisible = shown.isEmpty() && q.isEmpty()
        if (ui.guideEmpty.isVisible) {
            if (viewModel.showArchived || data.completed.forms.orEmpty().isNotEmpty()) ui.guideEmpty.show("Everything is archived", "Open the other tab to see the rest.")
            else ui.guideEmpty.show("Nothing submitted yet", "After you rate a groupmate, you can look back at what you gave them here.", action = "See who I need to rate") { shell.show(Tab.RATE) }
        }
    }

    private fun showGiven(form: CompletedForm, data: CompletedData) {
        val people = form.evaluatees.orEmpty()
        ui.icon.form(form.evaluationId)
        ui.title.text = form.title
        ui.submittedOn.text = "Submitted ${formatDate(form.submittedAt)}, ${if (form.evaluationMode == IDENTIFIED) "with your name" else "without your name"}"

        val left = data.left[form.evaluationId] ?: 0
        ui.more.contentDescription = "Options for ${form.title}"
        ui.more.setOnClickListener {
            showMenu(ui.more, listOf(
                if (form.archived) MenuLine(R.drawable.ph_tray_arrow_up, "Restore") { viewModel.move(form) }
                else MenuLine(R.drawable.ph_archive, "Archive", wait = "Rate ${plural(left, "more person", "more people")} first".takeIf { left > 0 }) { viewModel.move(form) },
                MenuLine(R.drawable.ph_trash, "Delete my ratings", danger = true) { askToDelete(form, left) }
            ))
        }

        ui.guidePeople.removeAllViews()
        fun showPerson(person: CompletedEvaluatee) {
            people.forEachIndexed { i, p -> ui.guidePeople.getChildAt(i).isSelected = p == person }
            ui.chart.show(scores(person), digits = 0)
            ui.comment.text = person.comment?.ifBlank { null } ?: "You didn’t leave one."
        }
        people.forEach { p ->
            ItemGivenPersonBinding.inflate(layoutInflater, ui.guidePeople, true).apply {
                avatar.name = p.evaluateeName; name.text = p.evaluateeName; score.text = score(scores(p).values.toList().mean())
                root.setOnClickListener { viewModel.personId = p.assignmentId; showPerson(p) }
            }
        }
        (people.firstOrNull { it.assignmentId == viewModel.personId } ?: people.firstOrNull())?.let(::showPerson)
    }

    private fun askToDelete(form: CompletedForm, left: Int) = requireContext().confirm(
        "Delete your ratings for ${form.title}?",
        "This removes what you gave ${plural(form.evaluatees.orEmpty().size, "person", "people")}, and their averages will change." +
            (if (left > 0 || form.archived) "" else " To clear it from this page only, archive it instead.") + " Deleting can’t be undone.",
        "Delete ratings", danger = true
    ) { viewModel.delete(form) }
}
