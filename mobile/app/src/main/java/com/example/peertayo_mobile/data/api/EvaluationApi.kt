package com.example.peertayo_mobile.data.api

import com.example.peertayo_mobile.data.model.*
import retrofit2.Response
import retrofit2.http.*

interface EvaluationApi {

    // ── To rate ──────────────────────────────────────────────────────
    @GET("evaluations/pending")
    suspend fun listPending(@Query("archived") archived: Boolean): Response<ApiResponse<PendingEvaluationsResponse>>

    @POST("evaluations/pending/{id}/archive")
    suspend fun archivePending(@Path("id") id: Long): Response<ApiResponse<Any>>

    @POST("evaluations/pending/{id}/unarchive")
    suspend fun unarchivePending(@Path("id") id: Long): Response<ApiResponse<Any>>

    @POST("evaluations/{assignmentId}/submit")
    suspend fun submit(@Path("assignmentId") assignmentId: Long, @Body request: SubmitEvaluationRequest): Response<ApiResponse<Any>>

    // ── Submitted ────────────────────────────────────────────────────
    @GET("evaluations/completed")
    suspend fun getCompleted(): Response<ApiResponse<CompletedFormsEnvelope>>

    @POST("evaluations/completed/{id}/archive")
    suspend fun archiveCompleted(@Path("id") id: Long): Response<ApiResponse<Any>>

    @POST("evaluations/completed/{id}/unarchive")
    suspend fun unarchiveCompleted(@Path("id") id: Long): Response<ApiResponse<Any>>

    @DELETE("evaluations/completed/{id}")
    suspend fun deleteCompleted(@Path("id") id: Long): Response<ApiResponse<Any>>

    // ── My results ───────────────────────────────────────────────────
    @GET("evaluations/my-results")
    suspend fun getMyResults(): Response<ApiResponse<MyResultsResponse>>

    @POST("evaluations/my-results/{id}/archive")
    suspend fun archiveMyResult(@Path("id") id: Long): Response<ApiResponse<Any>>

    @POST("evaluations/my-results/{id}/unarchive")
    suspend fun unarchiveMyResult(@Path("id") id: Long): Response<ApiResponse<Any>>

    // ── Forms this person made ───────────────────────────────────────
    @GET("evaluations/created")
    suspend fun listCreated(): Response<ApiResponse<CreatedEvaluationsResponse>>

    @GET("evaluations/{id}")
    suspend fun getEvaluation(@Path("id") id: Long): Response<ApiResponse<EvaluationResponse>>

    @GET("evaluations/{id}/participants")
    suspend fun getParticipants(@Path("id") id: Long): Response<ApiResponse<ParticipantsResponse>>

    @POST("evaluations")
    suspend fun createEvaluation(@Body request: CreateEvaluationRequest): Response<ApiResponse<EvaluationResponse>>

    @PUT("evaluations/{id}")
    suspend fun updateEvaluation(@Path("id") id: Long, @Body request: UpdateEvaluationRequest): Response<ApiResponse<EvaluationResponse>>

    @DELETE("evaluations/{id}")
    suspend fun deleteEvaluation(@Path("id") id: Long): Response<ApiResponse<Any>>

    @POST("evaluations/{id}/release-results")
    suspend fun releaseResults(@Path("id") id: Long): Response<ApiResponse<Any>>

    @POST("evaluations/{id}/extend-deadline")
    suspend fun extendDeadline(@Path("id") id: Long, @Body request: Map<String, String>): Response<ApiResponse<Any>>

    @POST("evaluations/{id}/close-permanently")
    suspend fun closePermanently(@Path("id") id: Long): Response<ApiResponse<Any>>

    @GET("evaluations/{id}/results")
    suspend fun getEvaluationResults(@Path("id") id: Long): Response<ApiResponse<EvaluationResultsResponse>>

    @GET("evaluations/{id}/results/{userId}/submissions")
    suspend fun getEvaluateeSubmissions(@Path("id") id: Long, @Path("userId") userId: Long): Response<ApiResponse<EvaluateeSubmissionsResponse>>

    // ── People, notifications, settings ──────────────────────────────
    @GET("users")
    suspend fun searchUsers(@Query("q") query: String): Response<ApiResponse<UserSearchResponse>>

    @GET("notifications")
    suspend fun listNotifications(): Response<ApiResponse<NotificationsResponse>>

    @PUT("notifications/{id}/read")
    suspend fun markNotificationAsRead(@Path("id") id: Long): Response<ApiResponse<Any>>

    @GET("notifications/preferences")
    suspend fun getPreferences(): Response<ApiResponse<NotificationPreferences>>

    @PUT("notifications/preferences")
    suspend fun updatePreferences(@Body request: NotificationPreferences): Response<ApiResponse<NotificationPreferences>>

    @GET("settings/profile")
    suspend fun getProfile(): Response<ApiResponse<ProfileResponse>>

    @PUT("settings/profile")
    suspend fun updateProfile(@Body request: UpdateProfileRequest): Response<ApiResponse<AuthResponse>>

    @PUT("settings/password")
    suspend fun changePassword(@Body request: ChangePasswordRequest): Response<ApiResponse<Any>>
}
