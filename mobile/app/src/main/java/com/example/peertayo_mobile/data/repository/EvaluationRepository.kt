package com.example.peertayo_mobile.data.repository

import com.example.peertayo_mobile.data.api.EvaluationApi
import com.example.peertayo_mobile.data.api.RetrofitClient
import com.example.peertayo_mobile.data.model.*

class EvaluationRepository(private val api: EvaluationApi = RetrofitClient.evaluationApi) {

    private companion object {
        const val NOT_LOADED = "We couldn’t load this. Try again."
        const val NOT_DONE = "That didn’t go through. Try again."
    }

    // ── To rate ──────────────────────────────────────────────────────
    suspend fun listPending(archived: Boolean = false): Result<List<PendingEvaluation>> =
        apiCall(NOT_LOADED) { api.listPending(archived) }.map { it?.evaluations.orEmpty() }

    suspend fun setPendingArchived(id: Long, archived: Boolean): Result<Any?> =
        apiCall(NOT_DONE) { if (archived) api.archivePending(id) else api.unarchivePending(id) }

    suspend fun submit(assignmentId: Long, request: SubmitEvaluationRequest): Result<Any?> =
        apiCall("Your ratings weren’t sent. They’re still here, so try again.") { api.submit(assignmentId, request) }

    // ── Submitted ────────────────────────────────────────────────────
    suspend fun getCompleted(): Result<CompletedForms> =
        apiCall(NOT_LOADED) { api.getCompleted() }.map { it?.completed ?: CompletedForms() }

    suspend fun setCompletedArchived(id: Long, archived: Boolean): Result<Any?> =
        apiCall(NOT_DONE) { if (archived) api.archiveCompleted(id) else api.unarchiveCompleted(id) }

    suspend fun deleteCompleted(id: Long): Result<Any?> = apiCall(NOT_DONE) { api.deleteCompleted(id) }

    // ── My results ───────────────────────────────────────────────────
    suspend fun getMyResults(): Result<MyResults?> = apiCall(NOT_LOADED) { api.getMyResults() }.map { it?.results }

    suspend fun setMyResultArchived(id: Long, archived: Boolean): Result<Any?> =
        apiCall(NOT_DONE) { if (archived) api.archiveMyResult(id) else api.unarchiveMyResult(id) }

    // ── Forms this person made ───────────────────────────────────────
    suspend fun listCreated(): Result<List<CreatedEvaluation>> =
        apiCall(NOT_LOADED) { api.listCreated() }.map { it?.evaluations.orEmpty() }

    suspend fun getEvaluation(id: Long): Result<CreatedEvaluation?> = apiCall(NOT_LOADED) { api.getEvaluation(id) }.map { it?.evaluation }

    suspend fun getParticipants(id: Long): Result<ParticipantsResponse?> = apiCall(NOT_LOADED) { api.getParticipants(id) }

    suspend fun createEvaluation(request: CreateEvaluationRequest): Result<Any?> =
        apiCall("The form wasn’t sent. Everything you typed is still here, so try again.") { api.createEvaluation(request) }

    suspend fun updateEvaluation(id: Long, request: UpdateEvaluationRequest): Result<Any?> =
        apiCall("The form wasn’t saved. Everything you typed is still here, so try again.") { api.updateEvaluation(id, request) }

    /** A form is archived by saving it again, unchanged, with this status. */
    suspend fun archiveEvaluation(form: CreatedEvaluation): Result<Any?> = apiCall(NOT_DONE) {
        api.updateEvaluation(form.id, UpdateEvaluationRequest(form.title, form.description.orEmpty(), form.deadline.orEmpty().take(19), status = "ARCHIVED"))
    }

    suspend fun deleteEvaluation(id: Long): Result<Any?> = apiCall(NOT_DONE) { api.deleteEvaluation(id) }

    suspend fun releaseResults(id: Long): Result<Any?> = apiCall(NOT_DONE) { api.releaseResults(id) }

    suspend fun extendDeadline(id: Long, newDeadline: String): Result<Any?> =
        apiCall(NOT_DONE) { api.extendDeadline(id, mapOf("newDeadline" to newDeadline)) }

    suspend fun closePermanently(id: Long): Result<Any?> = apiCall(NOT_DONE) { api.closePermanently(id) }

    suspend fun getEvaluationResults(id: Long): Result<EvaluationResultsResponse?> = apiCall(NOT_LOADED) { api.getEvaluationResults(id) }

    suspend fun getEvaluateeSubmissions(id: Long, userId: Long): Result<EvaluateeSubmissionsResponse?> =
        apiCall(NOT_LOADED) { api.getEvaluateeSubmissions(id, userId) }

    // ── People, notifications, settings ──────────────────────────────
    suspend fun searchUsers(query: String): Result<List<UserResponse>> =
        apiCall("Search isn’t working right now. Try again.") { api.searchUsers(query) }.map { it?.users.orEmpty() }

    suspend fun listNotifications(): Result<List<NotificationItem>> =
        apiCall(NOT_LOADED) { api.listNotifications() }.map { it?.notifications.orEmpty() }

    suspend fun markNotificationAsRead(id: Long): Result<Any?> = apiCall(NOT_DONE) { api.markNotificationAsRead(id) }

    suspend fun getPreferences(): Result<NotificationPreferences?> = apiCall(NOT_LOADED) { api.getPreferences() }

    suspend fun updatePreferences(request: NotificationPreferences): Result<Any?> =
        apiCall("That change wasn’t saved. Try again.") { api.updatePreferences(request) }

    suspend fun getProfile(): Result<UserResponse?> = apiCall(NOT_LOADED) { api.getProfile() }.map { it?.user }

    suspend fun updateProfile(request: UpdateProfileRequest): Result<AuthResponse?> =
        apiCall("Your details weren’t saved. Try again.") { api.updateProfile(request) }

    suspend fun changePassword(request: ChangePasswordRequest): Result<Any?> =
        apiCall("Your password wasn’t changed. Try again.") { api.changePassword(request) }
}
