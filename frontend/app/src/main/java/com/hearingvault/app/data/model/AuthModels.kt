package com.hearingvault.app.data.model

import com.google.gson.annotations.SerializedName

data class PaginatedResponse<T>(
    val count: Int,
    val next: String?,
    val previous: String?,
    val results: List<T>,
)

data class HealthResponse(
    val service: String,
    val status: String,
    val database: String,
)

data class ApiErrorResponse(
    @SerializedName("status_code") val statusCode: Int? = null,
    val message: String? = null,
    val detail: String? = null,
)

data class UserDto(
    val id: Int,
    val email: String,
    @SerializedName("full_name") val fullName: String,
    @SerializedName("phone_number") val phoneNumber: String = "",
    @SerializedName("date_of_birth") val dateOfBirth: String? = null,
    @SerializedName("preferred_unit") val preferredUnit: String = "db_hl",
    @SerializedName("is_email_verified") val isEmailVerified: Boolean = false,
    @SerializedName("created_at") val createdAt: String? = null,
    @SerializedName("updated_at") val updatedAt: String? = null,
)

data class RegisterResponse(
    @SerializedName("verification_required") val verificationRequired: Boolean = true,
    val email: String,
    val message: String = "",
    val user: UserDto? = null,
)

data class VerifyEmailOtpRequest(
    val email: String,
    val otp: String,
)

data class EmailOnlyRequest(
    val email: String,
)

data class PasswordResetConfirmRequest(
    val email: String,
    val otp: String,
    @SerializedName("new_password") val newPassword: String,
    @SerializedName("new_password_confirm") val newPasswordConfirm: String,
)

data class AuthResponse(
    val access: String,
    val refresh: String,
    val user: UserDto,
)

data class TokenRefreshResponse(
    val access: String,
    val refresh: String? = null,
)

data class LoginRequest(
    val email: String,
    val password: String,
)

data class RegisterRequest(
    val email: String,
    @SerializedName("full_name") val fullName: String,
    @SerializedName("phone_number") val phoneNumber: String,
    val password: String,
    @SerializedName("password_confirm") val passwordConfirm: String,
)

data class RefreshRequest(
    val refresh: String,
)

data class UpdateProfileRequest(
    @SerializedName("full_name") val fullName: String,
    @SerializedName("phone_number") val phoneNumber: String = "",
    @SerializedName("date_of_birth") val dateOfBirth: String? = null,
    @SerializedName("preferred_unit") val preferredUnit: String = "db_hl",
)

data class ChangePasswordRequest(
    @SerializedName("current_password") val currentPassword: String,
    @SerializedName("new_password") val newPassword: String,
    @SerializedName("new_password_confirm") val newPasswordConfirm: String,
)

data class MessageResponse(
    val message: String,
)
