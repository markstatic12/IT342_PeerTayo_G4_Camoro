package com.example.peertayo_mobile.dashboard

import android.view.View
import android.widget.LinearLayout
import androidx.core.view.isVisible
import com.example.peertayo_mobile.R
import com.example.peertayo_mobile.data.model.CreatedEvaluation
import com.example.peertayo_mobile.databinding.*
import com.example.peertayo_mobile.evaluation.CreateEvaluationActivity
import com.example.peertayo_mobile.evaluation.EvaluateFormActivity
import com.example.peertayo_mobile.evaluation.EvaluationResultsActivity
import com.example.peertayo_mobile.guide.Guide
import com.example.peertayo_mobile.shared.*
import com.example.peertayo_mobile.ui.*

class HomeFragment : PageFragment<HomeData>(R.layout.fragment_home) {
    override val viewModel: HomeViewModel by activityVm()
    override val what = "your home page"
    private lateinit var ui: FragmentHomeBinding

    override fun bind(view: View) {
        ui = FragmentHomeBinding.bind(view)
        ui.todoAll.setOnClickListener { shell.show(Tab.RATE) }
        ui.ratedAll.setOnClickListener { shell.show(Tab.RESULTS) }
        ui.saidAll.setOnClickListener { shell.show(Tab.RESULTS) }
        ui.runningAll.setOnClickListener { shell.show(Tab.FORMS) }
    }

    override fun onResume() {
        viewModel.facilitator = session.isFacilitator()
        super.onResume()
    }

    override fun showContent(visible: Boolean) { ui.content.isVisible = visible }

    private fun rate(form: FormToRate, person: PersonToRate? = null) = EvaluateFormActivity.start(requireContext(), form.id, person?.assignmentId)
    private fun results(form: CreatedEvaluation) = EvaluationResultsActivity.start(requireContext(), form.id)

    override fun render(data: HomeData) {
        ui.banner.show(session.getFirstName().ifEmpty { "there" }, data.todo, data.completed.totalSubmitted == 0, ::rate) { shell.show(Tab.RESULTS) }
        showFirstSteps(data)

        ui.todo.isVisible = data.todo.isNotEmpty()
        ui.todoAll.text = if (data.todo.size > 4) "See all ${data.todo.size}" else "See everyone"
        ui.todoRows.fill(data.todo.take(4)) { form, parent ->
            val before = data.rated[form.id] ?: 0
            ItemFormRowBinding.inflate(layoutInflater, parent, false).apply {
                title.text = form.title
                due.setDue(dueText(form.deadline), isDueSoon(form.deadline))
                progress.show(before, before + form.people.size)
                root.setOnClickListener { rate(form) }
            }.root
        }

        val results = data.results
        val total = results?.totalResponses ?: 0
        ui.rated.isVisible = total > 0
        if (total > 0) ui.chart.show(results!!.questionAverages.toScores())

        ui.running.isVisible = data.running.isNotEmpty()
        ui.runningAll.text = if (data.running.size > 5) "See all ${data.running.size}" else "See all"
        ui.runningRows.fill(data.running.take(5)) { (form, status), parent ->
            ItemFormRowBinding.inflate(layoutInflater, parent, false).apply {
                title.text = form.title
                due.text = dueText(form.deadline)
                tag.isVisible = status.ready || status.key == FormKey.ATTENTION
                tag.setTag(status.label, status.tone)
                progress.show(form.progress.done, form.progress.total)
                root.setOnClickListener { results(form) }
            }.root
        }

        ui.average.isVisible = total > 0
        ui.noAverage.isVisible = total == 0
        ui.noAverage.text = if (results?.waiting.isNullOrEmpty()) "No results yet." else "Your group has rated you. The results aren’t released yet."
        ui.score.text = score(results?.overallAverage)
        ui.dots.show(results?.overallAverage, onBlue = true)
        ui.from.text = "from ${plural(total, "rating")}"

        showDates(data)

        val comments = results?.comments.orEmpty().filter { it.isNotBlank() }.take(3)
        ui.said.isVisible = comments.isNotEmpty()
        ui.saidRows.fill(comments.withIndex().toList(), gap = 8) { (i, words), parent -> parent.commentNote(Said(words), i, short = true) }
        Guide.offer(requireActivity(), "home", data.completed.totalSubmitted == 0 && data.created.isEmpty())
    }

