package com.hearingvault.app

import android.net.Uri
import com.hearingvault.app.data.model.AppointmentBriefDto
import com.hearingvault.app.data.model.AppointmentRequest
import com.hearingvault.app.data.model.AudiogramComparisonDto
import com.hearingvault.app.data.model.AudiogramDto
import com.hearingvault.app.data.model.AudiogramRequest
import com.hearingvault.app.data.model.AuthResponse
import com.hearingvault.app.data.model.ClinicalDocumentDto
import com.hearingvault.app.data.model.DashboardSummaryDto
import com.hearingvault.app.data.model.EyeCareRecordDto
import com.hearingvault.app.data.model.EyeCareRecordRequest
import com.hearingvault.app.data.model.HealthResponse
import com.hearingvault.app.data.model.HearingDeviceDto
import com.hearingvault.app.data.model.HearingDeviceRequest
import com.hearingvault.app.data.model.ListeningLogDto
import com.hearingvault.app.data.model.ListeningLogRequest
import com.hearingvault.app.data.model.MessageResponse
import com.hearingvault.app.data.model.RegisterResponse
import com.hearingvault.app.data.model.UserDto
import com.hearingvault.app.data.repository.ApiResult
import com.hearingvault.app.data.repository.AuthRepository
import com.hearingvault.app.data.repository.VaultRepository
import com.hearingvault.app.ui.viewmodel.AudiogramViewModel
import com.hearingvault.app.ui.viewmodel.CareViewModel
import com.hearingvault.app.ui.viewmodel.HomeViewModel
import com.hearingvault.app.ui.viewmodel.ProfileViewModel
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

private class MultiUserFakeAuthRepo : AuthRepository {
    private val _isLoggedIn = MutableStateFlow(false)
    override val isLoggedIn: StateFlow<Boolean> = _isLoggedIn
    override val baseUrl: StateFlow<String> = MutableStateFlow("http://10.0.2.2:8000/")

    var activeUser: UserDto? = null
    var cacheClears = 0

    override suspend fun login(email: String, password: String): ApiResult<AuthResponse> {
        val user = when (email.lowercase()) {
            "alice@example.com" -> UserDto(id = 1, email = "alice@example.com", fullName = "Alice Vance")
            "bob@example.com" -> UserDto(id = 2, email = "bob@example.com", fullName = "Bob Chen")
            else -> return ApiResult.Error("Invalid email or password.", code = 401)
        }
        activeUser = user
        _isLoggedIn.value = true
        return ApiResult.Success(AuthResponse("token-${user.id}", "refresh-${user.id}", user))
    }

    override suspend fun register(
        fullName: String,
        email: String,
        phoneNumber: String,
        password: String,
        passwordConfirm: String,
    ): ApiResult<RegisterResponse> = ApiResult.Success(
        RegisterResponse(verificationRequired = true, email = email, message = "OTP sent")
    )

    override suspend fun verifyEmailOtp(email: String, otp: String): ApiResult<AuthResponse> =
        login(email, "pw")

    override suspend fun resendEmailOtp(email: String): ApiResult<MessageResponse> =
        ApiResult.Success(MessageResponse("Sent"))

    override suspend fun requestPasswordReset(email: String): ApiResult<MessageResponse> =
        ApiResult.Success(MessageResponse("Sent"))

    override suspend fun confirmPasswordReset(
        email: String,
        otp: String,
        newPassword: String,
        confirmPassword: String,
    ): ApiResult<MessageResponse> = ApiResult.Success(MessageResponse("Reset"))

    override suspend fun logout() {
        cacheClears++
        activeUser = null
        _isLoggedIn.value = false
    }

    override suspend fun getProfile(): ApiResult<UserDto> =
        activeUser?.let { ApiResult.Success(it) } ?: ApiResult.Error("Unauthorized", 401)

    override suspend fun updateProfile(fullName: String, phoneNumber: String, dateOfBirth: String?, preferredUnit: String) =
        getProfile()

    override suspend fun changePassword(currentPassword: String, newPassword: String, confirmPassword: String) =
        ApiResult.Success(MessageResponse("Updated"))

    override fun updateServerUrl(url: String) {}
    override suspend fun testConnection() = ApiResult.Success(HealthResponse("api", "ok", "ok"))
}

private class MultiUserFakeVaultRepo(private val authRepo: MultiUserFakeAuthRepo) : VaultRepository {
    private val audiogramsByUser = mapOf(
        1 to listOf(AudiogramDto(id = 10, title = "Alice Private Test", testDate = "2026-10-01")),
        2 to listOf(AudiogramDto(id = 20, title = "Bob Private Test", testDate = "2026-11-01")),
    )
    private val devicesByUser = mapOf(
        1 to listOf(HearingDeviceDto(id = 100, name = "Alice Aid")),
        2 to emptyList(),
    )

    var shouldFailDevicesForNextCall = false

    override suspend fun getSummary(): ApiResult<DashboardSummaryDto> {
        val uid = authRepo.activeUser?.id ?: return ApiResult.Error("Unauthorized", 401)
        val recs = audiogramsByUser[uid].orEmpty()
        return ApiResult.Success(
            DashboardSummaryDto(
                totalAudiograms = recs.size,
                activeDevices = devicesByUser[uid].orEmpty().size,
            )
        )
    }

    override suspend fun getAudiograms(search: String?, severity: String?): ApiResult<List<AudiogramDto>> {
        val uid = authRepo.activeUser?.id ?: return ApiResult.Error("Unauthorized", 401)
        return ApiResult.Success(audiogramsByUser[uid].orEmpty())
    }

