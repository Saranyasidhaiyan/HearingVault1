package com.hearingvault.app

import com.hearingvault.app.data.model.AuthResponse
import com.hearingvault.app.data.model.HealthResponse
import com.hearingvault.app.data.model.MessageResponse
import com.hearingvault.app.data.model.RegisterResponse
import com.hearingvault.app.data.model.UserDto
import com.hearingvault.app.data.repository.ApiResult
import com.hearingvault.app.data.repository.AuthRepository
import com.hearingvault.app.ui.viewmodel.AuthViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class FakeAuthRepository : AuthRepository {
    private val _isLoggedIn = MutableStateFlow(false)
    override val isLoggedIn: StateFlow<Boolean> = _isLoggedIn

    private val _baseUrl = MutableStateFlow("http://10.0.2.2:8000/")
    override val baseUrl: StateFlow<String> = _baseUrl

    override suspend fun login(email: String, password: String): ApiResult<AuthResponse> {
        return if (email == "ok@example.com" && password == "password123") {
            _isLoggedIn.value = true
            ApiResult.Success(
                AuthResponse(
                    access = "access-token",
                    refresh = "refresh-token",
                    user = UserDto(id = 1, email = email, fullName = "Test User"),
                )
            )
        } else {
            ApiResult.Error("Invalid email or password.", code = 401)
        }
    }

    override suspend fun register(
        fullName: String,
        email: String,
        phoneNumber: String,
        password: String,
        passwordConfirm: String,
    ): ApiResult<RegisterResponse> = ApiResult.Success(
        RegisterResponse(
            verificationRequired = true,
            email = email.trim().lowercase(),
            message = "Verification code sent.",
        )
    )

    override suspend fun verifyEmailOtp(email: String, otp: String): ApiResult<AuthResponse> {
        return if (otp == "654321") {
            _isLoggedIn.value = true
            ApiResult.Success(
                AuthResponse(
                    access = "access-token",
                    refresh = "refresh-token",
                    user = UserDto(id = 1, email = email, fullName = "Test User", isEmailVerified = true),
                )
            )
        } else {
            ApiResult.Error("Incorrect verification code.", code = 400)
        }
    }

    override suspend fun resendEmailOtp(email: String): ApiResult<MessageResponse> =
        ApiResult.Success(MessageResponse("New code sent."))

    override suspend fun requestPasswordReset(email: String): ApiResult<MessageResponse> =
        ApiResult.Success(MessageResponse("If an account exists, a code has been sent."))

    override suspend fun confirmPasswordReset(
        email: String,
        otp: String,
        newPassword: String,
        confirmPassword: String,
    ): ApiResult<MessageResponse> = if (otp == "654321") {
        ApiResult.Success(MessageResponse("Password reset successfully."))
    } else {
        ApiResult.Error("Incorrect verification code.", code = 400)
    }

    override suspend fun logout() {
        _isLoggedIn.value = false
    }

    override suspend fun getProfile(): ApiResult<UserDto> =
        ApiResult.Success(UserDto(id = 1, email = "ok@example.com", fullName = "Test User"))

    override suspend fun updateProfile(
        fullName: String,
        phoneNumber: String,
        dateOfBirth: String?,
        preferredUnit: String,
    ): ApiResult<UserDto> = ApiResult.Success(
        UserDto(
            id = 1,
            email = "ok@example.com",
            fullName = fullName,
            phoneNumber = phoneNumber,
            dateOfBirth = dateOfBirth,
            preferredUnit = preferredUnit,
        )
    )

    override suspend fun changePassword(
        currentPassword: String,
        newPassword: String,
        confirmPassword: String,
    ): ApiResult<MessageResponse> = ApiResult.Success(MessageResponse("Updated"))

    override fun updateServerUrl(url: String) {
        _baseUrl.value = url
    }

    override suspend fun testConnection(): ApiResult<HealthResponse> =
        ApiResult.Success(HealthResponse("hearing-vault-api", "ok", "ok"))
}

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun login_withEmptyFields_setsValidationError() {
        val vm = AuthViewModel(FakeAuthRepository())
        var called = false
        vm.login("", "") { called = true }
        assertFalse(called)
        assertNotNull(vm.uiState.value.error)
    }

    @Test
    fun login_withValidCredentials_invokesSuccessCallback() = runTest {
        val repo = FakeAuthRepository()
        val vm = AuthViewModel(repo)
        var succeeded = false
        vm.login("ok@example.com", "password123") { succeeded = true }
        advanceUntilIdle()
        assertTrue(succeeded)
        assertTrue(repo.isLoggedIn.value)
        assertEquals(null, vm.uiState.value.error)
    }

    @Test
    fun login_withInvalidEmail_setsValidationError() {
        val vm = AuthViewModel(FakeAuthRepository())
        var succeeded = false
        vm.login("not-an-email", "password123") { succeeded = true }
        assertFalse(succeeded)
        assertEquals("Enter a valid email address.", vm.uiState.value.error)
    }

    @Test
    fun login_withIncorrectPassword_isRejectedAndClearsPassword() = runTest {
        val repo = FakeAuthRepository()
        val vm = AuthViewModel(repo)
        var succeeded = false
        vm.login("ok@example.com", "wrong-password") { succeeded = true }
        advanceUntilIdle()
        assertFalse(succeeded)
        assertFalse(repo.isLoggedIn.value)
        assertEquals("Invalid email or password.", vm.uiState.value.error)
        assertEquals(1, vm.uiState.value.clearPasswordTick)
    }

    @Test
    fun register_withInvalidPhone_setsError() {
        val vm = AuthViewModel(FakeAuthRepository())
        vm.register("Alex", "alex@example.com", "123", "password123", "password123") {}
        assertEquals("Enter a valid phone number (7–15 digits).", vm.uiState.value.error)
    }

    @Test
    fun register_withMismatchedPasswords_setsError() {
        val vm = AuthViewModel(FakeAuthRepository())
        vm.register("Alex", "alex@example.com", "+1 555 010 2040", "password123", "different") {}
        assertEquals("Passwords do not match.", vm.uiState.value.error)
    }

    @Test
    fun verifyEmailOtp_rejectsWrongFormatAndWrongCode() = runTest {
        val repo = FakeAuthRepository()
        val vm = AuthViewModel(repo)
        var verified = false

        vm.verifyEmailOtp("ok@example.com", "12") { verified = true }
        assertEquals("Enter the 6-digit verification code.", vm.uiState.value.error)

        vm.verifyEmailOtp("ok@example.com", "000000") { verified = true }
        advanceUntilIdle()
        assertFalse(verified)
        assertFalse(repo.isLoggedIn.value)
        assertEquals("Incorrect verification code.", vm.uiState.value.error)

        vm.verifyEmailOtp("ok@example.com", "654321") { verified = true }
        advanceUntilIdle()
        assertTrue(verified)
        assertTrue(repo.isLoggedIn.value)
    }

    @Test
    fun passwordReset_validatesOtpAndConfirmsWithValidCode() = runTest {
        val vm = AuthViewModel(FakeAuthRepository())
        var sentEmail = ""
        vm.requestPasswordReset("ok@example.com") { sentEmail = it }
        advanceUntilIdle()
        assertEquals("ok@example.com", sentEmail)

        var resetDone = false
        vm.confirmPasswordReset("ok@example.com", "654321", "newpass123", "newpass123") { resetDone = true }
        advanceUntilIdle()
        assertTrue(resetDone)
        assertEquals("Password reset successfully.", vm.uiState.value.infoMessage)
    }
}
