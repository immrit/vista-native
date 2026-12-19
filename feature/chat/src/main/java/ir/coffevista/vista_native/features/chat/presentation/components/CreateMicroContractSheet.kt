package ir.coffevista.vista_native.features.chat.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.coffevista.vista_native.core.common.toJalali
import ir.coffevista.vista_native.core.designsystem.component.rememberVistaHaptics
import ir.coffevista.vista_native.core.designsystem.icon.VistaIcons
import ir.coffevista.vista_native.core.designsystem.motion.vistaPressScale
import ir.coffevista.vista_native.core.designsystem.theme.VistaFontFamily
import ir.coffevista.vista_native.core.designsystem.theme.vistaColors
import java.time.Instant
import java.time.ZoneId

private data class DueOption(
    val daysFromNow: Int?,
    val label: String,
)

private val DUE_OPTIONS = listOf(
    DueOption(null, "بدون سررسید"),
    DueOption(1, "فردا"),
    DueOption(3, "۳ روز دیگر"),
    DueOption(7, "۱ هفته دیگر"),
    DueOption(14, "۲ هفته دیگر"),
    DueOption(30, "۱ ماه دیگر"),
)

/**
 * شیت حرفه‌ای ساخت «قول‌نامه رمزنگاری‌شده با Ed25519» به سبک فرم‌های گروه‌بندی‌شده تلگرام.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateMicroContractSheet(
    visible: Boolean,
    partnerName: String,
    onCreateAndSign: (
        title: String,
        terms: String,
        amountLabel: String,
        dueAtEpochMillis: Long?,
        dueAtJalali: String,
    ) -> Unit,
    onDismiss: () -> Unit,
) {
    if (!visible) return

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = rememberVistaHaptics()
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    var title by remember { mutableStateOf("") }
    var terms by remember { mutableStateOf("") }
    var amountLabel by remember { mutableStateOf("") }
    var selectedDueIdx by remember { mutableIntStateOf(2) } // Default: 3 days

    val selectedDue = DUE_OPTIONS[selectedDueIdx]
    val tehranZone = remember { ZoneId.of("Asia/Tehran") }
    val (dueEpochMillis, dueJalaliLabel) = remember(selectedDue) {
        val days = selectedDue.daysFromNow
        if (days == null) {
            null to ""
        } else {
            val target = Instant.now().plusSeconds(days * 86_400L)
            target.toEpochMilli() to target.atZone(tehranZone).toJalali().display()
        }
    }

    val canSubmit = title.trim().length >= 3 && terms.trim().length >= 5

    val sheetSurface = if (isDark) Color(0xFF14171E) else Color(0xFFF2F4F7)
    val groupSurface = if (isDark) Color(0xFF1D212A) else Color(0xFFFFFFFF)
    val hairlineDivider = if (isDark) Color.White.copy(alpha = 0.07f) else Color.Black.copy(alpha = 0.07f)
    val viuBlue = MaterialTheme.vistaColors.viuBlue

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetSurface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 4.dp)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.30f)),
            )
        },
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.vistaColors.viuBlueContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = VistaIcons.SealContract,
                            contentDescription = null,
                            tint = viuBlue,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ثبت قول‌نامه با ${partnerName.ifBlank { "مخاطب" }}",
                            fontFamily = VistaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.5.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "پس از امضای دوطرفه با Ed25519 قابل ویرایش یا حذف نیست",
                            fontFamily = VistaFontFamily,
                            fontSize = 11.sp,
                            color = MaterialTheme.vistaColors.success,
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "بستن",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                Text(
                    text = "مشخصات توافق",
                    fontFamily = VistaFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = viuBlue,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                )

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = groupSurface,
                    border = BorderStroke(0.6.dp, hairlineDivider),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        GroupedContractField(
                            label = "موضوع توافق",
                            placeholder = "مثلاً: طراحی رابط کاربری یا امانت مبلغ",
                            value = title,
                            onValueChange = { if (it.length <= 80) title = it },
                            singleLine = true,
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 16.dp),
                            thickness = 0.5.dp,
                            color = hairlineDivider,
                        )
                        GroupedContractField(
                            label = "شرح تعهدات دو طرف",
                            placeholder = "جزئیات دقیق تحویل، شرایط یا زمان‌بندی را بنویسید...",
                            value = terms,
                            onValueChange = { if (it.length <= 600) terms = it },
                            singleLine = false,
                            minHeight = 76.dp,
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 16.dp),
                            thickness = 0.5.dp,
                            color = hairlineDivider,
                        )
                        GroupedContractField(
                            label = "مبلغ یا شرط مالی (اختیاری)",
                            placeholder = "مثلاً: ۵ میلیون تومان یا بدون مبلغ",
                            value = amountLabel,
                            onValueChange = { if (it.length <= 60) amountLabel = it },
                            singleLine = true,
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "تاریخ سررسید (تقویم شمسی)",
                        fontFamily = VistaFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = viuBlue,
                    )
                    if (dueJalaliLabel.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = dueJalaliLabel,
                                fontFamily = VistaFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    DUE_OPTIONS.forEachIndexed { idx, opt ->
                        val selected = selectedDueIdx == idx
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) viuBlue else groupSurface,
                            border = BorderStroke(
                                0.7.dp,
                                if (selected) Color.Transparent else hairlineDivider,
                            ),
                            modifier = Modifier
                                .vistaPressScale(0.95f)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable {
                                    haptics.tap()
                                    selectedDueIdx = idx
                                },
                        ) {
                            Text(
                                text = opt.label,
                                fontFamily = VistaFontFamily,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) MaterialTheme.vistaColors.onViuBlue else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.vistaColors.success.copy(alpha = 0.10f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.vistaColors.success,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "متن و تاریخ با کلید خصوصی Ed25519 ذخیره شده در سخت‌افزار گوشی شما امضا می‌شود.",
                            fontFamily = VistaFontFamily,
                            fontSize = 11.sp,
                            lineHeight = 16.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                Button(
                    onClick = {
                        haptics.confirm()
                        onCreateAndSign(
                            title.trim(),
                            terms.trim(),
                            amountLabel.trim(),
                            dueEpochMillis,
                            dueJalaliLabel,
                        )
                    },
                    enabled = canSubmit,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = viuBlue,
                        contentColor = MaterialTheme.vistaColors.onViuBlue,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .vistaPressScale(0.97f, enabled = canSubmit),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Fingerprint,
                        contentDescription = null,
                        modifier = Modifier.size(19.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "امضا و ارسال قول‌نامه",
                        fontFamily = VistaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                    )
                }

                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun GroupedContractField(
    label: String,
    placeholder: String,
    value: String,
    onValueChange: (String) -> Unit,
    singleLine: Boolean,
    minHeight: androidx.compose.ui.unit.Dp = 36.dp,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 11.dp),
    ) {
        Text(
            text = label,
            fontFamily = VistaFontFamily,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(androidx.compose.ui.unit.Dp.Unspecified),
        ) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    fontFamily = VistaFontFamily,
                    fontSize = 13.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = singleLine,
                textStyle = TextStyle(
                    fontFamily = VistaFontFamily,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                ),
                cursorBrush = SolidColor(MaterialTheme.vistaColors.viuBlue),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = if (singleLine) 0.dp else 6.dp),
            )
        }
    }
}
