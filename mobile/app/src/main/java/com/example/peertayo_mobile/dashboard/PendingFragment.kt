package com.example.peertayo_mobile.dashboard

import android.view.View
import android.widget.LinearLayout
import androidx.core.view.isVisible
import com.example.peertayo_mobile.R
import com.example.peertayo_mobile.data.local.DraftStore
import com.example.peertayo_mobile.databinding.FragmentPendingBinding
import com.example.peertayo_mobile.databinding.ItemGroupHeadBinding
import com.example.peertayo_mobile.databinding.ItemPersonBinding
import com.example.peertayo_mobile.databinding.ItemTodoBinding
import com.example.peertayo_mobile.evaluation.EvaluateFormActivity
import com.example.peertayo_mobile.shared.*
import com.example.peertayo_mobile.ui.*

/** Everyone still to be rated, form by form, most urgent first. */
class PendingFragment : PageFragment<PendingData>(R.layout.fragment_pending) {
    override val viewModel: PendingViewModel by activityVm()
    override val what = "your forms"
    private lateinit var ui: FragmentPendingBinding

    override fun bind(view: View) {
        ui = FragmentPendingBinding.bind(view)
        viewModel.query = ""
        ui.search.placeholder = "Find a form or groupmate"
        ui.search.onChange { viewModel.query = it; viewModel.data?.let(::showForms) }
    }

    override fun onResume() {
        super.onResume()
        viewModel.data?.let(::showForms) // someone may have been started since
    }

    override fun showContent(visible: Boolean) { ui.content.isVisible = visible; ui.sub.isVisible = visible }

    private fun started(person: PersonToRate) = drafts.has(DraftStore.rating(person.assignmentId))
    private fun rate(form: FormToRate, person: PersonToRate) = EvaluateFormActivity.start(requireContext(), form.id, person.assignmentId)

    override fun render(data: PendingData) {
        val left = data.todo.filter { !isPast(it.deadline) }.sumOf { it.people.size }
        ui.sub.text = if (left > 0) "${plural(left, "rating")} left to give" else "Nobody left to rate"

        if (data.archived.isEmpty()) viewModel.showArchived = false
        ui.tabs.isVisible = data.archived.isNotEmpty()
        ui.tabs.show(listOf("To rate ${data.todo.size}", "Archived ${data.archived.size}"), if (viewModel.showArchived) 1 else 0) {
            viewModel.showArchived = it == 1
            ui.search.clear()
            render(data)
            ui.groups.fadeIn()
        }
        ui.search.isVisible = (if (viewModel.showArchived) data.archived else data.todo).size > 4
        showForms(data)
    }

    private fun showForms(data: PendingData) {
        val archived = viewModel.showArchived
        val q = viewModel.query.lowercase()
        val all = if (archived) data.archived else data.todo
        val forms = all.filter { f -> (listOf(f.title, f.creatorName.orEmpty()) + f.people.map { it.name }).any { it.lowercase().contains(q) } }

        showNext(data.todo.firstOrNull { !isPast(it.deadline) }.takeIf { !archived && q.isEmpty() && all.size > 1 })

        val groups = if (archived) listOf(UrgencyGroup("", forms)).filter { forms.isNotEmpty() } else byUrgency(forms)
        ui.groups.removeAllViews()
        groups.forEachIndexed { i, group ->
            if (groups.size > 1) ui.groups.addView(ItemGroupHeadBinding.inflate(layoutInflater, ui.groups, false).apply {
                title.text = group.title; count.text = plural(group.forms.size, "form")
                if (i > 0) root.setPadding(0, root.dp(26), 0, root.dp(11))
            }.root)
            val list = LinearLayout(requireContext()).apply { orientation = LinearLayout.VERTICAL; clipChildren = false }
            ui.groups.addView(list, LinearLayout.LayoutParams(MATCH, WRAP))
            list.fill(group.forms, first = 4, step = 6, gap = 14) { form, parent -> formCard(parent, form, data.rated[form.id] ?: 0) }
        }

        ui.noMatch.isVisible = forms.isEmpty() && all.isNotEmpty()
        ui.noMatch.text = "Nothing matches “${viewModel.query}”."
        ui.guideEmpty.isVisible = all.isEmpty()
        if (all.isEmpty()) ui.guideEmpty.show("You’re all caught up", "When someone sends your group a form, the people you need to rate will be listed here.",
            done = true, action = "See my results", primary = false) { shell.show(Tab.RESULTS) }
    }

    /** Answers "who first?": the form due soonest, and on it whoever was already started. */
    private fun showNext(form: FormToRate?) {
        ui.guideNext.isVisible = form != null
        form ?: return
        val person = form.people.firstOrNull(::started) ?: form.people.first()
        ui.nextAvatar.name = person.name
        ui.nextLead.text = if (started(person)) "Pick up where you left off" else "Rate next"
        ui.nextName.text = person.name
        ui.nextForm.text = "${form.title}. ${dueText(form.deadline)}."
        ui.nextGo.text = if (started(person)) "Continue" else "Start rating"
        ui.nextGo.setOnClickListener { rate(form, person) }
    }

    private fun formCard(parent: LinearLayout, form: FormToRate, rated: Int) = ItemTodoBinding.inflate(layoutInflater, parent, false).apply {
        val closed = isPast(form.deadline)
        val soon = isDueSoon(form.deadline)
        icon.form(form.id)
        title.text = form.title
        tag.isVisible = form.deadline != null && !closed
        if (tag.isVisible) tag.setTag(countdown(form.deadline), if (daysLeft(form.deadline) <= 1) Tone.RED else if (soon) Tone.YELLOW else Tone.PLAIN)
        due.setDue(dueText(form.deadline), soon)
        maker.text = madeBy(session.getUserId(), form.creatorId, form.creatorName)
        progress.show(rated, rated + form.people.size)
        eye.setImageResource(if (form.identified) R.drawable.ph_eye else R.drawable.ph_eye_slash)
        names.text = if (form.identified) "Your name shows" else "Your name is hidden"

        more.contentDescription = "Options for ${form.title}"
        more.setOnClickListener {
            showMenu(more, listOf(
                if (form.archived) MenuLine(R.drawable.ph_tray_arrow_up, "Move back to To rate") { viewModel.move(form) }
                else MenuLine(R.drawable.ph_archive, "Archive", wait = "Rate everyone first".takeIf { !closed }) { viewModel.move(form) }
            ))
        }
        people.fill(form.people, first = 5) { person, list ->
            ItemPersonBinding.inflate(layoutInflater, list, false).apply {
                root.id = R.id.guidePerson
                avatar.name = person.name; name.text = person.name
                go.text = if (closed) "Not rated" else if (started(person)) "Continue" else "Rate"
                if (closed) { go.background = null; go.setTextColor(list.color(R.color.ink_3)); root.background = null }
                else root.setOnClickListener { rate(form, person) }
            }.root
        }
    }.root
}
