package ir.coffevista.vista_native.features.profile.settings.privacy

import androidx.fragment.app.FragmentActivity
import ir.coffevista.vista_native.core.datastore.PrivacySettingsCache
import ir.coffevista.vista_native.core.datastore.PrivacySettingsSnapshot
import ir.coffevista.vista_native.core.model.auth.AuthPayload
import ir.coffevista.vista_native.core.security.BiometricAuthenticator
import ir.coffevista.vista_native.core.security.BiometricAvailability
import ir.coffevista.vista_native.core.security.SessionStore
import ir.coffevista.vista_native.core.security.StoredSession
import ir.coffevista.vista_native.features.profile.ui.FakeAuthenticationStateProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response

@OptIn(ExperimentalCoroutinesApi::class)
class PrivacySettingsViewModelTest {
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
    fun remove2FA_parsesTwoFAMessageDtoWithNonBooleanMessageField() {
        val json = Json { ignoreUnknownKeys = true }
        val dto = json.decodeFromString<TwoFAMessageDto>(
            """{"success":true,"message":"رمز عبور دومرحله‌ای حذف شد"}""",
        )
        assertTrue(dto.success)
        assertEquals("رمز عبور دومرحله‌ای حذف شد", dto.message)
    }

    @Test
    fun remove2FA_treatsSuccessFalseOnHttp200AsError() = runTest {
        val vm = createViewModel(
            removeResponse = Response.success(TwoFAMessageDto(success = false, message = "wrong password")),
        )
        testDispatcher.scheduler.advanceUntilIdle()

        var succeeded = false
        var errored: String? = null
        vm.remove2FA(
            currentPassword = "bad",
            onSuccess = { succeeded = true },
            onError = { errored = it },
        )
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(succeeded)
        assertNotNull(errored)
        assertEquals(errored, vm.uiState.value.errorMessage)
    }

    @Test
    fun remove2FA_succeedsWhenHttp200AndSuccessTrue() = runTest {
        val vm = createViewModel(
            removeResponse = Response.success(TwoFAMessageDto(success = true, message = "removed")),
        )
        testDispatcher.scheduler.advanceUntilIdle()

        var succeeded = false
        var errored: String? = null
        vm.remove2FA(
            currentPassword = "good",
            onSuccess = { succeeded = true },
            onError = { errored = it },
        )
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(succeeded)
        assertEquals(null, errored)
    }

    private fun createViewModel(removeResponse: Response<TwoFAMessageDto>): PrivacySettingsViewModel {
        val fakePrivacyApi = object : PrivacySettingsApi {
            override suspend fun getSettings(): Response<PrivacySettingsDto> = Response.success(PrivacySettingsDto())
            override suspend fun updateSettings(settings: PrivacySettingsDto): Response<Unit> = Response.success(Unit)
            override suspend fun updatePrivateAccount(request: PrivateAccountRequestDto): Response<Unit> = Response.success(Unit)
            override suspend fun getStorySettings(): Response<StorySettingsDto> = Response.success(StorySettingsDto())
            override suspend fun updateStorySettings(settings: StorySettingsDto): Response<Unit> = Response.success(Unit)
            override suspend fun requestAccountDeletionOtp(request: RequestAccountDeletionOtpDto) =
                Response.success(AccountDeletionOtpResponseDto())
            override suspend fun confirmAccountDeletion(request: ConfirmAccountDeletionDto) =
                Response.success(ConfirmAccountDeletionResponseDto())
            override suspend fun remove2FA(request: Remove2FADto): Response<TwoFAMessageDto> = removeResponse
            override suspend fun sendEmailVerification(request: SendEmailVerificationDto) =
                Response.success(SendEmailVerificationResponseDto())
            override suspend fun verifyEmail(request: VerifyEmailDto) =
                Response.success(VerifyEmailResponseDto())
        }
        val fakeTwoFactorApi = object : TwoFactorApi {
            override suspend fun getStatus() = Response.success(TwoFAStatusDto())
            override suspend fun setupOrUpdate(body: TwoFASetupRequestDto) = Response.success(TwoFASetupResponseDto())
            override suspend fun confirmEmail(body: TwoFAConfirmEmailRequestDto) = Response.success(TwoFASetupResponseDto())
            override suspend fun resendEmail() = Response.success(TwoFASetupResponseDto())
            override suspend fun abortSetup() = Response.success(TwoFAStatusDto())
            override suspend fun updateHint(body: TwoFAUpdateHintRequestDto) = Response.success(TwoFAStatusDto())
            override suspend fun changeRecoveryEmail(body: TwoFAChangeEmailRequestDto) = Response.success(TwoFASetupResponseDto())
            override suspend fun remove(body: Remove2FADto) = Response.success(TwoFAMessageDto())
            override suspend fun cancelPendingReset() = Response.success(TwoFAStatusDto())
        }
        val fakeCache = object : PrivacySettingsCache {
            override suspend fun read(ownerId: String): PrivacySettingsSnapshot? = null
            override suspend fun write(ownerId: String, snapshot: PrivacySettingsSnapshot) = Unit
        }
        val fakeSessionStore = object : SessionStore {
            override fun read(): StoredSession? = null
            override fun save(payload: AuthPayload) = Unit
            override fun markPasswordConfigured() = Unit
            override fun markProfileCompleted() = Unit
            override fun isBiometricEnabled(): Boolean = false
            override fun setBiometricEnabled(enabled: Boolean) = Unit
            override fun clear() = Unit
        }
        val fakeBiometric = object : BiometricAuthenticator {
            override fun availability(): BiometricAvailability = BiometricAvailability.UNAVAILABLE
            override fun authenticate(activity: FragmentActivity, onResult: (Boolean) -> Unit) = onResult(false)
        }
        return PrivacySettingsViewModel(
            api = fakePrivacyApi,
            twoFactorApi = fakeTwoFactorApi,
            cache = fakeCache,
            authenticationStateProvider = FakeAuthenticationStateProvider(),
            sessionStore = fakeSessionStore,
            biometricAuthenticator = fakeBiometric,
        )
    }
}
