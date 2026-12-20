package ir.coffevista.vista_native.features.chat.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.coffevista.vista_native.core.designsystem.component.rememberVistaHaptics
import ir.coffevista.vista_native.core.designsystem.theme.VistaFontFamily
import ir.coffevista.vista_native.features.chat.domain.model.MicroContractPayload

enum class ContractActionSheetMode {
    REJECT_DRAFT,
    REQUEST_TERMINATION,
    CONFIRM_TERMINATION,
    REJECT_TERMINATION,
    DISPUTE,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TerminateMicroContractSheet(
    contract: MicroContractPayload?,
    mode: ContractActionSheetMode?,
    onConfirm: (MicroContractPayload, ContractActionSheetMode, String) -> Unit,
    onDismiss: () -> Unit,
) {
    if (contract == null || mode == null) return

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = rememberVistaHaptics()
    val colors = MaterialTheme.colorScheme
    var reason by remember(contract.id, mode) { mutableStateOf("") }

    val (title, subtitle, cta, requiredMin, isDanger) = when (mode) {
        ContractActionSheetMode.REJECT_DRAFT -> Tuple5(
            "رد پیشنهاد قول‌نامه",
            "می‌توانید دلیل رد پیشنهاد را ثبت کنید (اختیاری).",
            "ثبت رد پیشنهاد",
            0,
            true,
        )
        ContractActionSheetMode.REQUEST_TERMINATION -> Tuple5(
            "درخواست فسخ دوطرفه (اقاله)",
            "این درخواست با کلید Ed25519 شما امضا می‌شود و پس از تأیید طرف مقابل نهایی خواهد شد.",
            "امضا و ثبت درخواست فسخ",
            3,
            true,
        )
        ContractActionSheetMode.CONFIRM_TERMINATION -> Tuple5(
            "تأیید نهایی فسخ (اقاله دوطرفه)",
            "با امضای این الحاقیه، قول‌نامه رسماً باطل و در استعلام آنلاین با واترمارک «فسخ‌شده» نمایش داده می‌شود.",
            "امضای اقاله و فسخ نهایی",
            0,
            true,
        )
        ContractActionSheetMode.REJECT_TERMINATION -> Tuple5(
            "مخالفت با درخواست فسخ",
            "قول‌نامه در وضعیت معتبر باقی می‌ماند و این مخالفت در تاریخچه وقایع ثبت می‌شود.",
            "ثبت مخالفت",
            0,
            false,
        )
        ContractActionSheetMode.DISPUTE -> Tuple5(
            "ثبت اعلام اختلاف رسمی",
            "در صورت عدم توافق یا گذشت سررسید، می‌توانید وضعیت اختلاف را ثبت کنید تا در گواهی و چاپ رسمی نمایش داده شود.",
            "ثبت اعلام اختلاف",
            5,
            true,
        )
    }

    val needsReason = mode != ContractActionSheetMode.CONFIRM_TERMINATION
    val canSubmit = reason.trim().length >= requiredMin

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 4.dp)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(colors.onSurfaceVariant.copy(alpha = 0.28f)),
            )
        },
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.error.copy(alpha = 0.10f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (mode == ContractActionSheetMode.DISPUTE) Icons.Rounded.ReportProblem else Icons.Rounded.Block,
                            contentDescription = null,
                            tint = colors.error,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            fontFamily = VistaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = colors.onSurface,
                        )
                        Text(
                            text = "${contract.title} • ${contract.displayTrackingCode}",
                            fontFamily = VistaFontFamily,
                            fontSize = 11.sp,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Rounded.Close, "بستن", tint = colors.onSurfaceVariant, modifier = Modifier.size(20.dp))
                    }
                }

                Text(
                    text = subtitle,
                    fontFamily = VistaFontFamily,
                    fontSize = 12.sp,
                    lineHeight = 19.sp,
                    color = colors.onSurfaceVariant,
                )

                if (mode == ContractActionSheetMode.CONFIRM_TERMINATION && contract.terminationReason.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.error.copy(alpha = 0.08f),
                        border = BorderStroke(0.6.dp, colors.error.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "دلیل ثبت‌شده توسط درخواست‌دهنده:",
                                fontFamily = VistaFontFamily,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.error,
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = contract.terminationReason,
                                fontFamily = VistaFontFamily,
                                fontSize = 12.sp,
                                color = colors.onSurface,
                            )
                        }
                    }
                }

                if (needsReason) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(0.7.dp, colors.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                            if (reason.isEmpty()) {
                                Text(
                                    text = if (requiredMin > 0) "دلیل خود را شفاف بنویسید (الزامی)..." else "توضیح اختیاری...",
                                    fontFamily = VistaFontFamily,
                                    fontSize = 12.5.sp,
                                    color = colors.onSurfaceVariant.copy(alpha = 0.55f),
                                )
                            }
                            BasicTextField(
                                value = reason,
                                onValueChange = { if (it.length <= 500) reason = it },
                                textStyle = TextStyle(
                                    fontFamily = VistaFontFamily,
                                    fontSize = 13.sp,
                                    lineHeight = 19.sp,
                                    color = colors.onSurface,
                                ),
                                cursorBrush = SolidColor(colors.onSurface),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(72.dp),
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(13.dp),
                        border = BorderStroke(0.8.dp, colors.outlineVariant),
                        modifier = Modifier.height(46.dp),
                    ) {
                        Text("انصراف", fontFamily = VistaFontFamily, fontWeight = FontWeight.Bold, color = colors.onSurface)
                    }
                    Button(
                        onClick = {
                            haptics.confirm()
                            onConfirm(contract, mode, reason.trim())
                        },
                        enabled = canSubmit,
                        shape = RoundedCornerShape(13.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isDanger) colors.error else colors.onSurface,
                            contentColor = if (isDanger) Color.White else colors.surface,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp),
                    ) {
                        Text(cta, fontFamily = VistaFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }

                Spacer(Modifier.height(4.dp))
            }
        }
    }
}

private data class Tuple5<A, B, C, D, E>(val a: A, val b: B, val c: C, val d: D, val e: E)