    private class Coming(val deadline: String?, val title: String, val note: String, val open: () -> Unit)

    private fun showDates(data: HomeData) {
        val toRate = data.todo.map { f -> Coming(f.deadline, f.title, "${plural(f.people.size, "person", "people")} left to rate") { rate(f) } }
        val mine = data.running.map { it.first }.filter { f -> !isPast(f.deadline) && data.todo.none { it.id == f.id } }
            .map { f -> Coming(f.deadline, f.title, "${f.progress.done} of ${f.progress.total} ratings in") { results(f) } }
        val dates = (toRate + mine).filter { it.deadline != null }.sortedBy { parseDate(it.deadline) }.take(4)
        ui.noDates.isVisible = dates.isEmpty()
        ui.dates.fill(dates, gap = 12) { d, parent ->
            ItemDateBinding.inflate(layoutInflater, parent, false).apply {
                val (m, n) = monthAndDay(d.deadline)
                month.text = m; day.text = n; title.text = d.title; note.text = d.note
                root.setOnClickListener { d.open() }
            }.root
        }
    }

    private class FirstStep(val title: String, val note: String, val done: Boolean, val link: String? = null, val go: (() -> Unit)? = null)

    /** What a new account does first. Ticks itself off from real activity and disappears once it's all done. */
    private fun showFirstSteps(data: HomeData) {
        val rated = data.completed.totalSubmitted > 0
        val gotRated = (data.results?.totalResponses ?: 0) > 0
        val ratingsIn = data.created.any { it.progress.done > 0 }
        val made = data.created.isNotEmpty()
        val making = session.isFacilitator() && !rated && data.todo.isEmpty() && !gotRated
        val steps = if (making) listOf(
            FirstStep("Ask your group to sign up", "You can only add people who have an account.", made),
            FirstStep("Send your first form", "Four short steps. The criteria are ready.", made, "Make a form") { requireContext().open<CreateEvaluationActivity>() },
            FirstStep("See the class results", "Averages fill in as your group submits. Only you see them until you release them.", ratingsIn, "Open forms") { shell.show(Tab.FORMS) }
        ) else listOf(
            FirstStep("Get added to a form", "Your teacher or leader adds you by name or by ${session.getEmail()}.", data.todo.isNotEmpty() || rated || gotRated),
            FirstStep("Rate your groupmates", "Ten lines each, one tap per line.", rated, "See who".takeIf { data.todo.isNotEmpty() }) { shell.show(Tab.RATE) },
            FirstStep("See how they rated you", "Your averages show up once the results are released.", gotRated, "My results".takeIf { gotRated }) { shell.show(Tab.RESULTS) }
        )
        ui.first.isVisible = !(steps.all { it.done } || (session.isFacilitator() && ratingsIn))
        val now = steps.indexOfFirst { !it.done }
        ui.steps.fill(steps.withIndex().toList(), gap = 10) { (i, step), parent -> firstStep(parent, i, step, i == now) }
    }

    private fun firstStep(parent: LinearLayout, i: Int, step: FirstStep, now: Boolean) = ItemFirstStepBinding.inflate(layoutInflater, parent, false).apply {
        val ink = parent.color(if (now) R.color.paper else R.color.ink)
        root.setBackgroundResource(if (now) R.drawable.round_accent else R.drawable.round_ground)
        dot.background = rounded(if (step.done) parent.color(R.color.yellow) else if (now) parent.color(R.color.paper) else 0xFFDBE8FF.toInt(), parent.dp(18).toFloat())
        number.isVisible = !step.done; check.isVisible = step.done
        number.text = "${i + 1}"
        title.text = step.title; title.setTextColor(ink)
        note.text = step.note; note.setTextColor(parent.color(if (now) R.color.on_blue_2 else R.color.ink_2))
        link.showText(step.link.takeIf { !step.done })
        link.setTextColor(parent.color(if (now) R.color.paper else R.color.accent))
        link.setOnClickListener { step.go?.invoke() }
    }.root
}
