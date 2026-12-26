package com.example.peertayo_mobile.evaluation

import android.app.Activity
import android.content.DialogInterface
import android.view.ViewGroup
import android.widget.FrameLayout
import com.example.peertayo_mobile.data.model.CreatedEvaluation
import com.example.peertayo_mobile.shared.isUnreleased
import com.example.peertayo_mobile.shared.plural
import com.example.peertayo_mobile.shared.ratingsLeft
import com.example.peertayo_mobile.shared.toIso
import com.example.peertayo_mobile.ui.*

/** The questions asked before releasing, extending, closing, archiving or deleting a form. */
class FormActions(private val activity: Activity, private val viewModel: LoadViewModel<*>) {

    fun release(form: CreatedEvaluation) {
        val left = form.ratingsLeft
        val pending = if (left > 0) " ${plural(left, "rating")} ${if (left == 1) "is" else "are"} still to come, and new ones will show up as they’re submitted." else ""
        activity.confirm("Release results for ${form.title}?", "Everyone who was rated gets notified and can see their averages and comments.$pending You can’t hide the results again.", "Release results") {
            viewModel.act("Results released. We told everyone who was rated.") { releaseResults(form.id) }
        }
    }

    fun extend(form: CreatedEvaluation) {
        val field = DeadlineView(activity).apply { label = "New deadline" }
        val box = FrameLayout(activity).apply { setPadding(dp(24), dp(10), dp(24), 0); addView(field, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)) }
        val dialog = activity.dialog("Extend the deadline", content = box).setPositiveButton("Extend", null).setNegativeButton("Cancel", null).show()
        // Set by hand so a missing date keeps the dialog open
        dialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener {
            val picked = field.value
            if (picked == null || picked <= System.currentTimeMillis()) return@setOnClickListener field.say("Pick a time that hasn’t passed yet.")
            dialog.dismiss()
            viewModel.act("Deadline extended. We told everyone who still has ratings to do.") { extendDeadline(form.id, toIso(picked)) }
        }
    }

    fun close(form: CreatedEvaluation, onDone: () -> Unit = {}) = activity.confirm("Close ${form.title} for good?",
        "Nobody submitted a rating, so there won’t be any results. Choose Extend instead if the group needs more time.", "Close form") {
        viewModel.act("${form.title} closed", onDone) { closePermanently(form.id) }
    }

    fun archive(form: CreatedEvaluation) = activity.confirm("Archive ${form.title}?",
        "It moves to the Archived tab and you can still open its results. It can’t be moved back." +
            if (form.isUnreleased) " Your group hasn’t seen these results yet, but you can still release them later." else "", "Archive") {
        viewModel.act("${form.title} archived") { archiveEvaluation(form) }
    }

    fun delete(form: CreatedEvaluation) = activity.confirm("Delete ${form.title}?",
        "The form and its results disappear for you and the whole group. This can’t be undone.", "Delete form", danger = true) {
        viewModel.act("${form.title} deleted") { deleteEvaluation(form.id) }
    }
}
