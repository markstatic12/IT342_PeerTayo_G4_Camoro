package com.example.peertayo_mobile.evaluation

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import com.example.peertayo_mobile.R
import com.example.peertayo_mobile.dashboard.DashboardActivity
import com.example.peertayo_mobile.dashboard.Tab
import com.example.peertayo_mobile.data.local.DraftStore
import com.example.peertayo_mobile.data.local.SessionManager
import com.example.peertayo_mobile.databinding.ActivityRateBinding
import com.example.peertayo_mobile.databinding.ItemRateLineBinding
import com.example.peertayo_mobile.databinding.ItemRosterBinding
import com.example.peertayo_mobile.guide.Guide
import com.example.peertayo_mobile.shared.*
import com.example.peertayo_mobile.ui.*

/** The rating sheet: ten lines and a comment for one groupmate, then on to the next. */
class EvaluateFormActivity : AppCompatActivity() {
    private lateinit var ui: ActivityRateBinding
    private val viewModel: RateViewModel by vm()
    private val drafts by lazy { DraftStore(this) }
    private val lines = mutableMapOf<Int, ItemRateLineBinding>()
    private var person: PersonToRate? = null
    private var draft = RatingDraft()
    private var tried = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ui = ActivityRateBinding.inflate(layoutInflater)
        setContentView(ui.root)
        ui.back.setOnClickListener { finish() }
        ui.guide.setOnClickListener { Guide.explain(this, "rate") }
        ui.review.setOnClickListener { goTo(Tab.SUBMITTED) }
        ui.submit.setOnClickListener { submit() }
        ui.bar.trackColor = color(R.color.on_blue_track)
        ui.bar.barColor = color(R.color.yellow)

        CRITERIA.forEach { c ->
            if (lines.isNotEmpty()) ui.lines.addView(layoutInflater.inflate(R.layout.view_line, ui.lines, false))
            lines[c.id] = ItemRateLineBinding.inflate(layoutInflater, ui.lines, true).apply {
                if (lines.isEmpty()) { root.id = R.id.guideLine; dots.nameTheEnds() }
                number.text = "${c.id}"; name.text = c.name; desc.text = c.desc
                dots.contentDescription = c.name
                dots.onRate = { n -> change(draft.copy(ratings = draft.ratings + (c.id to n))) }
            }
        }
        ui.comment.onChange { text ->
            if (text != draft.comment) change(draft.copy(comment = text))
            ui.comment.setHint(if (text.length > MAX_COMMENT - 200) "${MAX_COMMENT - text.length} characters left" else "One thing they did well and one thing to work on is plenty.")
        }

