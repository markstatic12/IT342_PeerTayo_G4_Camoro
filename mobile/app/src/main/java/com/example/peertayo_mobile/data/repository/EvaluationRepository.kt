package com.example.peertayo_mobile.data.repository

import com.example.peertayo_mobile.data.api.EvaluationApi
import com.example.peertayo_mobile.data.model.*

class EvaluationRepository(private val api: EvaluationApi) {

    suspend fun listPendingEvaluations(): Result<List<PendingEvaluation>> = runCatching {
        val response = api.listPendingEvaluations()
        if (response.isSuccessful) {
            response.body()?.data?.evaluations ?: emptyList()
        } else {
            throw Exception("Failed to load pending evaluations")
        }
    }

    suspend fun submitEvaluation(id: Long, request: SubmitEvaluationRequest): Result<Unit> = runCatching {
        val response = api.submitEvaluation(id, request)
        if (!response.isSuccessful) {
            throw Exception(parseError(response.errorBody()) ?: "Failed to submit evaluation")
        }
    }

    suspend fun getSubmittedSummary(): Result<SubmittedSummary> = runCatching {
        val response = api.getSubmittedSummary()
        if (response.isSuccessful) {
            response.body()?.data ?: SubmittedSummary(0, 0)
        } else {
            throw Exception("Failed to load summary")
        }
    }

    suspend fun getCompletedForms(): Result<CompletedFormsResponse> = runCatching {
        val response = api.getCompletedForms()
        if (response.isSuccessful) {
            response.body()?.data?.completed ?: CompletedFormsResponse(forms = emptyList())
        } else {
            throw Exception("Failed to load completed forms")
        }
    }

    suspend fun archiveCompletedForm(evaluationId: Long): Result<Unit> = runCatching {
        val response = api.archiveCompletedForm(evaluationId)
        if (!response.isSuccessful) {
            throw Exception(parseError(response.errorBody()) ?: "Failed to archive completed form")
        }
    }

    suspend fun unarchiveCompletedForm(evaluationId: Long): Result<Unit> = runCatching {
        val response = api.unarchiveCompletedForm(evaluationId)
        if (!response.isSuccessful) {
            throw Exception(parseError(response.errorBody()) ?: "Failed to unarchive completed form")
        }
    }

    suspend fun deleteCompletedForm(evaluationId: Long): Result<Unit> = runCatching {
        val response = api.deleteCompletedForm(evaluationId)
        if (!response.isSuccessful) {
            throw Exception(parseError(response.errorBody()) ?: "Failed to delete completed form")
        }
    }

    suspend fun getMyResults(): Result<MyResults?> = runCatching {
        val response = api.getMyResults()
        if (response.isSuccessful) {
            response.body()?.data?.results
        } else {
            throw Exception("Failed to load results")
        }
    }

    suspend fun archiveMyResult(evaluationId: Long): Result<Unit> = runCatching {
        val response = api.archiveMyResult(evaluationId)
        if (!response.isSuccessful) {
            throw Exception(parseError(response.errorBody()) ?: "Failed to archive result")
        }
    }

    suspend fun unarchiveMyResult(evaluationId: Long): Result<Unit> = runCatching {
        val response = api.unarchiveMyResult(evaluationId)
        if (!response.isSuccessful) {
            throw Exception(parseError(response.errorBody()) ?: "Failed to unarchive result")
        }
    }

    suspend fun listCreatedEvaluations(): Result<List<CreatedEvaluation>> = runCatching {
        val response = api.listCreatedEvaluations()
        if (response.isSuccessful) {
            response.body()?.data?.evaluations ?: emptyList()
        } else {
            throw Exception("Failed to load created evaluations")
        }
    }

    suspend fun getEvaluationResults(id: Long): Result<EvaluationResultsResponse?> = runCatching {
        val response = api.getEvaluationResults(id)
        if (response.isSuccessful) {
            response.body()?.data
        } else {
            throw Exception("Failed to load evaluation results")
        }
    }

    suspend fun getEvaluateeSubmissions(evaluationId: Long, evaluateeId: Long): Result<EvaluateeSubmissionsResponse?> = runCatching {
        val response = api.getEvaluateeSubmissions(evaluationId, evaluateeId)
        if (response.isSuccessful) {
            response.body()?.data
        } else {
            throw Exception("Failed to load evaluatee submissions")
        }
    }

