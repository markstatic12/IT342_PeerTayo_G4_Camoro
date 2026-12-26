package com.example.peertayo_mobile.evaluation

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import androidx.activity.addCallback
import androidx.core.view.isVisible
import com.example.peertayo_mobile.R
import com.example.peertayo_mobile.dashboard.DashboardActivity
import com.example.peertayo_mobile.dashboard.Tab
import com.example.peertayo_mobile.data.local.DraftStore
import com.example.peertayo_mobile.data.model.ANONYMOUS
import com.example.peertayo_mobile.data.model.IDENTIFIED
import com.example.peertayo_mobile.data.model.ParticipantsResponse
import com.example.peertayo_mobile.data.model.UserResponse
import com.example.peertayo_mobile.databinding.*
import com.example.peertayo_mobile.guide.Guide
import com.example.peertayo_mobile.shared.*
import com.example.peertayo_mobile.ui.*
import kotlinx.coroutines.launch
import androidx.lifecycle.lifecycleScope
import com.example.peertayo_mobile.data.repository.EvaluationRepository

/** A new form in four short steps, or changes to one that was sent. */
class CreateEvaluationActivity : ScreenActivity() {
    private lateinit var ui: ContentMakerBinding
    private lateinit var steps: StepsView
    private val viewModel: CreateEvaluationViewModel by vm()
    private val drafts by lazy { DraftStore(this) }
    private val editId by lazy { intent.getLongExtra(FORM, 0).takeIf { it != 0L } }
    private val editing get() = editId != null
    override val guideId get() = if (intent.getLongExtra(FORM, 0) != 0L) "edit-form" else "new-form"
    private val draftKey get() = editId?.let { "form:$it" } ?: DraftStore.NEW_FORM

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        frame.heading.text = if (editing) "Edit form" else "New form"
        ui = ContentMakerBinding.inflate(layoutInflater).also { content(it.root) }
        steps = StepsView(this).apply { id = R.id.guideSteps; setPadding(dp(6), 0, dp(6), dp(10)); isVisible = !editing; onPick = ::goTo }
        frame.bar.addView(steps)
        frame.guideButtons.isVisible = true

        ui.title.onChange { change { copy(title = it) } }
        ui.description.onChange { change { copy(description = it) } }
        ui.deadline.onPick = { change { copy(deadline = toIso(it)) } }
        ui.hide.setOnClickListener { change { copy(evaluationMode = ANONYMOUS) } }
        ui.show.setOnClickListener { change { copy(evaluationMode = IDENTIFIED) } }
        ui.names.head(R.drawable.ph_eye_fill, 4, "Names", if (editing) "You can’t change this after sending." else "You can’t change this after you send.")
        ui.group.head(R.drawable.ph_users_three, 3, "The group", if (editing) null else "Everyone rates everyone else unless you untick them. Nobody rates themselves.")
        ui.picker.isVisible = !editing
        ui.locked.isVisible = editing
        ui.search.placeholder = "Name or email"
        ui.search.onChange(viewModel::search)