    override suspend fun getAudiogram(id: Int) = ApiResult.Error("Not found", 404)
    override suspend fun createAudiogram(request: AudiogramRequest) = ApiResult.Error("Unused")
    override suspend fun updateAudiogram(id: Int, request: AudiogramRequest) = ApiResult.Error("Unused")
    override suspend fun deleteAudiogram(id: Int) = ApiResult.Success(Unit)
    override suspend fun compareAudiograms(baseId: Int, otherId: Int): ApiResult<AudiogramComparisonDto> =
        ApiResult.Error("Not found", 404)

    override suspend fun getDevices(): ApiResult<List<HearingDeviceDto>> {
        if (shouldFailDevicesForNextCall) return ApiResult.Error("Network error")
        val uid = authRepo.activeUser?.id ?: return ApiResult.Error("Unauthorized", 401)
        return ApiResult.Success(devicesByUser[uid].orEmpty())
    }

    override suspend fun createDevice(request: HearingDeviceRequest) = ApiResult.Error("Unused")
    override suspend fun updateDevice(id: Int, request: HearingDeviceRequest) = ApiResult.Error("Unused")
    override suspend fun deleteDevice(id: Int) = ApiResult.Success(Unit)

    override suspend fun getLogs(): ApiResult<List<ListeningLogDto>> = ApiResult.Success(emptyList())
    override suspend fun createLog(request: ListeningLogRequest) = ApiResult.Error("Unused")
    override suspend fun updateLog(id: Int, request: ListeningLogRequest) = ApiResult.Error("Unused")
    override suspend fun deleteLog(id: Int) = ApiResult.Success(Unit)

    override suspend fun getDocuments(): ApiResult<List<ClinicalDocumentDto>> = ApiResult.Success(emptyList())
    override suspend fun uploadDocument(
        title: String,
        docType: String,
        documentDate: String,
        notes: String,
        audiogramId: Int?,
        uri: Uri,
    ) = ApiResult.Error("Unused")

    override suspend fun deleteDocument(id: Int) = ApiResult.Success(Unit)
    override suspend fun downloadDocumentToCache(doc: ClinicalDocumentDto): ApiResult<File> =
        ApiResult.Error("Unused")

    override fun clearCachedDocuments() {}

    override suspend fun getEyeCareRecords(): ApiResult<List<EyeCareRecordDto>> = ApiResult.Success(emptyList())
    override suspend fun createEyeCareRecord(request: EyeCareRecordRequest) = ApiResult.Error("Unused")
    override suspend fun updateEyeCareRecord(id: Int, request: EyeCareRecordRequest) = ApiResult.Error("Unused")
    override suspend fun deleteEyeCareRecord(id: Int) = ApiResult.Success(Unit)

    override suspend fun getAppointments(status: String?): ApiResult<List<AppointmentBriefDto>> = ApiResult.Success(emptyList())
    override suspend fun createAppointment(request: AppointmentRequest) = ApiResult.Error("Unused")
    override suspend fun updateAppointment(id: Int, request: AppointmentRequest) = ApiResult.Error("Unused")
    override suspend fun deleteAppointment(id: Int) = ApiResult.Success(Unit)
}

@OptIn(ExperimentalCoroutinesApi::class)
class MultiUserIsolationTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun switchingUsers_clearsAllPreviousUserStateAndNeverLeaksData() = runTest {
        val authRepo = MultiUserFakeAuthRepo()
        val vaultRepo = MultiUserFakeVaultRepo(authRepo)

        // Login as Alice (User 1)
        authRepo.login("alice@example.com", "pw")
        val homeVm = HomeViewModel(vaultRepo, authRepo)
        val audiogramVm = AudiogramViewModel(vaultRepo)
        val careVm = CareViewModel(vaultRepo)
        val profileVm = ProfileViewModel(authRepo)
        audiogramVm.loadList()
        careVm.refreshAll()
        advanceUntilIdle()

        assertEquals("Alice", homeVm.uiState.value.userName)
        assertEquals(listOf("Alice Private Test"), audiogramVm.uiState.value.items.map { it.title })
        assertEquals(listOf("Alice Aid"), careVm.uiState.value.devices.map { it.name })
        assertEquals("alice@example.com", profileVm.uiState.value.user?.email)

        // Logout Alice -> wipe memory & cache
        authRepo.logout()
        homeVm.resetState()
        audiogramVm.resetState()
        careVm.resetState()
        profileVm.resetState()

        assertEquals(1, authRepo.cacheClears)
        assertEquals("", homeVm.uiState.value.userName)
        assertNull(homeVm.uiState.value.summary)
        assertTrue(audiogramVm.uiState.value.items.isEmpty())
        assertTrue(careVm.uiState.value.devices.isEmpty())
        assertNull(profileVm.uiState.value.user)

        // Login as Bob (User 2), even with a network error on devices endpoint
        authRepo.login("bob@example.com", "pw")
        vaultRepo.shouldFailDevicesForNextCall = true
        homeVm.refresh()
        audiogramVm.loadList()
        careVm.refreshAll()
        profileVm.loadProfile()
        advanceUntilIdle()

        assertEquals("Bob", homeVm.uiState.value.userName)
        assertEquals(listOf("Bob Private Test"), audiogramVm.uiState.value.items.map { it.title })
        // Must NEVER retain Alice's device on error
        assertTrue(careVm.uiState.value.devices.isEmpty())
        assertEquals("bob@example.com", profileVm.uiState.value.user?.email)
    }
}
