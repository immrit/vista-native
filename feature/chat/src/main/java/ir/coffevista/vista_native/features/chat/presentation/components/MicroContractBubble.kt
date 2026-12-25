package ir.coffevista.vista_native.features.chat.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.coffevista.vista_native.core.designsystem.component.rememberVistaHaptics
import ir.coffevista.vista_native.core.designsystem.icon.VistaIcons
import ir.coffevista.vista_native.core.designsystem.motion.vistaPressScale
import ir.coffevista.vista_native.core.designsystem.theme.VistaFontFamily
import ir.coffevista.vista_native.core.designsystem.theme.vistaColors
import ir.coffevista.vista_native.features.chat.domain.model.MicroContractCodec
import ir.coffevista.vista_native.features.chat.domain.model.MicroContractPayload

/**
 * Compact monochrome event pill rendered for subsequent state-transition frames
 * so the chat never gets spammed with duplicate full contract cards.
 */
@Composable
fun ActiveContractQuickStrip(
    contract: MicroContractPayload,
    onJump: () -> Unit,
    onOpenReceipt: () -> Unit,
    onDismiss: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val vista = MaterialTheme.vistaColors
    val isTermReq = contract.status == MicroContractPayload.STATUS_TERMINATION_REQUESTED
    val dotColor = if (isTermReq) colors.error else vista.warning
    val prefix = if (isTermReq) "درخواست فسخ:" else "در انتظار امضا:"

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = colors.surface.copy(alpha = 0.94f),
            border = BorderStroke(0.6.dp, colors.outlineVariant),
            shadowElevation = 2.dp,
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onJump)
                    .padding(start = 12.dp, end = 6.dp, top = 7.dp, bottom = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(dotColor),
                    )
                    Text(
                        text = "$prefix ${contract.title}",
                        fontFamily = VistaFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = colors.surfaceVariant,
                    border = BorderStroke(0.6.dp, colors.outlineVariant),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onOpenReceipt),
                ) {
                    Text(
                        text = "مشاهده",
                        fontFamily = VistaFontFamily,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                Spacer(Modifier.width(4.dp))
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "بستن",
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun MicroContractEventPill(
    contract: MicroContractPayload,
    onClick: () -> Unit,
    timeLabel: String = "",
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val dotColor = when (contract.status) {
        MicroContractPayload.STATUS_SEALED, MicroContractPayload.STATUS_COMPLETED -> MaterialTheme.vistaColors.success
        MicroContractPayload.STATUS_TERMINATED, MicroContractPayload.STATUS_REJECTED -> colors.error
        MicroContractPayload.STATUS_TERMINATION_REQUESTED, MicroContractPayload.STATUS_PENDING -> MaterialTheme.vistaColors.warning
        MicroContractPayload.STATUS_DISPUTED -> Color(0xFFEA580C)
        else -> colors.onSurfaceVariant
    }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = colors.surfaceVariant.copy(alpha = 0.85f),
            border = BorderStroke(0.6.dp, colors.outlineVariant),
            modifier = modifier
                .widthIn(max = 316.dp)
                .clip(RoundedCornerShape(999.dp))
                .clickable(onClick = onClick),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(dotColor),
                )
                Text(
                    text = MicroContractCodec.formatEventPillText(contract),
                    fontFamily = VistaFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (timeLabel.isNotBlank()) {
                    Text(
                        text = timeLabel,
                        fontFamily = VistaFontFamily,
                        fontSize = 9.5.sp,
                        color = colors.onSurfaceVariant.copy(alpha = 0.8f),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * Monochrome editorial Vista Seal contract card following MaterialTheme.colorScheme.
 */
@Composable
fun MicroContractBubble(
    contract: MicroContractPayload,
    currentUserId: String,
    isMine: Boolean,
    onCounterSign: (MicroContractPayload) -> Unit,
    onReject: (MicroContractPayload) -> Unit,
    onWithdraw: (MicroContractPayload) -> Unit = {},
    onMarkCompleted: (MicroContractPayload) -> Unit,
    onRequestTermination: (MicroContractPayload) -> Unit = {},
    onConfirmTermination: (MicroContractPayload) -> Unit = {},
    onRejectTermination: (MicroContractPayload) -> Unit = {},
    onCancelTermination: (MicroContractPayload) -> Unit = {},
    onDispute: (MicroContractPayload) -> Unit = {},
    onOpenReceipt: (MicroContractPayload) -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(18.dp),
) {
    val haptics = rememberVistaHaptics()
    val colors = MaterialTheme.colorScheme
    val vista = MaterialTheme.vistaColors

    val isPartyAVerified = remember(contract) { contract.verifyPartyA() }
    val isPartyBVerified = remember(contract) { contract.verifyPartyB() }
    val status = contract.status

    val isPartyA = currentUserId.isNotBlank() && currentUserId == contract.partyAId
    val isPartyB = currentUserId.isNotBlank() && currentUserId == contract.partyBId
    val canCounterSign = status == MicroContractPayload.STATUS_PENDING && isPartyB
    val canWithdraw = status == MicroContractPayload.STATUS_PENDING && isPartyA
    val canMarkCompleted = (status == MicroContractPayload.STATUS_SEALED || status == MicroContractPayload.STATUS_DISPUTED) && (
        (isPartyA && !contract.partyACompleted) || (isPartyB && !contract.partyBCompleted)
        )
    val isTermRequester = status == MicroContractPayload.STATUS_TERMINATION_REQUESTED &&
        currentUserId.isNotBlank() && currentUserId == contract.terminationRequestedBy
    val canRespondTermination = status == MicroContractPayload.STATUS_TERMINATION_REQUESTED &&
        (isPartyA || isPartyB) && currentUserId != contract.terminationRequestedBy
    val canRequestTermination = (status == MicroContractPayload.STATUS_SEALED || status == MicroContractPayload.STATUS_DISPUTED) &&
        (isPartyA || isPartyB)
    val canDispute = (status == MicroContractPayload.STATUS_SEALED || status == MicroContractPayload.STATUS_TERMINATION_REQUESTED) &&
        (isPartyA || isPartyB)

    val (statusLabel, statusTint) = when (status) {
        MicroContractPayload.STATUS_PENDING -> "در انتظار امضا" to vista.warning
        MicroContractPayload.STATUS_WITHDRAWN -> "لغو پیش از امضا" to colors.onSurfaceVariant
        MicroContractPayload.STATUS_REJECTED -> "رد‌شده" to colors.error
        MicroContractPayload.STATUS_EXPIRED -> "منقضی" to colors.onSurfaceVariant
        MicroContractPayload.STATUS_SEALED -> "معتبر و قفل‌شده" to vista.success
        MicroContractPayload.STATUS_COMPLETED -> "تکمیل‌شده" to vista.success
        MicroContractPayload.STATUS_TERMINATION_REQUESTED -> "در انتظار فسخ" to vista.warning
        MicroContractPayload.STATUS_TERMINATED -> "فسخ‌شده" to colors.error
        MicroContractPayload.STATUS_DISPUTED -> "اختلاف ثبت‌شده" to Color(0xFFEA580C)
        else -> "ثبت‌شده" to colors.onSurfaceVariant
    }

    val partyADisplay = contract.partyAName.takeUnless { it.isBlank() || it == "شما" } ?: "طرف اول"
    val partyBDisplay = contract.partyBName.takeUnless { it.isBlank() || it == "شما" } ?: "طرف دوم"

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Surface(
            shape = shape,
            color = colors.surface,
            border = BorderStroke(0.9.dp, colors.outlineVariant),
            tonalElevation = 0.dp,
            shadowElevation = 0.5.dp,
            modifier = modifier.widthIn(min = 260.dp, max = 320.dp),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Monochrome Editorial Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 13.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.surfaceVariant),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = when (status) {
                                    MicroContractPayload.STATUS_TERMINATED -> Icons.Rounded.Block
                                    MicroContractPayload.STATUS_DISPUTED -> Icons.Rounded.ReportProblem
                                    MicroContractPayload.STATUS_SEALED, MicroContractPayload.STATUS_COMPLETED -> VistaIcons.SealVerified
                                    else -> VistaIcons.SealContract
                                },
                                contentDescription = null,
                                tint = when (status) {
                                    MicroContractPayload.STATUS_TERMINATED -> colors.error
                                    MicroContractPayload.STATUS_DISPUTED -> Color(0xFFEA580C)
                                    MicroContractPayload.STATUS_SEALED, MicroContractPayload.STATUS_COMPLETED -> vista.success
                                    else -> colors.onSurface
                                },
                                modifier = Modifier.size(17.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = contract.displayTrackingCode,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = MicroContractCodec.categoryLabel(contract.category),
                                fontFamily = VistaFontFamily,
                                fontSize = 10.5.sp,
                                color = colors.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }

                    Spacer(Modifier.width(6.dp))

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = statusTint.copy(alpha = 0.11f),
                        border = BorderStroke(0.6.dp, statusTint.copy(alpha = 0.30f)),
                    ) {
                        Text(
                            text = statusLabel,
                            fontFamily = VistaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = statusTint,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }

                HorizontalDivider(thickness = 0.6.dp, color = colors.outlineVariant.copy(alpha = 0.7f))

                // Body
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 13.dp, vertical = 11.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = contract.title,
                        fontFamily = VistaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = colors.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Text(
                        text = contract.terms,
                        fontFamily = VistaFontFamily,
                        fontSize = 12.sp,
                        lineHeight = 18.5.sp,
                        color = colors.onSurfaceVariant,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                    )

                    if (contract.amountLabel.isNotBlank() || contract.dueAtJalali.isNotBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (contract.amountLabel.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = colors.surfaceVariant,
                                    modifier = Modifier.weight(1f, fill = false),
                                ) {
                                    Text(
                                        text = contract.amountLabel,
                                        fontFamily = VistaFontFamily,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }
                            if (contract.dueAtJalali.isNotBlank()) {
                                val rem = contract.remainingText()
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = colors.surfaceVariant,
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CalendarMonth,
                                            contentDescription = null,
                                            tint = colors.onSurfaceVariant,
                                            modifier = Modifier.size(12.dp),
                                        )
                                        Text(
                                            text = if (rem != null) "${contract.dueAtJalali} • $rem" else contract.dueAtJalali,
                                            fontFamily = VistaFontFamily,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = colors.onSurface,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Contextual notice for termination / dispute
                    if (status == MicroContractPayload.STATUS_TERMINATED) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = colors.error.copy(alpha = 0.08f),
                            border = BorderStroke(0.6.dp, colors.error.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "اقاله دوطرفه: ${contract.terminationReason.ifBlank { "این قول‌نامه فسخ شده است." }}",
                                fontFamily = VistaFontFamily,
                                fontSize = 10.5.sp,
                                lineHeight = 16.sp,
                                color = colors.error,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                            )
                        }
                    } else if (status == MicroContractPayload.STATUS_TERMINATION_REQUESTED) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = vista.warning.copy(alpha = 0.08f),
                            border = BorderStroke(0.6.dp, vista.warning.copy(alpha = 0.28f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "درخواست فسخ: ${contract.terminationReason.ifBlank { "در انتظار تأیید طرف مقابل" }}",
                                fontFamily = VistaFontFamily,
                                fontSize = 10.5.sp,
                                lineHeight = 16.sp,
                                color = colors.onSurface,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                            )
                        }
                    } else if (status == MicroContractPayload.STATUS_DISPUTED) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFFEA580C).copy(alpha = 0.09f),
                            border = BorderStroke(0.6.dp, Color(0xFFEA580C).copy(alpha = 0.28f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "اختلاف ثبت‌شده: ${contract.disputeReason.ifBlank { "نیازمند بررسی" }}",
                                fontFamily = VistaFontFamily,
                                fontSize = 10.5.sp,
                                lineHeight = 16.sp,
                                color = Color(0xFFEA580C),
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                            )
                        }
                    }

                    // Dual Signature Rail
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            SignaturePartyRow(
                                name = partyADisplay,
                                signed = isPartyAVerified,
                                pendingLabel = "نامعتبر",
                            )
                            HorizontalDivider(thickness = 0.5.dp, color = colors.outlineVariant.copy(alpha = 0.6f))
                            SignaturePartyRow(
                                name = partyBDisplay,
                                signed = isPartyBVerified,
                                pendingLabel = when (status) {
                                    MicroContractPayload.STATUS_REJECTED -> "رد شد"
                                    MicroContractPayload.STATUS_WITHDRAWN -> "لغو شد"
                                    MicroContractPayload.STATUS_EXPIRED -> "منقضی"
                                    else -> "در انتظار امضا"
                                },
                            )
                        }
                    }

                    // Action Buttons
                    if (canCounterSign) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            ContractPrimaryButton(
                                text = "امضا و مهر کردن",
                                icon = Icons.Rounded.Fingerprint,
                                onClick = {
                                    haptics.confirm()
                                    onCounterSign(contract)
                                },
                                modifier = Modifier.weight(1f),
                            )
                            Surface(
                                shape = RoundedCornerShape(11.dp),
                                color = colors.surfaceVariant,
                                border = BorderStroke(0.6.dp, colors.outlineVariant),
                                modifier = Modifier
                                    .vistaPressScale(0.95f)
                                    .clip(RoundedCornerShape(11.dp))
                                    .clickable {
                                        haptics.tap()
                                        onReject(contract)
                                    },
                            ) {
                                Text(
                                    text = "رد",
                                    fontFamily = VistaFontFamily,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.error,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                )
                            }
                        }
                    } else if (canWithdraw) {
                        ContractOutlineButton(
                            text = "لغو پیشنهاد",
                            icon = Icons.AutoMirrored.Rounded.Undo,
                            tint = colors.onSurfaceVariant,
                            onClick = {
                                haptics.tap()
                                onWithdraw(contract)
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else if (canRespondTermination) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(11.dp),
                                color = colors.error,
                                modifier = Modifier
                                    .weight(1f)
                                    .vistaPressScale(0.96f)
                                    .clip(RoundedCornerShape(11.dp))
                                    .clickable {
                                        haptics.confirm()
                                        onConfirmTermination(contract)
                                    },
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 9.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Rounded.Block, null, tint = Color.White, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = "تأیید فسخ (اقاله)",
                                        fontFamily = VistaFontFamily,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(11.dp),
                                color = colors.surfaceVariant,
                                border = BorderStroke(0.6.dp, colors.outlineVariant),
                                modifier = Modifier
                                    .vistaPressScale(0.95f)
                                    .clip(RoundedCornerShape(11.dp))
                                    .clickable {
                                        haptics.tap()
                                        onRejectTermination(contract)
                                    },
                            ) {
                                Text(
                                    text = "مخالفت",
                                    fontFamily = VistaFontFamily,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                )
                            }
                        }
                    } else if (isTermRequester) {
                        ContractOutlineButton(
                            text = "انصراف از درخواست فسخ",
                            icon = Icons.AutoMirrored.Rounded.Undo,
                            tint = colors.onSurface,
                            onClick = {
                                haptics.tap()
                                onCancelTermination(contract)
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else if (canMarkCompleted || canRequestTermination) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            if (canMarkCompleted) {
                                ContractPrimaryButton(
                                    text = "تأیید انجام",
                                    icon = Icons.Rounded.CheckCircle,
                                    onClick = {
                                        haptics.confirm()
                                        onMarkCompleted(contract)
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (canRequestTermination) {
                                ContractOutlineButton(
                                    text = "درخواست فسخ",
                                    icon = Icons.Rounded.Block,
                                    tint = colors.error,
                                    onClick = {
                                        haptics.tap()
                                        onRequestTermination(contract)
                                    },
                                    modifier = if (canMarkCompleted) Modifier else Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }

                    // Footer: Ed25519 lock + dispute link + official web print receipt
                    HorizontalDivider(thickness = 0.5.dp, color = colors.outlineVariant.copy(alpha = 0.6f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Rounded.Lock, null, tint = colors.onSurfaceVariant, modifier = Modifier.size(11.dp))
                            Text(
                                text = "Ed25519",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 9.5.sp,
                                color = colors.onSurfaceVariant,
                            )
                            if (canDispute) {
                                Text("•", fontSize = 10.sp, color = colors.onSurfaceVariant)
                                Text(
                                    text = "اعلام اختلاف",
                                    fontFamily = VistaFontFamily,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFFEA580C),
                                    modifier = Modifier.clickable {
                                        haptics.tap()
                                        onDispute(contract)
                                    },
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    haptics.tap()
                                    onOpenReceipt(contract)
                                }
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                        ) {
                            Icon(Icons.Rounded.Print, null, tint = colors.onSurface, modifier = Modifier.size(13.dp))
                            Text(
                                text = "جزئیات و چاپ وب",
                                fontFamily = VistaFontFamily,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.onSurface,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ContractPrimaryButton(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(11.dp),
        color = colors.onSurface,
        modifier = modifier
            .vistaPressScale(0.96f)
            .clip(RoundedCornerShape(11.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(vertical = 9.dp, horizontal = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, null, tint = colors.surface, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(5.dp))
            Text(
                text = text,
                fontFamily = VistaFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.5.sp,
                color = colors.surface,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ContractOutlineButton(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(11.dp),
        color = colors.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(0.6.dp, colors.outlineVariant),
        modifier = modifier
            .vistaPressScale(0.96f)
            .clip(RoundedCornerShape(11.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(vertical = 9.dp, horizontal = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(5.dp))
            Text(
                text = text,
                fontFamily = VistaFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.5.sp,
                color = tint,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SignaturePartyRow(
    name: String,
    signed: Boolean,
    pendingLabel: String,
) {
    val colors = MaterialTheme.colorScheme
    val success = MaterialTheme.vistaColors.success
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = name,
            fontFamily = VistaFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp,
            color = colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(6.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Verified,
                contentDescription = null,
                tint = if (signed) success else colors.onSurfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.size(12.dp),
            )
            Text(
                text = if (signed) "امضاشده" else pendingLabel,
                fontFamily = VistaFontFamily,
                fontSize = 10.sp,
                fontWeight = if (signed) FontWeight.SemiBold else FontWeight.Normal,
                color = if (signed) success else colors.onSurfaceVariant,
            )
        }
    }
}