        viewModel.formId = intent.getLongExtra(FORM, 0)
        if (savedInstanceState == null) {
            viewModel.pickedId = intent.getLongExtra(PERSON, 0).takeIf { it != 0L }
            viewModel.reload()
        }
        viewModel.state.observe(this) { state ->
            when (state) {
                Load.Waiting -> ui.waiting.loading(8)
                is Load.Failed -> ui.waiting.failed("this form", state.why, viewModel::reload)
                is Load.Ready -> { ui.waiting.hide(); render(state.data) }
            }
        }
        viewModel.sending.observe(this) { ui.submit.setBusy(it, if (it) "Submitting" else "Submit") }
        viewModel.sent.observe(this) { outcome ->
            val (who, problem) = outcome ?: return@observe
            viewModel.sent.value = null
            if (problem != null) return@observe toast(problem, error = true)
            drafts.clear(DraftStore.rating(who.assignmentId))
            toast("Ratings for ${who.name} submitted")
            viewModel.data?.let(::render)
        }
    }

    private fun goTo(tab: Tab) { startActivity(DashboardActivity.intent(this, tab)); finish() }

    private fun render(data: RateData) {
        val form = data.form
        val open = form != null && !isPast(form.deadline)
        val current = viewModel.current.takeIf { open }
        ui.form.text = form?.title ?: "To rate"
        ui.state.isVisible = form != null
        ui.guide.isVisible = current != null
        ui.rosterScroll.isVisible = open
        ui.sheet.isVisible = current != null
        ui.guideSubmit.isVisible = current != null
        ui.empty.isVisible = current == null
        ui.review.isVisible = open && current == null

        when {
            form == null -> ui.empty.show("There’s nothing left to rate here", "You may have already submitted this form, or it was closed.", action = "Back to To rate") { finish() }
            !open -> ui.empty.show("This form has closed", "${form.title} stopped taking ratings. " +
                if (form.creatorId == SessionManager(this).getUserId()) "You made it, so you can extend the deadline from Forms." else "Ask ${form.creatorName} if you need more time.",
                action = "Back to To rate") { finish() }
            current == null -> ui.empty.show("That’s everyone for ${form.title}", "Your groupmates see their averages once the results are released.", done = true, action = "Go to Home") { goTo(Tab.HOME) }
        }
        form ?: return
        ui.due.text = dueText(form.deadline)
        ui.progress.show(data.ratedBefore + viewModel.done.size, data.ratedBefore + form.people.size, onBlue = true)
        if (open) showRoster(form, current)
        if (current != null && current != person) showPerson(form, current)
        if (current != null) Guide.offer(this, "rate", data.hadNobody && viewModel.done.isEmpty())
    }

    private fun showRoster(form: FormToRate, current: PersonToRate?) {
        ui.roster.removeAllViews()
        form.people.forEach { p ->
            val done = p.assignmentId in viewModel.done
            val now = p == current
            ItemRosterBinding.inflate(layoutInflater, ui.roster, true).apply {
                avatar.name = p.name; name.text = p.name
                state.text = if (done) "Submitted" else if (now) "Rating now" else "Not rated yet"
                check.isVisible = done
                if (now) {
                    root.setBackgroundResource(R.drawable.round_paper_14)
                    name.setTextColor(color(R.color.ink)); state.setTextColor(color(R.color.ink_2))
                    ui.rosterScroll.post { ui.rosterScroll.smoothScrollTo(root.left - dp(24), 0) }
                }
                root.isEnabled = !done
                root.setOnClickListener { viewModel.pickedId = p.assignmentId; viewModel.data?.let(::render) }
            }
        }
    }

    private fun showPerson(form: FormToRate, who: PersonToRate) {
        person = who
        draft = drafts.read(DraftStore.rating(who.assignmentId), RatingDraft::class.java) ?: RatingDraft()
        tried = false
        currentFocus?.hideKeyboard()
        ui.avatar.name = who.name
        ui.name.text = who.name
        ui.seen.text = if (form.identified) "Your name will show next to these ratings." else "Your name won’t show next to these ratings."
        ui.comment.label = "Anything you want to tell ${firstName(who.name)}? (optional)"
        ui.comment.value = draft.comment
        ui.comment.setHint("One thing they did well and one thing to work on is plenty.")
        lines.forEach { (id, line) -> line.dots.value = draft.ratings[id] ?: 0 }
        ui.scroll.scrollTo(0, 0)
        ui.sheet.fadeIn()
        showAnswered()
    }

    private fun change(next: RatingDraft) {
        draft = next
        person?.let { drafts.write(DraftStore.rating(it.assignmentId), next) }
        showAnswered()
    }

    private fun showAnswered() {
        val answered = draft.ratings.size
        val complete = answered == CRITERIA.size
        ui.answered.text = when {
            !complete -> "$answered of ${CRITERIA.size} answered"
            draft.ratings.values.distinct().size == 1 -> "You gave the same mark on every line. Check that’s what you mean."
            else -> "You can’t change this after you submit."
        }
        ui.answered.textSize = if (complete) 14.5f else 16f
        ui.bar.isVisible = !complete
        ui.bar.fillTo(answered / CRITERIA.size.toFloat())
        lines.forEach { (id, line) ->
            val missing = tried && draft.ratings[id] == null
            line.need.isVisible = missing
            line.root.setBackgroundColor(if (missing) color(R.color.red_tint) else 0)
        }
    }

    private fun submit() {
        val who = person ?: return
        val missing = CRITERIA.firstOrNull { draft.ratings[it.id] == null }
        currentFocus?.hideKeyboard()
        if (missing == null) return viewModel.submit(who, draft)
        tried = true
        showAnswered()
        val row = lines.getValue(missing.id).root
        ui.scroll.post { ui.scroll.smoothScrollTo(0, ui.sheet.top + ui.lines.top + row.top - ui.scroll.height / 3) }
    }

    companion object {
        private const val FORM = "form"
        private const val PERSON = "person"
        fun start(context: Context, formId: Long, assignmentId: Long? = null) = context.startActivity(
            Intent(context, EvaluateFormActivity::class.java).putExtra(FORM, formId).putExtra(PERSON, assignmentId ?: 0L)
        )
    }
}
