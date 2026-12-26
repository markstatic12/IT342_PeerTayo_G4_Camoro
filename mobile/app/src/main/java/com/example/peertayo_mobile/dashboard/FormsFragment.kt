package com.example.peertayo_mobile.dashboard

import android.view.View
import android.widget.LinearLayout
import androidx.core.view.isVisible
import com.example.peertayo_mobile.R
import com.example.peertayo_mobile.data.model.CreatedEvaluation
import com.example.peertayo_mobile.databinding.FragmentFormsBinding
import com.example.peertayo_mobile.databinding.ItemFormBinding
import com.example.peertayo_mobile.databinding.ItemViewBinding
import com.example.peertayo_mobile.evaluation.CreateEvaluationActivity
import com.example.peertayo_mobile.evaluation.EvaluationResultsActivity
import com.example.peertayo_mobile.evaluation.FormActions
import com.example.peertayo_mobile.shared.*
import com.example.peertayo_mobile.ui.*

class FormsViewModel : LoadViewModel<List<CreatedEvaluation>>() {
    /** Null shows every form that isn't archived. */
    var view: FormKey? = null
    override suspend fun fetch() = repository.listCreated().getOrThrow()
}

/** The forms this person sent out. */
class FormsFragment : PageFragment<List<CreatedEvaluation>>(R.layout.fragment_forms) {
    override val viewModel: FormsViewModel by activityVm()
    override val what = "your forms"
    private lateinit var ui: FragmentFormsBinding
    private val actions by lazy { FormActions(requireActivity(), viewModel) }

    override fun bind(view: View) {
        ui = FragmentFormsBinding.bind(view)
        ui.create.setOnClickListener { requireContext().open<CreateEvaluationActivity>() }
        ui.search.placeholder = "Find a form"
        ui.search.onChange { viewModel.data?.let(::showForms) }
        VIEWS.forEach { (key, label, icon) ->
            ItemViewBinding.inflate(layoutInflater, ui.views, true).apply {
                this.icon.setImageResource(icon); this.label.text = label
                root.setOnClickListener { viewModel.view = key; viewModel.data?.let(::showForms); ui.list.fadeIn() }
            }
        }
    }

    override fun showContent(visible: Boolean) { ui.content.isVisible = visible }

    override fun render(data: List<CreatedEvaluation>) {
        ui.guideViews.isVisible = data.isNotEmpty()
        ui.search.isVisible = data.size > 6
        showForms(data)
    }

    private fun showForms(data: List<CreatedEvaluation>) {
        val forms = data.map { it to it.formStatus }
        fun inView(key: FormKey?) = forms.filter { (_, s) -> if (key == null) s.key != FormKey.ARCHIVED else s.key == key }
        VIEWS.forEachIndexed { i, (key, label, _) ->
            ItemViewBinding.bind(ui.views.getChildAt(i)).apply {
                val on = key == viewModel.view
                count.text = "${inView(key).size}"
                root.isSelected = on
                root.contentDescription = "$label, ${count.text}"
                icon.setColorFilter(root.color(if (on) R.color.paper else R.color.accent))
            }
        }
        val q = ui.search.query.lowercase()
        val shown = inView(viewModel.view).filter { (f, _) -> f.title.lowercase().contains(q) }
        ui.list.isVisible = shown.isNotEmpty()
        ui.list.fill(shown, first = 10) { (form, status), parent -> row(parent, form, status, last = form == shown.last().first) }
        ui.guideEmpty.isVisible = shown.isEmpty()
        when {
            shown.isNotEmpty() -> Unit
            data.isEmpty() -> ui.guideEmpty.show("Send your first form", "Add the group, set a deadline, and the averages fill in here as people submit.", action = "New form") { requireContext().open<CreateEvaluationActivity>() }
            q.isNotEmpty() -> ui.guideEmpty.show("No forms match that", "Try part of the title.")
            else -> ui.guideEmpty.show("No forms here", "Forms move between these tabs as they open, close or get archived.")
        }
    }

    private fun row(parent: LinearLayout, form: CreatedEvaluation, status: FormStatus, last: Boolean) = ItemFormBinding.inflate(layoutInflater, parent, false).apply {
        title.text = form.title
        due.text = dueText(form.deadline)
        tag.setTag(status.label, status.tone)
        progress.show(form.progress.done, form.progress.total)
        if (!last) root.foreground = Underline(root.context)
        root.setOnClickListener { EvaluationResultsActivity.start(root.context, form.id) }
        more.contentDescription = "Options for ${form.title}"
        more.setOnClickListener {
            val live = status.key == FormKey.OPEN || status.key == FormKey.ATTENTION
            val left = form.ratingsLeft
            showMenu(more, listOfNotNull(
                MenuLine(R.drawable.ph_paper_plane_tilt, "Release results") { actions.release(form) }.takeIf { form.isUnreleased },
                MenuLine(R.drawable.ph_sliders, "Edit") { CreateEvaluationActivity.edit(root.context, form.id) }.takeIf { live && !status.stalled },
                MenuLine(R.drawable.ph_calendar_plus, "Extend deadline") { actions.extend(form) }.takeIf { live },
                MenuLine(R.drawable.ph_lock_simple, "Close for good") { actions.close(form) }.takeIf { status.stalled },
                MenuLine(R.drawable.ph_archive, "Archive", wait = "${plural(left, "rating")} still to come".takeIf { left > 0 }) { actions.archive(form) }.takeIf { status.key != FormKey.ARCHIVED },
                MenuLine(R.drawable.ph_trash, "Delete", danger = true) { actions.delete(form) }
            ))
        }
    }.root

    private companion object {
        val VIEWS = listOf(
            Triple(null, "All", R.drawable.ph_clipboard_text_fill), Triple(FormKey.OPEN, "Open", R.drawable.ph_lock_open),
            Triple(FormKey.ATTENTION, "Needs a look", R.drawable.ph_warning_circle), Triple(FormKey.CLOSED, "Closed", R.drawable.ph_lock_simple_fill),
            Triple(FormKey.ARCHIVED, "Archived", R.drawable.ph_archive_fill)
        )
    }
}
