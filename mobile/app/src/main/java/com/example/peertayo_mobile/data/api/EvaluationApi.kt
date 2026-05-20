package com.example.peertayo_mobile.data.api

import com.example.peertayo_mobile.data.model.*
import retrofit2.Response
import retrofit2.http.*

interface EvaluationApi {

    // ── Pending Evaluations ──────────────────────────────────────────
    @GET("evaluations/pending")
    suspend fun listPendingEvaluations(
        @Query("archived") archived: Boolean = false
    ): Response<ApiResponse<PendingEvaluationsResponse>>

    // ── Submit Evaluation ────────────────────────────────────────────
    @POST("evaluations/{id}/submit")
    suspend fun submitEvaluation(
        @Path("id") id: Long,
        @Body request: SubmitEvaluationRequest
    ): Response<ApiResponse<Any>>

    // ── Submitted Summary ────────────────────────────────────────────
    @GET("evaluations/submitted/summary")
    suspend fun getSubmittedSummary(): Response<ApiResponse<SubmittedSummary>>

    // ── Completed Forms ──────────────────────────────────────────────
    @GET("evaluations/completed")
    suspend fun getCompletedForms(
        @Query("archived") archived: Boolean? = null
    ): Response<ApiResponse<CompletedFormsEnvelope>>

    // ── My Results ───────────────────────────────────────────────────
    @POST("evaluations/completed/{evaluationId}/archive")
    suspend fun archiveCompletedForm(
        @Path("evaluationId") evaluationId: Long
    ): Response<ApiResponse<Any>>

    @POST("evaluations/completed/{evaluationId}/unarchive")
    suspend fun unarchiveCompletedForm(
        @Path("evaluationId") evaluationId: Long
    ): Response<ApiResponse<Any>>

    @DELETE("evaluations/completed/{evaluationId}")
    suspend fun deleteCompletedForm(
        @Path("evaluationId") evaluationId: Long
    ): Response<ApiResponse<Any>>

    @GET("evaluations/my-results")
    suspend fun getMyResults(
        @Query("archived") archived: Boolean = false
    ): Response<ApiResponse<MyResultsResponse>>

    @POST("evaluations/my-results/{evaluationId}/archive")
    suspend fun archiveMyResult(
        @Path("evaluationId") evaluationId: Long
    ): Response<ApiResponse<Any>>

    @POST("evaluations/my-results/{evaluationId}/unarchive")
    suspend fun unarchiveMyResult(
        @Path("evaluationId") evaluationId: Long
    ): Response<ApiResponse<Any>>

    // ── Created Evaluations (Facilitator) ────────────────────────────
    @GET("evaluations/{id}/results")
    suspend fun getEvaluationResults(
        @Path("id") id: Long
    ): Response<ApiResponse<EvaluationResultsResponse>>

    @GET("evaluations/{evaluationId}/results/{evaluateeId}/submissions")
    suspend fun getEvaluateeSubmissions(
        @Path("evaluationId") evaluationId: Long,
        @Path("evaluateeId") evaluateeId: Long
    ): Response<ApiResponse<EvaluateeSubmissionsResponse>>

    @GET("evaluations/created")
    suspend fun listCreatedEvaluations(
        @Query("archived") archived: Boolean = false
    ): Response<ApiResponse<CreatedEvaluationsResponse>>

    // ── Create / Update Evaluation (Facilitator) ──────────────────────
    @POST("evaluations")
    suspend fun createEvaluation(
        @Body request: CreateEvaluationRequest
    ): Response<ApiResponse<CreateEvaluationResponse>>

    @PUT("evaluations/{id}")
    suspend fun updateEvaluation(
        @Path("id") id: Long,
        @Body request: CreateEvaluationRequest
    ): Response<ApiResponse<CreateEvaluationResponse>>

    // ── User Search ──────────────────────────────────────────────────
    @GET("users")
    suspend fun searchUsers(
        @Query("q") query: String
    ): Response<ApiResponse<UserSearchResponse>>

    // ── Promote to Facilitator ───────────────────────────────────────
    @POST("auth/promote-to-facilitator")
    suspend fun promoteToFacilitator(): Response<ApiResponse<PromoteResponse>>

    // ── Notifications (GAP-10) ───────────────────────────────────────
    @GET("notifications")
    suspend fun listNotifications(): Response<ApiResponse<Map<String, List<NotificationItem>>>>

    @PUT("notifications/{id}/read")
    suspend fun markNotificationAsRead(@Path("id") id: Long): Response<ApiResponse<Any>>

    // ── Settings & Profile (GAP Parity) ──────────────────────────────
    @GET("settings/profile")
    suspend fun getProfile(): Response<ApiResponse<Map<String, UserResponse>>>

    @PUT("settings/profile")
    suspend fun updateProfile(
        @Body request: UpdateProfileRequest
    ): Response<ApiResponse<AuthResponse>>

    @PUT("settings/password")
    suspend fun changePassword(
        @Body request: ChangePasswordRequest
    ): Response<ApiResponse<Any>>

    @GET("notifications/preferences")
    suspend fun getPreferences(): Response<ApiResponse<NotificationPreferences>>

    @PUT("notifications/preferences")
    suspend fun updatePreferences(
        @Body request: NotificationPreferences
    ): Response<ApiResponse<NotificationPreferences>>
    @DELETE("evaluations/{id}")
    suspend fun deleteEvaluation(
        @Path("id") id: Long
    ): Response<ApiResponse<Any>>

    @POST("evaluations/{id}/extend-deadline")
    suspend fun extendDeadline(
        @Path("id") id: Long,
        @Body request: Map<String, String>
    ): Response<ApiResponse<Any>>

    @POST("evaluations/{id}/close-permanently")
    suspend fun closePermanently(
        @Path("id") id: Long
    ): Response<ApiResponse<Any>>
}
