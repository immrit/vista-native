package ir.coffevista.vista_native.features.profile.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.navigation.compose.hiltViewModel
import ir.coffevista.vista_native.features.profile.settings.appearance.AppearanceSettingsViewModel
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import ir.coffevista.vista_native.core.database.profile.OwnProfileEntity
import ir.coffevista.vista_native.core.designsystem.component.VistaBadgeDot
import ir.coffevista.vista_native.core.designsystem.component.rememberVistaHaptics
import ir.coffevista.vista_native.core.designsystem.component.rememberVistaScreenColors
import ir.coffevista.vista_native.core.designsystem.motion.vistaPressScale
import ir.coffevista.vista_native.features.profile.settings.components.VistaChoiceOption
import ir.coffevista.vista_native.features.profile.settings.components.VistaSettingsChoiceBottomSheet
import ir.coffevista.vista_native.features.profile.settings.components.VistaSettingsDivider
import ir.coffevista.vista_native.features.profile.settings.components.VistaSettingsGlassScaffold
import ir.coffevista.vista_native.features.profile.settings.components.VistaSettingsGroup
import ir.coffevista.vista_native.features.profile.settings.components.VistaSettingsSection
import ir.coffevista.vista_native.features.profile.settings.components.VistaSettingsTile
import ir.coffevista.vista_native.features.profile.settings.notifications.rememberAppNotificationsEnabled

private data class SettingsCopy(
    val settings: String,
    val account: String,
    val privacySecurity: String,
    val notifications: String,
    val notificationsPermissionRequired: String,
    val language: String,
    val appearance: String,
    val dataStorage: String,
    val savedItems: String,
    val requestBlackTick: String,
    val requestBlackTickSubtitle: String,
    val changePassword: String,
    val termsAndConditions: String,
    val aboutVista: String,
    val logout: String,
    val logoutDialog: String,
    val selectLanguage: String,
    val cancel: String,
)

