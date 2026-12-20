package ir.coffevista.vista_native.features.profile.ui.setup

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import ir.coffevista.vista_native.features.profile.settings.components.VistaSettingsGlassScaffold
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil.compose.AsyncImage
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.coffevista.vista_native.core.common.Outcome
import ir.coffevista.vista_native.core.designsystem.component.rememberBufferedTextState
import ir.coffevista.vista_native.core.model.session.AuthenticationState
import ir.coffevista.vista_native.core.model.session.AuthenticationStateProvider
import ir.coffevista.vista_native.core.security.SessionStore
import ir.coffevista.vista_native.features.profile.data.OwnProfileRepository
import ir.coffevista.vista_native.features.profile.data.ProfileAvatarUploader
import ir.coffevista.vista_native.features.profile.data.ProfileUpdateRequestDto
import ir.coffevista.vista_native.features.profile.ui.components.JalaliDatePickerDialog
import ir.coffevista.vista_native.features.profile.ui.components.gregorianIsoToJalaliDisplay
import ir.coffevista.vista_native.features.profile.ui.components.jalaliToGregorianIso
import ir.coffevista.vista_native.features.profile.ui.components.normalizeDigits
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SetupUiState(
    val username: String = "",
    val fullName: String = "",
    val bio: String = "",
    val birthDate: String = "",
    val gender: String = "prefer_not_to_say",
    val email: String = "",
    val phoneNumber: String = "",
    val websiteUrl: String = "",
    val maritalStatus: String = "prefer_not_to_say",
    val avatarUri: Uri? = null,
    val isSaving: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class ProfileSetupViewModel @Inject constructor(
    private val ownProfileRepository: OwnProfileRepository,
    private val avatarUploader: ProfileAvatarUploader,
    private val authenticationStateProvider: AuthenticationStateProvider,
    private val sessionStore: SessionStore,
) : ViewModel() {
    private val mutableState = MutableStateFlow(SetupUiState())
    val state: StateFlow<SetupUiState> = mutableState.asStateFlow()

    init {
        viewModelScope.launch {
            val userId = (authenticationStateProvider.state.value as? AuthenticationState.SignedIn)
                ?.context
                ?.userId
                ?: return@launch
            ownProfileRepository.fetchAndCacheOwnProfile(userId)
            ownProfileRepository.getOwnProfileFlow(userId).first()?.let { profile ->
                mutableState.update {
                    it.copy(
                        username = profile.username.orEmpty(),
                        fullName = profile.fullName,
                        bio = profile.bio.orEmpty(),
                        birthDate = profile.birthDate
                            ?.let(::gregorianIsoToJalaliDisplay)
                            .orEmpty(),
                        gender = profile.gender.orEmpty().ifBlank { "prefer_not_to_say" },
                        email = profile.email.orEmpty(),
                        phoneNumber = profile.phoneNumber.orEmpty(),
                        websiteUrl = profile.websiteUrl.orEmpty(),
                        maritalStatus = profile.maritalStatus.orEmpty().ifBlank { "prefer_not_to_say" },
                    )
                }
            }
        }
    }

    fun change(transform: (SetupUiState) -> SetupUiState) = mutableState.update { transform(it).copy(error = null) }

    fun complete(onCompleted: () -> Unit) {
        val draft = state.value
        val userId = (authenticationStateProvider.state.value as? AuthenticationState.SignedIn)?.context?.userId
        val fullName = draft.fullName.trim()
        val username = draft.username.normalizeDigits().trim().lowercase()
        val birthDate = jalaliToGregorianIso(draft.birthDate)
        val validationError = when {
            fullName.length < 2 -> "نام و نام خانوادگی حداقل ۲ حرف باشد"
            !USERNAME.matches(username) || username.contains("..") || username.endsWith(".") || PHONE_09.matches(username) ->
                "نام کاربری را با حروف انگلیسی، عدد یا _ (حداقل ۳ کاراکتر، بدون فاصله) وارد کنید"
            birthDate == null -> "لطفاً تاریخ تولد شمسی را انتخاب کنید"
            else -> null
        }
        if (validationError != null) {
            mutableState.update { it.copy(error = validationError) }
            return
        }
        if (userId.isNullOrBlank() || draft.isSaving) return
        val gender = draft.gender.ifBlank { "prefer_not_to_say" }
        viewModelScope.launch {
            mutableState.update { it.copy(isSaving = true, error = null) }
            when (val result = ownProfileRepository.updateOwnProfile(
                ProfileUpdateRequestDto(
                    username = username,
                    fullName = fullName,
                    bio = draft.bio.trim(),
                    email = draft.email,
                    phoneNumber = draft.phoneNumber,
                    websiteUrl = draft.websiteUrl,
                    birthDate = birthDate!!,
                    gender = gender,
                    maritalStatus = draft.maritalStatus,
                    showEmail = false,
                    showBirthDate = false,
                    showGender = false,
                    showMaritalStatus = false,
                ),
            )) {
                is Outcome.Failure -> mutableState.update { it.copy(isSaving = false, error = result.error.messageFa) }
                is Outcome.Success -> {
                    // Best-effort avatar upload after profile save so media hiccups never trap signup.
                    draft.avatarUri?.let { uri ->
                        runCatching { avatarUploader.upload(userId, uri) }
                            .getOrNull()
                            ?.url
                            ?.let { url -> ownProfileRepository.updateAvatar(url) }
                    }
                    sessionStore.markProfileCompleted()
                    mutableState.update { it.copy(isSaving = false) }
                    onCompleted()
                }
            }
        }
    }

    private companion object {
        val USERNAME = Regex("[a-z0-9_][a-z0-9._]{2,29}")
        val PHONE_09 = Regex("09\\d{9}")
    }
}

@Composable
fun ProfileSetupWizardScreen(onCompleted: () -> Unit) {
    val viewModel: ProfileSetupViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    var isBirthDatePickerVisible by rememberSaveable { mutableStateOf(false) }
    var showInAppAvatarPicker by remember { mutableStateOf(false) }
    var showOptionalFields by rememberSaveable { mutableStateOf(false) }

    if (showInAppAvatarPicker) {
        ir.coffevista.vista_native.core.designsystem.component.VistaInAppMediaPickerBottomSheet(
            mode = ir.coffevista.vista_native.core.designsystem.component.VistaInAppPickerMode.IMAGE_SINGLE,
            title = "انتخاب آواتار",
            onDismiss = { showInAppAvatarPicker = false },
            onSingleSelected = { uri ->
                viewModel.change { it.copy(avatarUri = uri) }
            },
        )
    }

    val scrollState = rememberScrollState()
    VistaSettingsGlassScaffold(
        title = "تکمیل ثبت‌نام",
        subtitle = "فقط یک قدم تا ورود به ویستا",
        onBack = null,
        scrollableState = scrollState,
        layoutDirection = LayoutDirection.Rtl,
    ) { topPadding, bottomPadding, _ ->
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(PaddingValues(top = topPadding + 10.dp, bottom = bottomPadding, start = 20.dp, end = 20.dp)),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("پروفایل سریع شما", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            val (bufferedFullName, onFullNameChange) = rememberBufferedTextState(
                externalValue = state.fullName,
                onValueChange = { value -> viewModel.change { it.copy(fullName = value) } },
            )
            OutlinedTextField(
                value = bufferedFullName,
                onValueChange = onFullNameChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("نام و نام خانوادگی") },
                singleLine = true,
            )
            val (bufferedUsername, onUsernameChange) = rememberBufferedTextState(
                externalValue = state.username,
                onValueChange = { value -> viewModel.change { it.copy(username = value) } },
            )
            OutlinedTextField(
                value = bufferedUsername,
                onValueChange = onUsernameChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("نام کاربری (انگلیسی)") },
                supportingText = { Text("فقط حروف انگلیسی، عدد یا _ (حداقل ۳ کاراکتر، مثلاً ali_reza)") },
                singleLine = true,
            )
            OutlinedButton(
                onClick = { isBirthDatePickerVisible = true },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = state.birthDate.ifBlank { "انتخاب تاریخ تولد شمسی" },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            OutlinedButton(
                onClick = { showOptionalFields = !showOptionalFields },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (showOptionalFields) "بستن اطلاعات اختیاری" else "اطلاعات اختیاری (جنسیت، بیو، آواتار)")
            }
            if (showOptionalFields) {
                listOf("male" to "مرد", "female" to "زن", "prefer_not_to_say" to "ترجیح می‌دهم نگویم").forEach { (value, label) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = state.gender == value, onClick = { viewModel.change { it.copy(gender = value) } })
                        Text(label)
                    }
                }
                val (bufferedBio, onBioChange) = rememberBufferedTextState(
                    externalValue = state.bio,
                    onValueChange = { value -> viewModel.change { it.copy(bio = value) } },
                )
                OutlinedTextField(
                    value = bufferedBio,
                    onValueChange = onBioChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("بیو (اختیاری)") },
                    minLines = 2,
                )
                state.avatarUri?.let {
                    AsyncImage(model = it, contentDescription = "آواتار انتخاب‌شده", modifier = Modifier.height(120.dp).fillMaxWidth())
                }
                OutlinedButton(
                    onClick = { showInAppAvatarPicker = true },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("انتخاب آواتار (اختیاری)")
                }
            }
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Button(
                onClick = { viewModel.complete(onCompleted) },
                enabled = !state.isSaving,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (state.isSaving) {
                    CircularProgressIndicator(modifier = Modifier.height(20.dp), color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Text("ورود به ویستا")
                }
            }
            Spacer(Modifier.height(12.dp))
        }
        if (isBirthDatePickerVisible) {
            JalaliDatePickerDialog(
                initialValue = state.birthDate,
                onDismissRequest = { isBirthDatePickerVisible = false },
                onDateSelected = { date ->
                    viewModel.change { it.copy(birthDate = date.displayValue) }
                    isBirthDatePickerVisible = false
                },
            )
        }
    }
}
