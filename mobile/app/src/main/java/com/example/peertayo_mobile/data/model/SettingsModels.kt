package com.example.peertayo_mobile.data.model

data class ProfileResponse(val user: UserResponse?)

data class UpdateProfileRequest(val firstName: String, val lastName: String, val email: String)

data class ChangePasswordRequest(val currentPassword: String, val newPassword: String)

data class NotificationPreferences(
    val evaluationAssigned: Boolean = true,
    val deadlineReminder: Boolean = true,
    val resultsPublished: Boolean = true,
    val formCreated: Boolean = true,
    val submissionReceived: Boolean = true,
    val systemAnnouncements: Boolean = true
)