/** Settings-root strings copied from Flutter's app_fa/en/ar.arb catalogues. */
private fun settingsCopy(locale: String): SettingsCopy = when (locale) {
    "en" -> SettingsCopy(
        settings = "Settings", account = "Account", privacySecurity = "Privacy & Security",
        notifications = "Notifications",
        notificationsPermissionRequired = "Enable Android notification access",
        language = "Language", appearance = "Appearance",
        dataStorage = "Data & Storage", savedItems = "Saved Items",
        requestBlackTick = "Request Black Tick",
        requestBlackTickSubtitle = "For public figures, artists & official creators",
        changePassword = "Change Password", termsAndConditions = "Terms & Conditions",
        aboutVista = "About Vista", logout = "Log Out", logoutDialog = "Are you sure you want to log out?",
        selectLanguage = "Select Language", cancel = "Cancel",
    )
    "ar" -> SettingsCopy(
        settings = "الإعدادات", account = "الحساب", privacySecurity = "الخصوصية والأمان",
        notifications = "الإشعارات",
        notificationsPermissionRequired = "يلزم تفعيل إذن الإشعارات",
        language = "اللغة", appearance = "المظهر",
        dataStorage = "البيانات والتخزين", savedItems = "العناصر المحفوظة",
        requestBlackTick = "طلب العلامة السوداء",
        requestBlackTickSubtitle = "للشخصيات العامة والفنانين والعلامات الرسمية",
        changePassword = "تغيير كلمة المرور", termsAndConditions = "الشروط والأحكام",
        aboutVista = "حول فيستا", logout = "تسجيل الخروج", logoutDialog = "هل أنت متأكد أنك تريد تسجيل الخروج؟",
        selectLanguage = "اختر اللغة", cancel = "إلغاء",
    )
    else -> SettingsCopy(
        settings = "تنظیمات", account = "حساب کاربری", privacySecurity = "حریم خصوصی و امنیت",
        notifications = "اعلان‌ها",
        notificationsPermissionRequired = "دسترسی اعلان‌ها غیرفعال است",
        language = "زبان", appearance = "ظاهر",
        dataStorage = "داده و ذخیره‌سازی", savedItems = "ذخیره‌شده‌ها",
        requestBlackTick = "درخواست تیک مشکی",
        requestBlackTickSubtitle = "ویژه چهره‌های شاخص، هنرمندان، برندها و فعالان رسمی",
        changePassword = "تغییر گذرواژه", termsAndConditions = "قوانین و مقررات",
        aboutVista = "درباره ویستا", logout = "خروج از حساب", logoutDialog = "آیا برای خروج اطمینان دارید؟",
        selectLanguage = "انتخاب زبان", cancel = "لغو",
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    profile: OwnProfileEntity?,
    onBack: () -> Unit,
    onEditProfileClick: () -> Unit,
    onPremiumClick: () -> Unit,
    onAccountDetailsClick: () -> Unit,
    onPrivacySecurityClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onAppearanceClick: () -> Unit,
    onDataStorageClick: () -> Unit,
    onSavedPostsClick: () -> Unit,
    onChangePasswordClick: () -> Unit,
    onVerificationRequestClick: () -> Unit,
    onTermsClick: () -> Unit,
    onAboutClick: () -> Unit,
    onLogout: () -> Unit,
    appearanceViewModel: AppearanceSettingsViewModel = hiltViewModel(),
    modifier: Modifier = Modifier,
) {
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showLanguageSheet by remember { mutableStateOf(false) }
    val appearancePreferences by appearanceViewModel.preferences.collectAsStateWithLifecycle()
    val currentLanguage = appearancePreferences.locale
    val currentLanguageLabel = when (currentLanguage) {
        "en" -> "English"
        "ar" -> "العربية"
        else -> "فارسی"
    }
    val settingsLayoutDirection = if (currentLanguage == "en") LayoutDirection.Ltr else LayoutDirection.Rtl
    val copy = settingsCopy(currentLanguage)
    val context = LocalContext.current
    val notificationPermissionMissing = !rememberAppNotificationsEnabled()
    val installedVersion = remember(context) {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: "—"
    }

    val scrollState = rememberScrollState()
    val screenColors = rememberVistaScreenColors()
    val isDark = screenColors.isDark

    VistaSettingsGlassScaffold(
        title = copy.settings,
        onBack = onBack,
        showMiniPlayer = true,
        layoutDirection = settingsLayoutDirection,
        scrollableState = scrollState,
        modifier = modifier,
    ) { topContentPadding, bottomContentPadding, _ ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(top = topContentPadding, bottom = bottomContentPadding),
        ) {
            Spacer(modifier = Modifier.height(6.dp))

            // 1. Profile Card
            SettingsProfileCard(
                profile = profile,
                onClick = onEditProfileClick,
            )

            Spacer(modifier = Modifier.height(10.dp))

            // 2. Premium Status Card (Obsidian & Champagne Gold)
            SettingsPremiumCard(
                isPremium = profile?.subscriptionPlan == "premium" ||
                    (profile?.premiumDaysRemaining ?: 0) > 0,
                daysRemaining = profile?.premiumDaysRemaining ?: 0,
                onClick = onPremiumClick,
            )

            Spacer(modifier = Modifier.height(16.dp))

            VistaSettingsSection(title = copy.account)
            // 3. Settings Group 1 (Account & Preferences)
            VistaSettingsGroup {
                VistaSettingsTile(
                    icon = Icons.Outlined.Person,
                    iconColor = if (isDark) Color(0xFF56CCF2) else Color(0xFF0088CC),
                    title = copy.account,
                    onClick = onEditProfileClick,
                )
                VistaSettingsDivider()
                VistaSettingsTile(
                    icon = Icons.Outlined.Security,
                    iconColor = if (isDark) Color(0xFF34D399) else Color(0xFF059669),
                    title = copy.privacySecurity,
                    onClick = onPrivacySecurityClick,
                )
                VistaSettingsDivider()
                VistaSettingsTile(
                    icon = Icons.Outlined.Notifications,
                    iconColor = if (isDark) Color(0xFFF87171) else Color(0xFFDC2626),
                    title = copy.notifications,
                    subtitle = if (notificationPermissionMissing) copy.notificationsPermissionRequired else null,
                    trailing = if (notificationPermissionMissing) {
                        {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                VistaBadgeDot(size = 8.dp)
                                Spacer(Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        }
                    } else {
                        null
                    },
                    onClick = onNotificationsClick,
                )
                VistaSettingsDivider()
                VistaSettingsTile(
                    icon = Icons.Outlined.Language,
                    iconColor = if (isDark) Color(0xFFA78BFA) else Color(0xFF7C3AED),
                    title = copy.language,
                    trailing = {
                        Text(
                            text = currentLanguageLabel,
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    onClick = { showLanguageSheet = true },
                )
                VistaSettingsDivider()
                VistaSettingsTile(
                    icon = Icons.Outlined.Palette,
                    iconColor = if (isDark) Color(0xFF60A5FA) else Color(0xFF2563EB),
                    title = copy.appearance,
                    onClick = onAppearanceClick,
                )
                VistaSettingsDivider()
                VistaSettingsTile(
                    icon = Icons.Outlined.Storage,
                    iconColor = if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706),
                    title = copy.dataStorage,
                    onClick = onDataStorageClick,
                )
                VistaSettingsDivider()
                VistaSettingsTile(
                    icon = Icons.Outlined.BookmarkBorder,
                    iconColor = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7),
                    title = copy.savedItems,
                    onClick = onSavedPostsClick,
                )
                VistaSettingsDivider()
                VistaSettingsTile(
                    icon = Icons.Outlined.Lock,
                    iconColor = if (isDark) Color(0xFF94A3B8) else Color(0xFF475569),
                    title = copy.changePassword,
                    onClick = onChangePasswordClick,
                )
                VistaSettingsDivider()
                VistaSettingsTile(
                    icon = Icons.Outlined.Verified,
                    iconColor = if (isDark) Color(0xFFE5E7EB) else Color(0xFF111318),
                    title = copy.requestBlackTick,
                    subtitle = copy.requestBlackTickSubtitle,
                    onClick = onVerificationRequestClick,
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 4. Settings Group 2 (Legal & Info)
            VistaSettingsGroup {
                VistaSettingsTile(
                    icon = Icons.Outlined.Description,
                    iconColor = if (isDark) Color(0xFF9CA3AF) else Color(0xFF4B5563),
                    title = copy.termsAndConditions,
                    onClick = onTermsClick,
                )
                VistaSettingsDivider()
                VistaSettingsTile(
                    icon = Icons.Outlined.Info,
                    iconColor = if (isDark) Color(0xFF56CCF2) else Color(0xFF0088CC),
                    title = copy.aboutVista,
                    onClick = onAboutClick,
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 5. Settings Group 3 (Logout)
            VistaSettingsGroup {
                VistaSettingsTile(
                    icon = Icons.Outlined.Logout,
                    iconColor = Color(0xFFE53935),
                    iconContainerColor = Color(0xFFE53935).copy(alpha = 0.12f),
                    title = copy.logout,
                    titleColor = Color(0xFFE53935),
                    showChevron = false,
                    onClick = { showLogoutDialog = true },
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // 6. Version Footer
            Text(
                text = "نسخه $installedVersion",
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
            )
        }
    }

    // Language BottomSheet
    if (showLanguageSheet) {
        VistaSettingsChoiceBottomSheet(
            title = copy.selectLanguage,
            selectedValue = currentLanguage,
            options = listOf(
                VistaChoiceOption("fa", "فارسی", "زبان پیش‌فرض"),
                VistaChoiceOption("en", "English", "English language"),
                VistaChoiceOption("ar", "العربية", "اللغة العربية"),
            ),
            onOptionSelected = appearanceViewModel::setLocale,
            onDismissRequest = { showLanguageSheet = false },
        )
    }

    // Logout Confirmation Dialog
    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = {
                Text(
                    text = copy.logout,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                    ),
                )
            },
            text = {
                Text(
                    text = copy.logoutDialog,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLogoutDialog = false
                        onLogout()
                    },
                ) {
                    Text(
                        text = copy.logout,
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = Color(0xFFE53935),
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text(
                        text = copy.cancel,
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                    )
                }
            },
            containerColor = screenColors.card,
            shape = RoundedCornerShape(20.dp),
        )
    }
}

/**
 * User Profile Card at Top of Settings
 */
@Composable
private fun SettingsProfileCard(
    profile: OwnProfileEntity?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val screenColors = rememberVistaScreenColors()
    val haptics = rememberVistaHaptics()
    val interactionSource = remember { MutableInteractionSource() }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .vistaPressScale(0.98f, interactionSource = interactionSource)
            .clip(RoundedCornerShape(20.dp))
            .clickable(interactionSource = interactionSource, indication = null) {
                haptics.tap()
                onClick()
            },
        shape = RoundedCornerShape(20.dp),
        color = screenColors.card,
        border = BorderStroke(0.6.dp, screenColors.cardBorder),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .border(
                        0.75.dp,
                        if (screenColors.isDark) Color(0x26FFFFFF) else Color(0x12000000),
                        CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (!profile?.avatarUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = profile?.avatarUrl,
                        contentDescription = "تصویر پروفایل",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.Start,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 14.dp),
            ) {
                Text(
                    text = profile?.fullName?.ifBlank { profile.username } ?: (profile?.username ?: "کاربر ویستا"),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                    ),
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    // OwnProfileEntity intentionally does not persist email. Never render a
                    // borrowed or fixture identity here; the server-backed username is the
                    // available profile identifier for this screen.
                    text = profile?.username?.takeIf { it.isNotBlank() }?.let { "\u200E@$it" } ?: "",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.size(19.dp),
            )
        }
    }
}

/**
 * Refined Obsidian & Champagne Gold Premium Card
 */
@Composable
private fun SettingsPremiumCard(
    isPremium: Boolean,
    daysRemaining: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val screenColors = rememberVistaScreenColors()
    val haptics = rememberVistaHaptics()
    val interactionSource = remember { MutableInteractionSource() }
    val isActivePremium = isPremium && daysRemaining > 0
    val goldAccent = if (screenColors.isDark) Color(0xFFFBBF24) else Color(0xFFB45309)
    val containerColor = if (screenColors.isDark) Color(0xFF141820) else Color(0xFFFFFCF3)
    val borderColor = if (screenColors.isDark) Color(0x38FBBF24) else Color(0x36D97706)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .vistaPressScale(0.98f, interactionSource = interactionSource)
            .clip(RoundedCornerShape(20.dp))
            .clickable(interactionSource = interactionSource, indication = null) {
                haptics.tap()
                onClick()
            },
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        border = BorderStroke(0.8.dp, borderColor),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(goldAccent.copy(alpha = if (screenColors.isDark) 0.16f else 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.VerifiedUser,
                    contentDescription = null,
                    tint = goldAccent,
                    modifier = Modifier.size(21.dp),
                )
            }

            Column(
                horizontalAlignment = Alignment.Start,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 13.dp),
            ) {
                Text(
                    text = if (isActivePremium) "ویستا پریمیوم فعال" else "ارتقا به ویستا پریمیوم",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                    ),
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (isActivePremium) {
                        "$daysRemaining روز باقی‌مانده از اشتراک ویژه"
                    } else {
                        "نشان طلایی، Vista AI و امکانات پیشرفته"
                    },
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.sp,
                        color = if (isActivePremium) goldAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = null,
                tint = goldAccent.copy(alpha = 0.75f),
                modifier = Modifier.size(19.dp),
            )
        }
    }
}
