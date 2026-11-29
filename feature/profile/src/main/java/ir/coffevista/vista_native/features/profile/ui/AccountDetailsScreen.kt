package ir.coffevista.vista_native.features.profile.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import ir.coffevista.vista_native.core.designsystem.R as DesignSystemR
import ir.coffevista.vista_native.core.designsystem.component.LocalBottomBarVisibility
import ir.coffevista.vista_native.core.designsystem.component.VistaEmojiText
import ir.coffevista.vista_native.core.designsystem.component.rememberVistaHaptics
import ir.coffevista.vista_native.core.designsystem.glass.VistaGlassScrollSync
import ir.coffevista.vista_native.core.designsystem.glass.rememberVistaGlassState
import ir.coffevista.vista_native.core.designsystem.glass.vistaGlassHalo
import ir.coffevista.vista_native.core.designsystem.glass.vistaGlassSource
import ir.coffevista.vista_native.features.profile.R
import ir.coffevista.vista_native.features.profile.ui.components.gregorianIsoToJalaliDisplay
import kotlinx.coroutines.delay

/**
 * Account Details Screen — Telegram Passport / Grouped Inset style with Liquid Glass header halo.
 */
@Composable
internal fun AccountDetailsScreen(
    profile: ProfileHeaderModel,
    userId: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bottomBarVisibility = LocalBottomBarVisibility.current
    DisposableEffect(Unit) {
        bottomBarVisibility(false)
        onDispose {
            bottomBarVisibility(true)
        }
    }

    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val density = LocalDensity.current
    val haptics = rememberVistaHaptics()
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val canvasColor = if (isDark) Color(0xFF0B0D11) else Color(0xFFF3F4F6)
    val cardColor = if (isDark) Color(0xFF15181E) else Color(0xFFFFFFFF)
    val cardBorderColor = if (isDark) Color(0x18FFFFFF) else Color(0x0D000000)
    val dividerColor = if (isDark) Color(0x14FFFFFF) else Color(0x0D000000)
    val glassPillTint = if (isDark) Color(0xFF16191E) else Color(0xFFFFFFFF)

    val scrollState = rememberScrollState()
    val glassState = rememberVistaGlassState()
    VistaGlassScrollSync(glassState, scrollState)

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val scrolledPastHeroThresholdPx = with(density) { 145.dp.toPx() }
    val showHeroNameInBar = scrollState.value > scrolledPastHeroThresholdPx

    var showVistaIdCard by remember { mutableStateOf(false) }
    var copiedUserId by remember { mutableStateOf(false) }
    LaunchedEffect(copiedUserId) {
        if (copiedUserId) {
            delay(1800)
            copiedUserId = false
        }
    }

    val resolvedType = resolveVerificationBadgeType(
        isVerified = profile.isVerified,
        verificationType = profile.verificationType,
        role = profile.role,
    )
    val accountMeta = remember(resolvedType, isDark) {
        when (resolvedType) {
            ResolvedVerificationBadgeType.BLACK_TICK -> AccountTypeMeta(
                title = "اکانت مؤسس و بنیان‌گذار",
                description = "متعلق به تیم مؤسس ویستا با نشان رسمی تأیید هویت.",
                accent = if (isDark) Color(0xFFE5E7EB) else Color(0xFF111318),
            )
            ResolvedVerificationBadgeType.GOLD_TICK -> AccountTypeMeta(
                title = "اکانت تأیید شده طلایی",
                description = "دارای عضویت ویژه و نشان رسمی طلایی ویستا.",
                accent = if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706),
            )
            ResolvedVerificationBadgeType.BLUE_TICK -> AccountTypeMeta(
                title = "اکانت تأیید شده رسمی",
                description = "هویت این حساب به صورت رسمی توسط تیم ویستا تأیید شده است.",
                accent = if (isDark) Color(0xFF56CCF2) else Color(0xFF0088CC),
            )
            ResolvedVerificationBadgeType.NONE -> AccountTypeMeta(
                title = "اکانت استاندارد ویستا",
                description = "حساب کاربری عمومی در پلتفرم ویستا.",
                accent = if (isDark) Color(0xFF9CA3AF) else Color(0xFF64748B),
            )
        }
    }

    val joinOrder = profile.joinOrder.takeIf { it > 0 }
    val joinedAt = profile.createdAt?.take(10)?.let(::gregorianIsoToJalaliDisplay)
    val membershipMeta = remember(joinOrder, isDark) {
        joinOrder?.let { order ->
            when {
                order <= 100 -> MembershipMeta(
                    title = "عضو بنیان‌گذار",
                    badgeText = "#$order",
                    accent = if (isDark) Color(0xFFFBBF24) else Color(0xFFB45309),
                    iconRes = R.drawable.ic_badge_founder,
                )
                order <= 1000 -> MembershipMeta(
                    title = "از اولین هزار نفر",
                    badgeText = "#$order",
                    accent = if (isDark) Color(0xFF60A5FA) else Color(0xFF1D4ED8),
                    iconRes = R.drawable.ic_badge_rocket,
                )
                order <= 10000 -> MembershipMeta(
                    title = "عضو پیشگام",
                    badgeText = "#$order",
                    accent = if (isDark) Color(0xFF56CCF2) else Color(0xFF0088CC),
                    iconRes = R.drawable.ic_badge_bolt,
                )
                else -> MembershipMeta(
                    title = "عضو رسمی ویستا",
                    badgeText = "#$order",
                    accent = if (isDark) Color(0xFF9CA3AF) else Color(0xFF475569),
                    iconRes = R.drawable.ic_badge_star,
                )
            }
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(canvasColor),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .vistaGlassSource(glassState)
                    .background(canvasColor)
                    .verticalScroll(scrollState)
                    .navigationBarsPadding(),
            ) {
                Spacer(Modifier.height(statusBarTop + 66.dp))

                // Centered Telegram Passport Hero
                AccountDetailsHero(
                    profile = profile,
                    accountAccent = accountMeta.accent,
                    membershipMeta = membershipMeta,
                    cardColor = cardColor,
                    borderColor = cardBorderColor,
                    isDark = isDark,
                    onCopyUsername = { handle ->
                        haptics.tap()
                        copyToClipboard(context, "Username", "@$handle")
                        Toast.makeText(context, "نام کاربری کپی شد", Toast.LENGTH_SHORT).show()
                    },
                )

                Spacer(Modifier.height(20.dp))

                // Group 1: Identity & Membership
                PassportSectionLabel("هویت و عضویت")
                PassportGroupCard(
                    cardColor = cardColor,
                    borderColor = cardBorderColor,
                ) {
                    // Verification & Account Type Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(accountMeta.accent.copy(alpha = if (isDark) 0.16f else 0.10f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (resolvedType != ResolvedVerificationBadgeType.NONE) {
                                VerificationBadgeIcon(
                                    isVerified = true,
                                    verificationType = profile.verificationType,
                                    role = profile.role,
                                    size = 21.dp,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = null,
                                    tint = accountMeta.accent,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }

                        Spacer(Modifier.width(13.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = accountMeta.title,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = accountMeta.description,
                                fontSize = 12.5.sp,
                                lineHeight = 18.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    if (membershipMeta != null) {
                        InsetHairlineDivider(dividerColor)
                        PassportInfoRow(
                            icon = {
                                Icon(
                                    imageVector = ImageVector.vectorResource(membershipMeta.iconRes),
                                    contentDescription = null,
                                    tint = membershipMeta.accent,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            iconBg = membershipMeta.accent.copy(alpha = if (isDark) 0.16f else 0.10f),
                            label = "رتبه عضویت",
                            subtitle = membershipMeta.title,
                            value = "\u200E${membershipMeta.badgeText}",
                            valueColor = membershipMeta.accent,
                        )
                    }

                    if (joinedAt != null) {
                        InsetHairlineDivider(dividerColor)
                        val calendarAccent = if (isDark) Color(0xFF56CCF2) else Color(0xFF0088CC)
                        PassportInfoRow(
                            icon = {
                                Icon(
                                    imageVector = ImageVector.vectorResource(R.drawable.ic_detail_calendar),
                                    contentDescription = null,
                                    tint = calendarAccent,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            iconBg = calendarAccent.copy(alpha = if (isDark) 0.16f else 0.10f),
                            label = "تاریخ عضویت",
                            value = joinedAt,
                            valueColor = MaterialTheme.colorScheme.onBackground,
                        )
                    }

                    InsetHairlineDivider(dividerColor)
                    val privacyAccent = if (profile.isPrivate) {
                        if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706)
                    } else {
                        if (isDark) Color(0xFF34D399) else Color(0xFF059669)
                    }
                    PassportInfoRow(
                        icon = {
                            Icon(
                                imageVector = ImageVector.vectorResource(R.drawable.ic_detail_shield),
                                contentDescription = null,
                                tint = privacyAccent,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        iconBg = privacyAccent.copy(alpha = if (isDark) 0.16f else 0.10f),
                        label = "حریم خصوصی حساب",
                        value = if (profile.isPrivate) "خصوصی" else "عمومی",
                        valueColor = privacyAccent,
                    )

                    if (profile.isPremium) {
                        InsetHairlineDivider(dividerColor)
                        val premiumAccent = if (isDark) Color(0xFFFCD34D) else Color(0xFFB45309)
                        PassportInfoRow(
                            icon = {
                                Icon(
                                    imageVector = Icons.Default.WorkspacePremium,
                                    contentDescription = null,
                                    tint = premiumAccent,
                                    modifier = Modifier.size(19.dp),
                                )
                            },
                            iconBg = premiumAccent.copy(alpha = if (isDark) 0.16f else 0.10f),
                            label = "اشتراک ویستا پلاس",
                            value = "فعال",
                            valueColor = premiumAccent,
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))

                // Group 2: Activity & Bio
                PassportSectionLabel("فعالیت و معرفی")
                PassportGroupCard(
                    cardColor = cardColor,
                    borderColor = cardBorderColor,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp, horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PassportStatCell(profile.followerCount, "دنبال‌کننده", Modifier.weight(1f))
                        Box(
                            Modifier
                                .width(0.5.dp)
                                .height(28.dp)
                                .background(dividerColor),
                        )
                        PassportStatCell(profile.followingCount, "دنبال‌شونده", Modifier.weight(1f))
                        Box(
                            Modifier
                                .width(0.5.dp)
                                .height(28.dp)
                                .background(dividerColor),
                        )
                        PassportStatCell(profile.postCount, "پست", Modifier.weight(1f))
                    }

                    profile.bio?.takeIf(String::isNotBlank)?.let { bioText ->
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            thickness = 0.5.dp,
                            color = dividerColor,
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                        ) {
                            Text(
                                text = "بیوگرافی",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(6.dp))
                            VistaEmojiText(
                                text = bioText,
                                style = TextStyle(
                                    fontSize = 14.sp,
                                    lineHeight = 21.sp,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    textDirection = TextDirection.ContentOrRtl,
                                ),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))

                // Group 3: Digital Identity & User ID
                PassportSectionLabel("کارت هویت و شناسه")
                PassportGroupCard(
                    cardColor = cardColor,
                    borderColor = cardBorderColor,
                ) {
                    val cardAccent = if (isDark) Color(0xFF56CCF2) else Color(0xFF0088CC)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                haptics.tap()
                                showVistaIdCard = true
                            }
                            .padding(horizontal = 16.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(cardAccent.copy(alpha = if (isDark) 0.16f else 0.10f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.QrCode2,
                                contentDescription = null,
                                tint = cardAccent,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Spacer(Modifier.width(13.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "کارت سه‌بعدی ویستا",
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Spacer(Modifier.height(1.dp))
                            Text(
                                text = "نمایش کارت دیجیتال و کد QR اختصاصی",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.size(18.dp),
                        )
                    }

                    InsetHairlineDivider(dividerColor)

                    val copyAccent = if (copiedUserId) {
                        if (isDark) Color(0xFF34D399) else Color(0xFF059669)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                haptics.tap()
                                copyToClipboard(context, "User ID", userId)
                                copiedUserId = true
                                Toast.makeText(context, "شناسه کاربری کپی شد", Toast.LENGTH_SHORT).show()
                            }
                            .padding(horizontal = 16.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(copyAccent.copy(alpha = if (isDark) 0.15f else 0.10f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (copiedUserId) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "کپی شد",
                                    tint = copyAccent,
                                    modifier = Modifier.size(19.dp),
                                )
                            } else {
                                Icon(
                                    imageVector = ImageVector.vectorResource(R.drawable.ic_detail_copy),
                                    contentDescription = "کپی شناسه",
                                    tint = copyAccent,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        Spacer(Modifier.width(13.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "شناسه یکتای کاربری",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = userId,
                                fontSize = 11.5.sp,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = TextStyle(textDirection = TextDirection.Ltr),
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(100.dp))
                                .background(copyAccent.copy(alpha = if (isDark) 0.14f else 0.09f))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = if (copiedUserId) "کپی شد" else "کپی",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = copyAccent,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(36.dp))
            }

            // Pinned Telegram Floating Glass Top Bar + Top Halo
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(statusBarTop + 92.dp)
                        .vistaGlassHalo(
                            state = glassState,
                            isDark = isDark,
                            tint = canvasColor,
                            blurRadius = 28.dp,
                            startOffsetFraction = 0f,
                            maxAlpha = 0.96f,
                            fromTop = true,
                        ),
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .height(56.dp)
                        .padding(horizontal = 14.dp),
                ) {
                    ProfileGlassCircleButton(
                        glassState = glassState,
                        isDark = isDark,
                        pillTint = glassPillTint,
                        onClick = onBack,
                        modifier = Modifier.align(Alignment.CenterStart),
                    ) {
                        Icon(
                            imageVector = ImageVector.vectorResource(R.drawable.ic_profile_back),
                            contentDescription = "بازگشت",
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }

                    AnimatedContent(
                        targetState = showHeroNameInBar,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 56.dp),
                        label = "account-details-title",
                    ) { showName ->
                        if (showName) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = profile.fullName.ifBlank { profile.username ?: "جزییات اکانت" },
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (profile.isVerified) {
                                    VerificationBadgeIcon(
                                        isVerified = true,
                                        verificationType = profile.verificationType,
                                        role = profile.role,
                                        size = 16.dp,
                                        modifier = Modifier.padding(start = 5.dp),
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = "جزییات اکانت",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                    }

                    ProfileGlassCircleButton(
                        glassState = glassState,
                        isDark = isDark,
                        pillTint = glassPillTint,
                        onClick = {
                            haptics.tap()
                            showVistaIdCard = true
                        },
                        modifier = Modifier.align(Alignment.CenterEnd),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.QrCode2,
                            contentDescription = "کارت هویت ویستا",
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }
            }

            if (showVistaIdCard) {
                VistaIdCardDialog(
                    user = profile,
                    userId = userId,
                    onDismissRequest = { showVistaIdCard = false },
                )
            }
        }
    }
}

@Composable
private fun AccountDetailsHero(
    profile: ProfileHeaderModel,
    accountAccent: Color,
    membershipMeta: MembershipMeta?,
    cardColor: Color,
    borderColor: Color,
    isDark: Boolean,
    onCopyUsername: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.size(120.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val radius = size.minDimension / 2f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accountAccent.copy(alpha = if (isDark) 0.20f else 0.11f),
                            accountAccent.copy(alpha = if (isDark) 0.06f else 0.03f),
                            Color.Transparent,
                        ),
                        center = center,
                        radius = radius,
                    ),
                    center = center,
                    radius = radius,
                )
            }

            val avatarModifier = Modifier
                .size(88.dp)
                .clip(CircleShape)
                .border(
                    1.5.dp,
                    if (isDark) Color(0x2EFFFFFF) else Color(0x1A000000),
                    CircleShape,
                )

            if (profile.avatarUrl.isNullOrBlank()) {
                Image(
                    painter = painterResource(DesignSystemR.drawable.vista_default_avatar),
                    contentDescription = null,
                    modifier = avatarModifier,
                    contentScale = ContentScale.Crop,
                )
            } else {
                AsyncImage(
                    model = profile.avatarUrl,
                    contentDescription = null,
                    modifier = avatarModifier,
                    placeholder = painterResource(DesignSystemR.drawable.vista_default_avatar),
                    error = painterResource(DesignSystemR.drawable.vista_default_avatar),
                    contentScale = ContentScale.Crop,
                )
            }
        }

        Spacer(Modifier.height(4.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            VistaEmojiText(
                text = profile.fullName.ifBlank { profile.username ?: "" },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground,
                ),
            )
            if (profile.isVerified) {
                VerificationBadgeIcon(
                    isVerified = true,
                    verificationType = profile.verificationType,
                    role = profile.role,
                    size = 20.dp,
                    modifier = Modifier.padding(start = 6.dp),
                )
            }
        }

        val handle = profile.username?.takeIf { it.isNotBlank() }
        if (handle != null || membershipMeta != null) {
            Spacer(Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (handle != null) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(100.dp))
                            .background(cardColor)
                            .border(0.6.dp, borderColor, RoundedCornerShape(100.dp))
                            .clickable { onCopyUsername(handle) }
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "\u200E@$handle",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Icon(
                            imageVector = ImageVector.vectorResource(R.drawable.ic_detail_copy),
                            contentDescription = "کپی نام کاربری",
                            modifier = Modifier.size(13.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        )
                    }
                }
                if (membershipMeta != null) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(100.dp))
                            .background(cardColor)
                            .border(0.6.dp, borderColor, RoundedCornerShape(100.dp))
                            .padding(horizontal = 11.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(membershipMeta.accent),
                        )
                        Text(
                            text = "عضو \u200E${membershipMeta.badgeText}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PassportSectionLabel(title: String) {
    Text(
        text = title,
        fontSize = 12.5.sp,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp, vertical = 7.dp),
    )
}

@Composable
private fun PassportGroupCard(
    cardColor: Color,
    borderColor: Color,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(20.dp),
        color = cardColor,
        border = BorderStroke(0.6.dp, borderColor),
        content = { Column(content = content) },
    )
}

@Composable
private fun InsetHairlineDivider(color: Color) {
    HorizontalDivider(
        modifier = Modifier.padding(start = 66.dp, end = 16.dp),
        thickness = 0.5.dp,
        color = color,
    )
}

@Composable
private fun PassportInfoRow(
    icon: @Composable () -> Unit,
    iconBg: Color,
    label: String,
    value: String,
    valueColor: Color,
    subtitle: String? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconBg),
            contentAlignment = Alignment.Center,
            content = { icon() },
        )

        Spacer(Modifier.width(13.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(1.dp))
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(Modifier.width(10.dp))

        Text(
            text = value,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = valueColor,
        )
    }
}

@Composable
private fun PassportStatCell(
    count: Long,
    label: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = count.toString(),
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun copyToClipboard(context: Context, label: String, value: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText(label, value))
}

private data class AccountTypeMeta(
    val title: String,
    val description: String,
    val accent: Color,
)

private data class MembershipMeta(
    val title: String,
    val badgeText: String,
    val accent: Color,
    val iconRes: Int,
)
