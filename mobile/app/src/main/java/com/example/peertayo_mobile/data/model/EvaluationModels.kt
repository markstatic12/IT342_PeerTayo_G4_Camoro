package com.example.peertayo_mobile.data.model

import com.google.gson.annotations.SerializedName

// Field names follow the server's JSON. Dates are local date-times without a zone, e.g. "2026-12-29T23:59:00".

const val IDENTIFIED = "IDENTIFIED"
const val ANONYMOUS = "ANONYMOUS"

// ── To rate ──────────────────────────────────────────────────────────
data class PendingEvaluationsResponse(val evaluations: List<PendingEvaluation>?)

/** One person to rate on one form. The same form arrives once per person. */
data class PendingEvaluation(
    val id: Long,
    val assignmentId: Long,
    val title: String,
    val deadline: String?,
    val evaluateeName: String,
    val creatorId: Long?,
    val creatorName: String?,
    val evaluationMode: String?,
    val archived: Boolean = false
)

data class SubmitEvaluationRequest(val responses: List<RatingEntry>, val comment: String?)

data class RatingEntry(val criteriaId: Int, val rating: Int)

// ── My results ───────────────────────────────────────────────────────
data class MyResultsResponse(val results: MyResults?)

data class MyResults(
    val overallAverage: Double?,
    val totalResponses: Int?,
    val questionAverages: List<CriterionAverage>?,
    val comments: List<String>?,
    val evaluations: List<FormResult>?,
    /** Forms with ratings about this person that nobody has released yet. */
    val waiting: List<WaitingResult>?
)

data class CriterionAverage(val criteriaId: Int, val average: Double)

data class FormResult(
    val evaluationId: Long,
    val title: String,
    val createdById: Long?,
    val createdByName: String?,
    val evaluationMode: String?,
    val submittedAt: String?,
    val responses: Int,
    val overallAverage: Double?,
    val criteriaAverages: List<CriterionAverage>?,
    val comments: List<ReceivedComment>?,
    val archived: Boolean = false
)

data class ReceivedComment(val evaluatorName: String?, val comment: String?, val submittedAt: String?)

data class WaitingResult(val evaluationId: Long, val title: String, val createdById: Long?)

// ── Submitted ────────────────────────────────────────────────────────
data class CompletedFormsEnvelope(val completed: CompletedForms?)

data class CompletedForms(val totalSubmitted: Int = 0, val forms: List<CompletedForm>? = null)

data class CompletedForm(
    val evaluationId: Long,
    val title: String,
    val creatorId: Long?,
    val creatorName: String?,
    val evaluationMode: String?,
    val submittedAt: String?,
    val archived: Boolean = false,
    val evaluatees: List<CompletedEvaluatee>?
)

data class CompletedEvaluatee(
    val assignmentId: Long,
    val evaluateeName: String,
    val comment: String?,
    val criteria: List<CompletedCriterion>?
)

data class CompletedCriterion(val criteriaId: Int, val rating: Int)

// ── Forms this person made ───────────────────────────────────────────
data class CreatedEvaluationsResponse(val evaluations: List<CreatedEvaluation>?)

data class CreatedEvaluation(
    val id: Long,
    val title: String,
    val description: String?,
    val deadline: String?,
    val status: String?,
    val evaluationMode: String?,
    /** Ratings in out of ratings expected, as "2/6". */
    val submissionProgress: String?,
    val submissionCount: Int = 0,
    val permanentlyClosed: Boolean = false,
    val resultsReleased: Boolean? = null
)

data class CreateEvaluationRequest(
    val title: String,
    val description: String,
    val deadline: String,
    val evaluationMode: String,
    val evaluatorIds: List<Long>,
    val evaluateeIds: List<Long>
)

data class UpdateEvaluationRequest(
    val title: String,
    val description: String,
    val deadline: String,
    val evaluationMode: String? = null,
    val status: String? = null
)

data class EvaluationResponse(val evaluation: CreatedEvaluation?)

data class ParticipantsResponse(val evaluators: List<UserResponse>?, val evaluatees: List<UserResponse>?)

// ── Results of one form, for the person who made it ──────────────────
data class EvaluationResultsResponse(val evaluationMode: String?, val evaluatees: List<EvaluateeResult>?)

data class EvaluateeResult(
    val userId: Long,
    val evaluateeName: String,
    val overallAverage: Double?,
    val submittedResponses: Int = 0,
    val totalResponses: Int = 0,
    val criteriaAverages: List<CriterionAverage>?
)

data class EvaluateeSubmissionsResponse(
    val evaluateeName: String?,
    val evaluatorIdentitiesVisible: Boolean = false,
    val submittedCount: Int = 0,
    val totalCount: Int = 0,
    val overallAverage: Double?,
    val criteriaAverages: List<CriterionAverage>?,
    val comments: List<ReceivedComment>?,
    val evaluators: List<EvaluatorSubmission>?
)

data class EvaluatorSubmission(
    val evaluatorName: String?,
    val submitted: Boolean,
    val overallAverage: Double?,
    val criteriaRatings: List<CriterionScore>?
)

data class CriterionScore(val criteriaId: Int, val score: Double)

// ── People and notifications ─────────────────────────────────────────
data class UserSearchResponse(val users: List<UserResponse>?)

data class NotificationsResponse(val notifications: List<NotificationItem>?)

data class NotificationItem(
    val id: Long,
    val message: String,
    val type: String?,
    val createdAt: String?,
    @SerializedName("isRead") val isRead: Boolean = false
)
