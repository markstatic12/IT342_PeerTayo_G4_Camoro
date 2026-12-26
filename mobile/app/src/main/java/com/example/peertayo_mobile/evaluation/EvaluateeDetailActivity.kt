package com.example.peertayo_mobile.evaluation

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.core.view.isVisible
import com.example.peertayo_mobile.data.model.EvaluateeSubmissionsResponse
import com.example.peertayo_mobile.databinding.ContentPersonBinding
import com.example.peertayo_mobile.shared.plural
import com.example.peertayo_mobile.shared.toScores
import com.example.peertayo_mobile.ui.*

class PersonViewModel : LoadViewModel<EvaluateeSubmissionsResponse>() {
    var formId = 0L
    var userId = 0L
    var each = false
    override suspend fun fetch() = repository.getEvaluateeSubmissions(formId, userId).getOrThrow() ?: error("We couldn’t load this. Try again.")
}

/** One person's results on one form: the averages, and each rating when names are shown. */
class EvaluateeDetailActivity : ScreenActivity() {
    override val guideId = "person"
    private lateinit var ui: ContentPersonBinding
    private val viewModel: PersonViewModel by vm()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        frame.heading.text = "Results for one person"
        ui = ContentPersonBinding.inflate(layoutInflater).also { content(it.root) }
        viewModel.formId = intent.getLongExtra(FORM, 0)
        viewModel.userId = intent.getLongExtra(USER, 0)
        watch(viewModel, "this person’s results", ::render)
        viewModel.reload()
    }

    private fun render(data: EvaluateeSubmissionsResponse) {
        val name = data.evaluateeName.orEmpty()
        val named = data.evaluatorIdentitiesVisible
        // With names hidden the server leaves them out, so there is nothing to split by
        val rows = if (!named) emptyList() else data.evaluators.orEmpty().filter { it.submitted }.map { e -> RecordRow(e.evaluatorName ?: "A groupmate", e.overallAverage, e.criteriaRatings.orEmpty().associate { it.criteriaId to it.score }) }
        val rated = data.submittedCount > 0
        val canSplit = rows.isNotEmpty()

        ui.avatar.name = name
        ui.name.text = name
        ui.count.text = "${data.submittedCount} of ${plural(data.totalCount, "rating")} in"
        ui.guideViews.isVisible = canSplit
        ui.guideViews.show(listOf("Averages", "Each rating"), if (viewModel.each) 1 else 0) { viewModel.each = it == 1; render(data) }

        val each = viewModel.each && canSplit
        ui.result.isVisible = rated && !each
        ui.record.isVisible = rated && each
        ui.guideEmpty.isVisible = !rated
        if (!rated) return ui.guideEmpty.show("No ratings yet", "Nobody has rated $name on this form so far.")
        if (each) { ui.record.show(rows, digits = 0, nameHead = "Rated by"); ui.record.fadeIn() }
        else ui.result.show("Average", null, data.overallAverage, data.submittedCount, data.criteriaAverages.toScores(),
            data.comments.orEmpty().filter { !it.comment.isNullOrBlank() }.map { c -> Said(c.comment!!, c.evaluatorName.takeIf { named }, c.submittedAt.takeIf { named }) })
    }

    companion object {
        private const val FORM = "form"
        private const val USER = "user"
        fun start(context: Context, formId: Long, userId: Long) = context.startActivity(Intent(context, EvaluateeDetailActivity::class.java).putExtra(FORM, formId).putExtra(USER, userId))
    }
}
