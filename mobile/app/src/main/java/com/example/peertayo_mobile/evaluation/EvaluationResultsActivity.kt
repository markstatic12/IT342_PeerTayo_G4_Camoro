package com.example.peertayo_mobile.evaluation

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.isVisible
import com.example.peertayo_mobile.data.model.CreatedEvaluation
import com.example.peertayo_mobile.data.model.EvaluateeResult
import com.example.peertayo_mobile.data.model.IDENTIFIED
import com.example.peertayo_mobile.databinding.ContentClassBinding
import com.example.peertayo_mobile.guide.Guide
import com.example.peertayo_mobile.shared.*
import com.example.peertayo_mobile.ui.*
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

data class ClassData(val form: CreatedEvaluation?, val people: List<EvaluateeResult>, val formsMade: Int)

class ClassViewModel : LoadViewModel<ClassData>() {
    var formId = 0L
    var sort = 0

    override suspend fun fetch(): ClassData = coroutineScope {
        val results = async { repository.getEvaluationResults(formId) }
        val created = async { repository.listCreated() }
        val forms = created.await().getOrThrow()
        ClassData(forms.firstOrNull { it.id == formId }, results.await().getOrThrow()?.evaluatees.orEmpty(), forms.size)
    }
}

/** Everyone's results on one form, for the person who made it. */
class EvaluationResultsActivity : ScreenActivity() {
    override val guideId = "class"
    private lateinit var ui: ContentClassBinding
    private val viewModel: ClassViewModel by vm()
    private val actions by lazy { FormActions(this, viewModel) }
    private var rows = emptyList<RecordRow>()

    private val saveCsv = registerForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        uri ?: return@registerForActivityResult
        val saved = runCatching { contentResolver.openOutputStream(uri, "wt")!!.use { it.write(RecordCsv.write(rows).toByteArray()) } }.isSuccess
        toast(if (saved) "Results saved to your phone" else "The file wasn’t saved. Try another folder.", error = !saved)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        frame.heading.text = "Class results"
        ui = ContentClassBinding.inflate(layoutInflater).also { content(it.root) }
        viewModel.formId = intent.getLongExtra(FORM, 0)
        ui.search.onChange { showRows() }
        watch(viewModel, "these results", ::render)
    }

    override fun onResume() { super.onResume(); viewModel.reload() }

    private fun render(data: ClassData) {
        val form = data.form ?: return frame.waiting.failed("this form", "It may have been deleted.") { finish() }.also { frame.holder.isVisible = false }
        val status = form.formStatus
        val live = status.key == FormKey.OPEN || status.key == FormKey.ATTENTION
        val progress = form.progress
        val named = form.evaluationMode == IDENTIFIED
        val left = form.ratingsLeft

        ui.icon.form(form.id)
        ui.title.text = form.title
        ui.tag.setTag(status.label, status.tone)
        ui.meta.text = listOfNotNull(dueText(form.deadline), if (named) "names shown" else "names hidden", "results released".takeIf { form.resultsReleased == true && status.label != "Released" }).joinToString(", ")

        ui.edit.isVisible = live && !status.stalled
        ui.edit.setOnClickListener { CreateEvaluationActivity.edit(this, form.id) }
        ui.extend.isVisible = live
        ui.extend.setOnClickListener { actions.extend(form) }
        ui.csv.isVisible = progress.done > 0
        ui.csv.setOnClickListener { saveCsv.launch(RecordCsv.fileName(form.title)) }
        ui.guideActions.isVisible = live || progress.done > 0

        ui.stalled.isVisible = status.stalled
        if (status.stalled) ui.stalled.show(NoticeView.Kind.RED, "The deadline passed and nobody submitted.", "Extend it to give the group another chance.", "Close for good", primary = false) {
            actions.close(form) { Later.say("${form.title} closed"); finish() }
        }
        ui.guideRelease.isVisible = form.isUnreleased
        if (form.isUnreleased) ui.guideRelease.show(NoticeView.Kind.BLUE, "Only you can see these results",
            if (left > 0) "${plural(left, "rating")} still to come. You can release now or wait for the rest." else "Everything is in. Release them when you’re ready for the group to see.",
            "Release results") { actions.release(form) }

        ui.results.isVisible = progress.done > 0
        ui.guideEmpty.isVisible = progress.done == 0
        if (progress.done == 0) ui.guideEmpty.show("No ratings yet",
            if (live && !status.stalled) "Averages for ${plural(data.people.size, "person", "people")} fill in here as the group submits. PeerTayo reminds them before the deadline." else "This form closed without any ratings.")
        else showStats(data, progress)

        rows = data.people.map { p ->
            RecordRow(p.evaluateeName, p.overallAverage, p.criteriaAverages.toScores(), "${p.submittedResponses} of ${p.totalResponses}") { EvaluateeDetailActivity.start(this, form.id, p.userId) }
        }
        ui.search.isVisible = rows.size > 10
        ui.search.placeholder = "Find one of ${rows.size} people"
        ui.tip.isVisible = rows.size <= 10
        ui.tip.text = if (named) "Open a name for comments and individual ratings." else "Open a name for comments."
        ui.sort.show(listOf("By name", "Highest first", "Lowest first"), viewModel.sort) { viewModel.sort = it; showRows(); ui.guideRecord.fadeIn() }
        showRows()
        Guide.offer(this, "class", data.formsMade == 1)
    }

    private fun showStats(data: ClassData, progress: FormProgress) {
        val average = data.people.mapNotNull { it.overallAverage }.filter { it > 0 }.mean()
        ui.averageValue.text = score(average, 2)
        ui.averageDots.show(average, onBlue = true)
        ui.ratingsValue.text = "${Math.round(progress.done * 100f / progress.total)}%"
        ui.ratingsBar.show(progress.done, progress.total)

        val scores = data.people.map { it.criteriaAverages.toScores() }
        val byCriterion = CRITERIA.mapNotNull { c -> scores.mapNotNull { it[c.id] }.filter { it > 0 }.mean()?.let { c.short to it } }.sortedByDescending { it.second }
        val best = byCriterion.firstOrNull()
        val worst = byCriterion.lastOrNull()
        val level = best != null && score(best.second, 2) == score(worst?.second, 2)
        ui.worst.isVisible = !level
        ui.bestLabel.text = if (level) "By criterion" else "Strongest"
        ui.bestValue.text = score(best?.second, 2)
        ui.bestName.text = if (level) "The same on all ten" else best?.first
        ui.worstValue.text = score(worst?.second, 2)
        ui.worstName.text = worst?.first
    }

    private fun showRows() {
        val q = ui.search.query
        val found = rows.filter { it.name.contains(q, ignoreCase = true) }.let { list ->
            when (viewModel.sort) {
                1 -> list.sortedByDescending { it.overall ?: 0.0 }
                2 -> list.sortedBy { if (hasScore(it.overall)) it.overall else 9.0 }
                else -> list.sortedBy { it.name.lowercase() }
            }
        }
        ui.guideRecord.isVisible = found.isNotEmpty()
        ui.guideRecord.show(found)
        ui.noMatch.isVisible = found.isEmpty() && q.isNotEmpty()
        ui.noMatch.text = "Nobody here matches “$q”."
    }

    companion object {
        private const val FORM = "form"
        fun start(context: Context, formId: Long) = context.startActivity(Intent(context, EvaluationResultsActivity::class.java).putExtra(FORM, formId))
    }
}
