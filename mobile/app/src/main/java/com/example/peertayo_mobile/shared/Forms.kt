package com.example.peertayo_mobile.shared

import com.example.peertayo_mobile.data.model.CompletedForms
import com.example.peertayo_mobile.data.model.CreatedEvaluation
import com.example.peertayo_mobile.data.model.IDENTIFIED
import com.example.peertayo_mobile.data.model.PendingEvaluation

enum class Tone { PLAIN, GREEN, YELLOW, RED }

/** Who made a form, worded so it can't be mistaken for who gave the ratings. */
fun madeBy(userId: Long, makerId: Long?, name: String?) = if (makerId == userId) "You made this form" else "Form by $name"

// ── Forms this person made ───────────────────────────────────────────

enum class FormKey { OPEN, ATTENTION, CLOSED, ARCHIVED }

/** [ready]: all ratings are in and the group is waiting for them. [stalled]: it closed and nobody answered. */
data class FormStatus(val key: FormKey, val label: String, val tone: Tone, val ready: Boolean = false, val stalled: Boolean = false)

data class FormProgress(val done: Int, val total: Int)

val CreatedEvaluation.progress: FormProgress
    get() {
        val parts = submissionProgress.orEmpty().split("/").map { it.trim().toIntOrNull() ?: 0 }
        return FormProgress(parts.getOrElse(0) { 0 }, parts.getOrElse(1) { 0 })
    }

/** Ratings a form is still waiting for. None once it has closed, since nobody can add one then. */
val CreatedEvaluation.ratingsLeft: Int
    get() = if (isPast(deadline) || status.equals("CLOSED", true)) 0 else progress.total - progress.done

/** Ratings are in, but only the person who made the form can see them. */
val CreatedEvaluation.isUnreleased: Boolean get() = resultsReleased == false && submissionCount > 0

/** One reading of a form's state, shared by every screen that shows it. */
val CreatedEvaluation.formStatus: FormStatus
    get() {
        val state = status?.uppercase() ?: "ACTIVE"
        if (state == "ARCHIVED") return FormStatus(FormKey.ARCHIVED, "Archived", Tone.PLAIN)
        val closed = state == "CLOSED"
        if ((closed || isPast(deadline)) && submissionCount == 0 && !permanentlyClosed) {
            return FormStatus(FormKey.ATTENTION, "No responses", Tone.RED, stalled = closed)
        }
        if (state == "NEEDS_ATTENTION" && !isPast(deadline)) return FormStatus(FormKey.ATTENTION, "Due soon, incomplete", Tone.YELLOW)
        val key = if (closed || isPast(deadline)) FormKey.CLOSED else FormKey.OPEN
        // Once nobody has anything left to rate, what matters is whether the group can see the results
        val finished = submissionCount > 0 && ratingsLeft == 0
        return when {
            finished && resultsReleased == true -> FormStatus(key, "Released", Tone.GREEN)
            finished && resultsReleased == false -> FormStatus(key, "Ready to release", Tone.YELLOW, ready = true)
            key == FormKey.CLOSED -> FormStatus(key, "Closed", Tone.PLAIN)
            else -> FormStatus(key, "Open", Tone.GREEN)
        }
    }

// ── Forms to rate ────────────────────────────────────────────────────

data class PersonToRate(val assignmentId: Long, val name: String)

data class FormToRate(
    val id: Long,
    val title: String,
    val deadline: String?,
    val creatorId: Long?,
    val creatorName: String?,
    /** The people rated will see who rated them. */
    val identified: Boolean,
    val archived: Boolean,
    val people: List<PersonToRate>
)

/** The list arrives as one row per person. This groups it into forms: open ones first, soonest deadline on top. */
fun List<PendingEvaluation>.toForms(): List<FormToRate> = groupBy { it.id }.values.map { rows ->
    val f = rows.first()
    FormToRate(f.id, f.title, f.deadline, f.creatorId, f.creatorName, f.evaluationMode == IDENTIFIED, f.archived, rows.map { PersonToRate(it.assignmentId, it.evaluateeName) })
}.sortedWith(compareBy({ isPast(it.deadline) }, { parseDate(it.deadline) ?: Long.MAX_VALUE }))

/** How many people were already rated on each form. */
fun CompletedForms.ratedCounts(): Map<Long, Int> = forms.orEmpty().associate { it.evaluationId to it.evaluatees.orEmpty().size }

data class UrgencyGroup(val title: String, val forms: List<FormToRate>)

/** Forms split by how soon they're due, keeping their order. */
fun byUrgency(forms: List<FormToRate>): List<UrgencyGroup> = forms.groupBy {
    when {
        isPast(it.deadline) -> 3
        isDueSoon(it.deadline) -> 0
        daysLeft(it.deadline) <= 7 -> 1
        else -> 2
    }
}.toSortedMap().map { (key, list) -> UrgencyGroup(listOf("Do these first", "Due this week", "Later", "Closed before you finished")[key], list) }