    suspend fun createEvaluation(request: CreateEvaluationRequest): Result<CreatedEvaluation?> = runCatching {
        val response = api.createEvaluation(request)
        if (response.isSuccessful) {
            response.body()?.data?.evaluation
        } else {
            throw Exception("Failed to create evaluation")
        }
    }

    suspend fun updateEvaluation(id: Long, request: CreateEvaluationRequest): Result<CreatedEvaluation?> = runCatching {
        val response = api.updateEvaluation(id, request)
        if (response.isSuccessful) {
            response.body()?.data?.evaluation
        } else {
            throw Exception("Failed to update evaluation")
        }
    }

    suspend fun searchUsers(query: String): Result<List<UserResponse>> = runCatching {
        val response = api.searchUsers(query)
        if (response.isSuccessful) {
            response.body()?.data?.users ?: emptyList()
        } else {
            throw Exception("Failed to search users")
        }
    }

    suspend fun promoteToFacilitator(): Result<UserResponse?> = runCatching {
        val response = api.promoteToFacilitator()
        if (response.isSuccessful) {
            response.body()?.data?.user
        } else {
            throw Exception("Failed to promote to facilitator")
        }
    }

    suspend fun listNotifications(): Result<List<NotificationItem>> = runCatching {
        val response = api.listNotifications()
        if (response.isSuccessful) {
            response.body()?.data?.get("notifications") ?: emptyList()
        } else {
            throw Exception("Failed to load notifications")
        }
    }

    suspend fun markNotificationAsRead(id: Long): Result<Unit> = runCatching {
        val response = api.markNotificationAsRead(id)
        if (!response.isSuccessful) {
            throw Exception("Failed to mark notification as read")
        }
    }

    // ── Settings & Profile (GAP Parity) ──────────────────────────────
    suspend fun getProfile(): Result<UserResponse?> = runCatching {
        val response = api.getProfile()
        if (response.isSuccessful) {
            response.body()?.data?.get("user")
        } else {
            throw Exception("Failed to load profile")
        }
    }

    suspend fun updateProfile(request: UpdateProfileRequest): Result<AuthResponse?> = runCatching {
        val response = api.updateProfile(request)
        if (response.isSuccessful) {
            response.body()?.data
        } else {
            throw Exception("Failed to update profile")
        }
    }

    suspend fun changePassword(request: ChangePasswordRequest): Result<Unit> = runCatching {
        val response = api.changePassword(request)
        if (!response.isSuccessful) {
            throw Exception("Failed to change password")
        }
    }

    suspend fun getPreferences(): Result<NotificationPreferences?> = runCatching {
        val response = api.getPreferences()
        if (response.isSuccessful) {
            response.body()?.data
        } else {
            throw Exception("Failed to load preferences")
        }
    }

    suspend fun updatePreferences(request: NotificationPreferences): Result<Unit> = runCatching {
        val response = api.updatePreferences(request)
        if (!response.isSuccessful) {
            throw Exception("Failed to update preferences")
        }
    }

    suspend fun deleteEvaluation(id: Long): Result<Unit> = runCatching {
        val response = api.deleteEvaluation(id)
        if (!response.isSuccessful) {
            throw Exception("Failed to delete evaluation")
        }
    }

    suspend fun extendDeadline(id: Long, newDeadline: String): Result<Unit> = runCatching {
        val response = api.extendDeadline(id, mapOf("newDeadline" to newDeadline))
        if (!response.isSuccessful) {
            throw Exception("Failed to extend deadline")
        }
    }

    suspend fun closePermanently(id: Long): Result<Unit> = runCatching {
        val response = api.closePermanently(id)
        if (!response.isSuccessful) {
            throw Exception(parseError(response.errorBody()) ?: "Failed to close permanently")
        }
    }

    private fun parseError(errorBody: okhttp3.ResponseBody?): String? {
        return try {
            val json = errorBody?.string()
            val gson = com.google.gson.Gson()
            val apiResponse = gson.fromJson(json, ApiResponse::class.java)
            apiResponse.error?.message
        } catch (e: Exception) {
            null
        }
    }
}
