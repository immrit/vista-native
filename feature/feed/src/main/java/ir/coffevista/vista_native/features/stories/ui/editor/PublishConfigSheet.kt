package ir.coffevista.vista_native.features.stories.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import ir.coffevista.vista_native.core.designsystem.glass.VistaGlassPillButton
import ir.coffevista.vista_native.core.designsystem.glass.VistaGlassSheet
import ir.coffevista.vista_native.core.designsystem.tokens.VistaBrandColors
import ir.coffevista.vista_native.features.stories.domain.StoryDurationType
import ir.coffevista.vista_native.features.stories.domain.StoryPrivacyType
import ir.coffevista.vista_native.features.stories.domain.StoryUser

/**
 * Liquid Glass sheet for story audience (Everyone / Close Friends) and duration (24h / 48h
 * tier-gated with clear upgrade upsell).
 */
@Composable
internal fun PublishConfigSheet(
    privacyType: StoryPrivacyType,
    durationType: StoryDurationType,
    canUse48Hours: Boolean,
    isLiveMediaBackdrop: Boolean,
    closeFriendCandidates: List<StoryUser>,
    selectedCloseFriendIds: Set<String>,
    isLoadingCloseFriends: Boolean,
    closeFriendsError: String?,
    onSelectPrivacy: (StoryPrivacyType) -> Unit,
    onSelectDuration: (StoryDurationType) -> Unit,
    onToggleCloseFriend: (String) -> Unit,
    onSaveCloseFriends: () -> Unit,
    onNavigateToPremium: () -> Unit,
    onDismiss: () -> Unit,
) {
    VistaGlassSheet(
        onDismiss = onDismiss,
        isLiveMediaBackdrop = isLiveMediaBackdrop,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "تنظیمات انتشار استوری",
                color = Color.White,
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold,
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
            // Audience section
            Text(
                text = "مخاطبان",
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                VistaGlassPillButton(
                    text = "همه",
                    selected = privacyType == StoryPrivacyType.Everyone,
                    icon = Icons.Default.People,
                    accentColor = VistaBrandColors.ViuBlue,
                    onClick = { onSelectPrivacy(StoryPrivacyType.Everyone) },
                    modifier = Modifier.weight(1f),
                )
                VistaGlassPillButton(
                    text = "دوستان نزدیک",
                    selected = privacyType == StoryPrivacyType.CloseFriends,
                    icon = Icons.Default.Star,
                    accentColor = Color(0xFF22C55E),
                    onClick = { onSelectPrivacy(StoryPrivacyType.CloseFriends) },
                    modifier = Modifier.weight(1f),
                )
            }

            if (privacyType == StoryPrivacyType.CloseFriends) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.White.copy(alpha = 0.06f))
                        .border(0.8.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(18.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    when {
                        isLoadingCloseFriends -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(80.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(
                                    color = Color(0xFF22C55E),
                                    modifier = Modifier.size(24.dp),
                                    strokeWidth = 2.dp,
                                )
                            }
                        }
                        closeFriendsError != null -> {
                            Text(
                                text = closeFriendsError,
                                color = VistaBrandColors.Coral,
                                fontSize = 12.sp,
                            )
                        }
                        closeFriendCandidates.isEmpty() -> {
                            Text(
                                text = "هنوز کاربری در فهرست دنبال‌شدگان نیست.",
                                color = Color.White.copy(alpha = 0.6f),
                                fontSize = 12.sp,
                            )
                        }
                        else -> {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 220.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                items(closeFriendCandidates, key = { it.id }) { user ->
                                    val selected = user.id in selectedCloseFriendIds
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                if (selected) Color(0x3322C55E) else Color.Transparent,
                                            )
                                            .clickable { onToggleCloseFriend(user.id) }
                                            .padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        AsyncImage(
                                            model = user.avatarUrl,
                                            contentDescription = null,
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(Color.White.copy(alpha = 0.12f)),
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = user.fullName?.ifBlank { null } ?: user.username,
                                                color = Color.White,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = "\u2066@${user.username}\u2069",
                                                color = Color.White.copy(alpha = 0.55f),
                                                fontSize = 11.sp,
                                                maxLines = 1,
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (selected) Color(0xFF22C55E) else Color.Transparent,
                                                )
                                                .border(
                                                    1.4.dp,
                                                    if (selected) Color(0xFF22C55E) else Color.White.copy(alpha = 0.35f),
                                                    CircleShape,
                                                ),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(14.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            VistaGlassPillButton(
                                text = "ذخیره فهرست دوستان نزدیک",
                                selected = selectedCloseFriendIds.isNotEmpty(),
                                accentColor = Color(0xFF22C55E),
                                fillMaxWidth = true,
                                onClick = onSaveCloseFriends,
                            )
                        }
                    }
                }
            }

            // Duration section
            Text(
                text = "مدت نمایش",
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                VistaGlassPillButton(
                    text = "۲۴ ساعت",
                    selected = durationType == StoryDurationType.Hours24,
                    icon = Icons.Default.AccessTime,
                    accentColor = VistaBrandColors.ViuBlue,
                    onClick = { onSelectDuration(StoryDurationType.Hours24) },
                    modifier = Modifier.weight(1f),
                )
                VistaGlassPillButton(
                    text = "۴۸ ساعت",
                    selected = durationType == StoryDurationType.Hours48,
                    icon = if (canUse48Hours) Icons.Default.AccessTime else Icons.Default.Lock,
                    accentColor = VistaBrandColors.ViuBlue,
                    onClick = {
                        if (canUse48Hours) {
                            onSelectDuration(StoryDurationType.Hours48)
                        } else {
                            onDismiss()
                            onNavigateToPremium()
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
            }

            if (!canUse48Hours) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.06f))
                        .border(0.8.dp, VistaBrandColors.ViuBlue.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                        .clickable {
                            onDismiss()
                            onNavigateToPremium()
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = VistaBrandColors.ViuBlue,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "استوری ۴۸ ساعته مخصوص حساب‌های ویژه است. برای ارتقا ضربه بزنید.",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 11.5.sp,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            }

            VistaGlassPillButton(
                text = "تأیید",
                selected = true,
                accentColor = VistaBrandColors.ViuBlueDeep,
                fillMaxWidth = true,
                onClick = onDismiss,
            )
            Spacer(Modifier.height(4.dp))
        }
    }
}