        val kept = drafts.read(draftKey, FormDraft::class.java)
        if (savedInstanceState == null || viewModel.form == FormDraft()) {
            if (kept != null) showKept()
            editId?.let { viewModel.load(it, kept) } ?: kept?.let(viewModel::set)
        }
        viewModel.loading.observe(this) { state ->
            frame.holder.isVisible = state is Load.Ready
            frame.guideButtons.isVisible = state is Load.Ready
            when (state) {
                Load.Waiting -> frame.waiting.loading(8)
                is Load.Failed -> frame.waiting.failed("this form", state.why) { viewModel.load(editId!!, kept) }
                is Load.Ready -> { frame.waiting.hide(); showLocked(state.data) }
            }
        }
        viewModel.draft.observe(this) { showDraft(it) }
        viewModel.search.observe(this, ::showFound)
        viewModel.saving.observe(this) { showButtons() }
        viewModel.saved.observe(this) { outcome ->
            outcome ?: return@observe
            viewModel.saved.value = null
            if (outcome.failed) { ui.problem.show(NoticeView.Kind.RED, null, outcome.message); frame.scroll.smoothScrollTo(0, 0) }
            else { drafts.clear(draftKey); leave(outcome.message) }
        }
        onBackPressedDispatcher.addCallback(this) { if (!editing && viewModel.step > 1) goTo(viewModel.step - 1) else finish() }
        showStep()
        if (!editing) lifecycleScope.launch { EvaluationRepository().listCreated().onSuccess { Guide.offer(this@CreateEvaluationActivity, "new-form", it.isEmpty()) } }
    }

    private fun leave(message: String? = null) {
        message?.let(Later::say)
        if (!editing) startActivity(DashboardActivity.intent(this, Tab.FORMS))
        finish()
    }

    private fun showKept() = ui.kept.show(NoticeView.Kind.YELLOW, null, "We kept what you had typed earlier.", "Start over", primary = false) {
        drafts.clear(draftKey)
        ui.kept.isVisible = false
        viewModel.startOver()
        clearErrors()
        showStep()
    }

    private fun change(edit: FormDraft.() -> FormDraft) = keep(viewModel.form.edit())
    private fun keep(next: FormDraft) {
        if (next == viewModel.form) return
        viewModel.set(next)
        drafts.write(draftKey, next)
    }

    private fun showDraft(form: FormDraft) {
        ui.title.value = form.title
        ui.description.value = form.description
        ui.deadline.value = parseDate(form.deadline)
        ui.hideDot.isChecked = form.evaluationMode == ANONYMOUS
        ui.showDot.isChecked = form.evaluationMode == IDENTIFIED
        if (!editing) { showMembers(form); showAnswers(form); showSteps() }
    }

    // ── Steps ────────────────────────────────────────────────────────

    private fun goTo(target: Int) {
        currentFocus?.hideKeyboard()
        val before = viewModel.step
        val problems = viewModel.goTo(target)
        if (viewModel.step != before) { showStep(); ui.guidePanel.fadeIn(); frame.scroll.scrollTo(0, 0) }
        showErrors(problems)
    }

    private fun showStep() {
        val step = viewModel.step
        listOf(ui.about, ui.group, ui.names, ui.check).forEachIndexed { i, panel ->
            panel.isVisible = if (editing) panel != ui.check else step == i + 1
            if (editing && i > 0) (panel.layoutParams as LinearLayout.LayoutParams).topMargin = dp(16)
        }
        if (editing) listOf(ui.hide, ui.show).forEach { it.isEnabled = false; it.alpha = 0.7f }
        ui.problem.isVisible = false
        showSteps(); showButtons()
    }

    private fun showSteps() = steps.show(viewModel.step, (1..4).map { it < viewModel.reached && viewModel.isValidStep(it) })

    private fun showButtons() {
        val busy = viewModel.saving.value == true
        val last = viewModel.step == LAST
        frame.footerLeft.text = if (!editing && viewModel.step > 1) "Back" else "Discard"
        frame.footerLeft.setOnClickListener {
            if (!editing && viewModel.step > 1) goTo(viewModel.step - 1) else { drafts.clear(draftKey); finish() }
        }
        frame.footerRight.setBusy(busy, when {
            editing -> if (busy) "Saving" else "Save changes"
            last -> if (busy) "Sending" else "Send form"
            else -> "Next"
        })
        frame.footerRight.setOnClickListener {
            currentFocus?.hideKeyboard()
            if (!editing && !last) return@setOnClickListener goTo(viewModel.step + 1)
            val problems = viewModel.problems()
            when {
                problems.isEmpty() -> { ui.problem.isVisible = false; viewModel.save() }
                editing -> showErrors(problems)
                else -> goTo(LAST)
            }
        }
    }

    private fun clearErrors() { ui.title.say(null); ui.description.say(null); ui.deadline.say(null); sayPeople(null) }

    private fun showErrors(problems: Map<FormField, String>) {
        ui.title.say(problems[FormField.TITLE])
        ui.description.say(problems[FormField.DESCRIPTION])
        ui.deadline.say(problems[FormField.DEADLINE])
        sayPeople(problems[FormField.PEOPLE])
        val first: View = when (problems.keys.firstOrNull()) { FormField.TITLE -> ui.title; FormField.DESCRIPTION -> ui.description; FormField.DEADLINE -> ui.deadline; else -> return }
        frame.scroll.post { frame.scroll.smoothScrollTo(0, ui.guidePanel.top + ui.about.top + first.top) }
    }

    // ── The group ────────────────────────────────────────────────────

    private fun sayPeople(error: String?) {
        ui.peopleNote.text = error ?: "They need a PeerTayo account. Search by name or email."
        ui.peopleNote.setTextColor(color(if (error != null) R.color.red else R.color.ink_3))
    }

    private fun showFound(search: Search) {
        ui.found.isVisible = search != Search.Off
        ui.found.removeAllViews()
        fun note(words: String) = ui.found.addView(text(this, R.style.Text_Sub, words).apply { setPadding(dp(10), dp(10), dp(10), dp(10)) })
        if (search == Search.Looking) note("Searching")
        if (search !is Search.Found) return
        val added = viewModel.form.people.map { it.id }.toSet()
        val free = search.users.filter { it.id !in added }.take(8)
        ui.found.fill(free) { user, parent -> found(parent, user) }
        if (free.isEmpty()) note(search.problem ?: if (search.users.isNotEmpty()) "Everyone who matches is already on the list." else "Nobody matches “${search.query}”. Check the spelling or ask them to sign up.")
    }

    private fun found(parent: LinearLayout, user: UserResponse) = ItemFoundBinding.inflate(layoutInflater, parent, false).apply {
        avatar.name = user.fullName; name.text = user.fullName; email.text = user.email
        root.setOnClickListener {
            viewModel.addPerson(user)
            drafts.write(draftKey, viewModel.form)
            sayPeople(null)
            ui.search.clear()
        }
    }.root

    private fun showMembers(form: FormDraft) {
        ui.membersHead.isVisible = form.people.isNotEmpty()
        ui.membersCount.text = plural(form.people.size, "person", "people")
        ui.members.fill(form.people) { person, parent ->
            ItemMemberBinding.inflate(layoutInflater, parent, false).apply {
                name.text = person.name; email.text = person.email
                rates.isChecked = person.rates; rates.contentDescription = "${person.name} rates others"
                rated.isChecked = person.rated; rated.contentDescription = "${person.name} gets rated"
                remove.contentDescription = "Remove ${person.name}"
                fun update(next: Member?) {
                    if (next == null) viewModel.remove(person) else viewModel.change(next)
                    drafts.write(draftKey, viewModel.form)
                    sayPeople(null)
                }
                rates.setOnClickListener { update(person.copy(rates = rates.isChecked)) }
                rated.setOnClickListener { update(person.copy(rated = rated.isChecked)) }
                remove.setOnClickListener { update(null) }
            }.root
        }
    }

    private fun showLocked(group: ParticipantsResponse?) {
        fun names(list: LinearLayout, people: List<UserResponse>?) = list.fill(people.orEmpty(), first = 8, step = 20) { user, parent ->
            ItemFoundBinding.inflate(layoutInflater, parent, false).apply {
                root.background = null; root.setPadding(0, dp(4), 0, dp(4)); root.minimumHeight = 0
                (avatar.layoutParams).apply { width = dp(26); height = dp(26) }
                avatar.name = user.fullName; name.text = user.fullName; email.isVisible = false
            }.root
        }
        names(ui.lockedRates, group?.evaluators)
        names(ui.lockedRated, group?.evaluatees)
    }

    // ── Check and send ───────────────────────────────────────────────

    private fun showAnswers(form: FormDraft) {
        val raters = form.people.count { it.rates }
        val answers = listOf(
            Triple("Title", form.title, 1),
            Triple("Instructions", form.description, 1),
            Triple("Deadline", if (form.deadline.isEmpty()) "" else dueText(form.deadline), 1),
            Triple("The group", "${plural(raters, "person rates", "people rate")}, ${plural(form.pairs, "rating")} in all", 2),
            Triple("Names", if (form.evaluationMode == IDENTIFIED) "Show names" else "Hide names", 3)
        )
        ui.answers.fill(answers) { (label, answer, step), parent ->
            ItemAnswerBinding.inflate(layoutInflater, parent, false).apply {
                line.isVisible = step != 1 || label != "Title"
                this.label.text = label; this.answer.text = answer
                people.isVisible = step == 2
                if (step == 2) people.show(form.people.map { it.name }, max = 8, size = 28)
                change.contentDescription = "Change ${label.lowercase()}"
                change.setOnClickListener { goTo(step) }
            }.root
        }
    }

    companion object {
        private const val FORM = "form"
        private const val LAST = 4
        fun edit(context: Context, formId: Long) = context.startActivity(Intent(context, CreateEvaluationActivity::class.java).putExtra(FORM, formId))
    }
}
