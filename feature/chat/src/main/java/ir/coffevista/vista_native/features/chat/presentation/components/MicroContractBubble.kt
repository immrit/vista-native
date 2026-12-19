package ir.coffevista.vista_native.features.chat.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.coffevista.vista_native.core.designsystem.component.rememberVistaHaptics
import ir.coffevista.vista_native.core.designsystem.icon.VistaIcons
import ir.coffevista.vista_native.core.designsystem.motion.VistaMotion
import ir.coffevista.vista_native.core.designsystem.motion.vistaPressScale
import ir.coffevista.vista_native.core.designsystem.theme.VistaFontFamily
import ir.coffevista.vista_native.core.designsystem.theme.vistaColors
import ir.coffevista.vista_native.core.designsystem.tokens.VistaBrandColors
import ir.coffevista.vista_native.features.chat.domain.model.MicroContractPayload
import ir.coffevista.vista_native.features.chat.presentation.isChatDarkTheme

/**
 * کارت زنده‌ی «قول‌نامه‌ی رمزنگاری‌شده با Ed25519» داخل حباب چت ویستا.
 * با انیمیشن مهر خوردن فیزیکی، نوار امضای دوطرفه، تاریخ سررسید شمسی و دکمه راستی‌آزمایی QR.
 */
@Composable
fun MicroContractBubble(
    contract: MicroContractPayload,
    currentUserId: String,
    isMine: Boolean,
    onCounterSign: (MicroContractPayload) -> Unit,
    onReject: (MicroContractPayload) -> Unit,
    onMarkCompleted: (MicroContractPayload) -> Unit,
    onOpenReceipt: (MicroContractPayload) -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(18.dp),
) {
    val isDark = isChatDarkTheme()
    val haptics = rememberVistaHaptics()

    val isPartyAVerified = remember(contract) { contract.verifyPartyA() }
    val isPartyBVerified = remember(contract) { contract.verifyPartyB() }
    val isSealed = contract.status == MicroContractPayload.STATUS_SEALED
    val isCompleted = contract.status == MicroContractPayload.STATUS_COMPLETED
    val isRejected = contract.status == MicroContractPayload.STATUS_REJECTED
    val isPending = contract.status == MicroContractPayload.STATUS_PENDING

    val canCounterSign = isPending && (currentUserId == contract.partyBId || currentUserId.isBlank() || !isMine)
    val canMarkCompleted = isSealed && (
        (currentUserId == contract.partyAId && !contract.partyACompleted) ||
            (currentUserId == contract.partyBId && !contract.partyBCompleted)
        )

    // Physical wax-seal stamp spring animation when contract is sealed or completed
    var wasSealed by remember(contract.id) { mutableStateOf(isSealed || isCompleted) }
    val sealScale = remember(contract.id) { Animatable(1f) }
    LaunchedEffect(isSealed, isCompleted) {
        val nowSealed = isSealed || isCompleted
        if (nowSealed && !wasSealed) {
            sealScale.snapTo(1.38f)
            sealScale.animateTo(1f, animationSpec = VistaMotion.MicroBounceSpring)
        }
        wasSealed = nowSealed
    }

    val cardBg = if (isDark) Color(0xFF171A21) else Color(0xFFFFFFFF)
    val innerBg = if (isDark) Color(0xFF1F232D) else Color(0xFFF4F6FA)
    val borderColor = when {
        isCompleted -> MaterialTheme.vistaColors.viuBlue.copy(alpha = 0.45f)
        isSealed -> MaterialTheme.vistaColors.success.copy(alpha = 0.42f)
        isDark -> Color.White.copy(alpha = 0.10f)
        else -> Color.Black.copy(alpha = 0.08f)
    }

    val (badgeLabel, badgeBg, badgeFg) = when {
        isRejected -> Triple("لغو شده", Color(0xFF475569), Color.White)
        isCompleted -> Triple("تکمیل شد", MaterialTheme.vistaColors.viuBlue, MaterialTheme.vistaColors.onViuBlue)
        isSealed -> Triple("مهر و قفل شد ✓", MaterialTheme.vistaColors.success, Color(0xFF022C22))
        else -> Triple("در انتظار امضا", MaterialTheme.vistaColors.warning, Color(0xFF451A03))
    }

    val headerGradient = when {
        isCompleted -> listOf(VistaBrandColors.ViuBlueDeep, VistaBrandColors.ViuBlue)
        isSealed -> listOf(Color(0xFF065F46), Color(0xFF10B981))
        isRejected -> listOf(Color(0xFF334155), Color(0xFF475569))
        else -> listOf(Color(0xFF1E222B), Color(0xFF2D3340))
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Surface(
            shape = shape,
            color = cardBg,
            border = BorderStroke(1.dp, borderColor),
            shadowElevation = 2.dp,
            modifier = modifier.widthIn(min = 258.dp, max = 314.dp),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header banner with animated seal stamp
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.horizontalGradient(headerGradient))
                        .padding(horizontal = 13.dp, vertical = 10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .graphicsLayer {
                                        scaleX = sealScale.value
                                        scaleY = sealScale.value
                                    }
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = if (isSealed || isCompleted) VistaIcons.SealVerified else VistaIcons.SealContract,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            Column {
                                Text(
                                    text = "قول‌نامه رسمی ویستا",
                                    fontFamily = VistaFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp,
                                    color = Color.White.copy(alpha = 0.92f),
                                )
                                Text(
                                    text = contract.id.take(8).uppercase(),
                                    fontFamily = VistaFontFamily,
                                    fontSize = 9.5.sp,
                                    color = Color.White.copy(alpha = 0.70f),
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(badgeBg)
                                .padding(horizontal = 9.dp, vertical = 3.dp),
                        ) {
                            Text(
                                text = badgeLabel,
                                fontFamily = VistaFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.5.sp,
                                color = badgeFg,
                            )
                        }
                    }
                }

                // Body
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(13.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    Text(
                        text = contract.title,
                        fontFamily = VistaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Text(
                        text = contract.terms,
                        fontFamily = VistaFontFamily,
                        fontSize = 12.5.sp,
                        lineHeight = 19.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 5,
                        overflow = TextOverflow.Ellipsis,
                    )

                    if (contract.amountLabel.isNotBlank() || contract.dueAtJalali.isNotBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (contract.amountLabel.isNotBlank()) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f, fill = false)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(innerBg)
                                        .padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Payments,
                                        contentDescription = null,
                                        tint = MaterialTheme.vistaColors.viuBlue,
                                        modifier = Modifier.size(13.dp),
                                    )
                                    Text(
                                        text = contract.amountLabel,
                                        fontFamily = VistaFontFamily,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            if (contract.dueAtJalali.isNotBlank()) {
                                val rem = contract.remainingText()
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(innerBg)
                                        .padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CalendarMonth,
                                        contentDescription = null,
                                        tint = VistaBrandColors.Coral,
                                        modifier = Modifier.size(13.dp),
                                    )
                                    Text(
                                        text = if (rem != null) "${contract.dueAtJalali} • $rem" else contract.dueAtJalali,
                                        fontFamily = VistaFontFamily,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }

                    // Dual-Party Cryptographic Signature Rail
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = innerBg,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            SignaturePartyRow(
                                name = contract.partyAName,
                                signed = isPartyAVerified,
                                pendingLabel = "امضای نامعتبر",
                                signedLabel = "امضا و مهر شد (Ed25519)",
                            )
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = if (isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.06f),
                            )
                            SignaturePartyRow(
                                name = contract.partyBName,
                                signed = isPartyBVerified,
                                pendingLabel = if (isRejected) "رد شد" else "در انتظار امضا",
                                signedLabel = "امضا و مهر شد (Ed25519)",
                            )
                        }
                    }

                    // Immutability Footer Notice
                    AnimatedVisibility(
                        visible = isSealed || isCompleted,
                        enter = fadeIn(tween(180)) + scaleIn(tween(180), initialScale = 0.95f),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.vistaColors.success,
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                text = "غیرقابل ویرایش و حذف یک‌طرفه • تاییدشده با Ed25519",
                                fontFamily = VistaFontFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.vistaColors.success,
                            )
                        }
                    }

                    // Action Buttons
                    if (canCounterSign) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.vistaColors.viuBlue,
                                modifier = Modifier
                                    .weight(1f)
                                    .vistaPressScale(0.96f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        haptics.confirm()
                                        onCounterSign(contract)
                                    },
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 9.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Fingerprint,
                                        contentDescription = null,
                                        tint = MaterialTheme.vistaColors.onViuBlue,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = "امضا و مهر کردن",
                                        fontFamily = VistaFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.vistaColors.onViuBlue,
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = innerBg,
                                modifier = Modifier
                                    .vistaPressScale(0.95f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        haptics.tap()
                                        onReject(contract)
                                    },
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "رد قول‌نامه",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    } else if (canMarkCompleted) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.vistaColors.success,
                            modifier = Modifier
                                .fillMaxWidth()
                                .vistaPressScale(0.96f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    haptics.confirm()
                                    onMarkCompleted(contract)
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 9.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = Color(0xFF022C22),
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = "تأیید انجام توافق",
                                    fontFamily = VistaFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = Color(0xFF022C22),
                                )
                            }
                        }
                    }

                    // Receipt & Verification button (always accessible)
                    Surface(
                        shape = RoundedCornerShape(11.dp),
                        color = innerBg,
                        modifier = Modifier
                            .fillMaxWidth()
                            .vistaPressScale(0.97f)
                            .clip(RoundedCornerShape(11.dp))
                            .clickable {
                                haptics.tap()
                                onOpenReceipt(contract)
                            },
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 7.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.QrCode2,
                                contentDescription = null,
                                tint = MaterialTheme.vistaColors.viuBlue,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "رسید رسمی و راستی‌آزمایی",
                                fontFamily = VistaFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.5.sp,
                                color = MaterialTheme.vistaColors.viuBlue,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SignaturePartyRow(
    name: String,
    signed: Boolean,
    pendingLabel: String,
    signedLabel: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = name,
            fontFamily = VistaFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.5.sp,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(6.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Verified,
                contentDescription = null,
                tint = if (signed) MaterialTheme.vistaColors.success else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.size(13.dp),
            )
            Text(
                text = if (signed) signedLabel else pendingLabel,
                fontFamily = VistaFontFamily,
                fontSize = 10.5.sp,
                fontWeight = if (signed) FontWeight.Medium else FontWeight.Normal,
                color = if (signed) MaterialTheme.vistaColors.success else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
