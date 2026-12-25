package ir.coffevista.vista_native.features.chat.presentation.components

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.material.icons.rounded.AttachFile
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.coffevista.vista_native.core.common.toJalali
import ir.coffevista.vista_native.core.designsystem.component.rememberVistaHaptics
import ir.coffevista.vista_native.core.designsystem.icon.VistaIcons
import ir.coffevista.vista_native.core.designsystem.motion.vistaPressScale
import ir.coffevista.vista_native.core.designsystem.theme.VistaFontFamily
import ir.coffevista.vista_native.features.chat.domain.model.MicroContractCodec
import ir.coffevista.vista_native.features.chat.domain.model.MicroContractPayload
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class DueOption(val daysFromNow: Int?, val label: String)

private val DUE_OPTIONS = listOf(
    DueOption(null, "بدون سررسید"),
    DueOption(1, "فردا"),
    DueOption(3, "۳ روز"),
    DueOption(7, "۱ هفته"),
    DueOption(14, "۲ هفته"),
    DueOption(30, "۱ ماه"),
)

private data class ContractTemplate(
    val category: String,
    val titleHint: String,
    val termsTemplate: String,
)

private val CONTRACT_TEMPLATES = listOf(
    ContractTemplate(
        category = MicroContractPayload.CATEGORY_FREELANCE,
        titleHint = "انجام پروژه و تحویل خروجی",
        termsTemplate = "متعهد می‌شوم خروجی توافق‌شده را مطابق مشخصات و زمان‌بندی مقرر تحویل دهم. اصلاحات تا ۲ مرحله شامل توافق است.",
    ),
    ContractTemplate(
        category = MicroContractPayload.CATEGORY_SALE,
        titleHint = "خرید و فروش کالا یا خدمات",
        termsTemplate = "فروشنده متعهد است کالا یا خدمت را سالم و مطابق توضیحات تحویل دهد و خریدار مبلغ توافق‌شده را پرداخت نماید.",
    ),
    ContractTemplate(
        category = MicroContractPayload.CATEGORY_LOAN,
        titleHint = "امانت یا قرض مبلغ / وسیله",
        termsTemplate = "مبلغ یا وسیله ذکرشده به‌صورت امانت تحویل داده شده و دریافت‌کننده متعهد به بازگرداندن کامل آن تا سررسید است.",
    ),
    ContractTemplate(
        category = MicroContractPayload.CATEGORY_GENERAL,
        titleHint = "",
        termsTemplate = "",
    ),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateMicroContractSheet(
    visible: Boolean,
    partnerName: String,
    onCreateAndSign: (
        category: String,
        title: String,
        terms: String,
        amountLabel: String,
        dueAtEpochMillis: Long?,
        dueAtJalali: String,
        attachmentName: String,
        attachmentSha256: String,
    ) -> Unit,
    onDismiss: () -> Unit,
) {
    if (!visible) return

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = rememberVistaHaptics()
    val colors = MaterialTheme.colorScheme

    var step by remember { mutableIntStateOf(0) } // 0 = form, 1 = review
    var category by remember { mutableStateOf(MicroContractPayload.CATEGORY_GENERAL) }
    var title by remember { mutableStateOf("") }
    var terms by remember { mutableStateOf("") }
    var amountLabel by remember { mutableStateOf("") }
    var selectedDueIdx by remember { mutableIntStateOf(3) }
    var attachmentName by remember { mutableStateOf("") }
    var attachmentSha256 by remember { mutableStateOf("") }
    var hashingFile by remember { mutableStateOf(false) }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        hashingFile = true
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val displayName = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                        if (c.moveToFirst()) c.getString(0) else null
                    } ?: "attachment"
                    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: ByteArray(0)
                    displayName to MicroContractCodec.sha256Hex(bytes)
                }.getOrNull()
            }
            if (result != null) {
                attachmentName = result.first
                attachmentSha256 = result.second
            }
            hashingFile = false
        }
    }

    val selectedDue = DUE_OPTIONS[selectedDueIdx]
    val tehranZone = remember { ZoneId.of("Asia/Tehran") }
    val (dueEpochMillis, dueJalaliLabel) = remember(selectedDue) {
        val days = selectedDue.daysFromNow
        if (days == null) null to ""
        else {
            val target = Instant.now().plusSeconds(days * 86_400L)
            target.toEpochMilli() to target.atZone(tehranZone).toJalali().display()
        }
    }

    val canSubmit = title.trim().length >= 3 && terms.trim().length >= 5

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
                    .imePadding()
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
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surfaceVariant),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(VistaIcons.SealContract, null, tint = colors.onSurface, modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (step == 0) "قول‌نامه با ${partnerName.ifBlank { "مخاطب" }}" else "پیش‌نمایش و تأیید نهایی",
                            fontFamily = VistaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = colors.onSurface,
                        )
                        Text(
                            text = "کد رهگیری رسمی • امضای Ed25519 • قابل چاپ A4 در وب",
                            fontFamily = VistaFontFamily,
                            fontSize = 10.5.sp,
                            color = colors.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Rounded.Close, "بستن", tint = colors.onSurfaceVariant, modifier = Modifier.size(20.dp))
                    }
                }

                Spacer(Modifier.height(14.dp))

                if (step == 0) {
                    Text(
                        text = "الگوی سریع",
                        fontFamily = VistaFontFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        CONTRACT_TEMPLATES.forEach { tpl ->
                            val selected = category == tpl.category
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) colors.onSurface else colors.surfaceVariant.copy(alpha = 0.6f),
                                border = BorderStroke(0.6.dp, if (selected) colors.onSurface else colors.outlineVariant),
                                modifier = Modifier
                                    .vistaPressScale(0.95f)
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable {
                                        haptics.tap()
                                        category = tpl.category
                                        if (tpl.titleHint.isNotBlank() && title.isBlank()) title = tpl.titleHint
                                        if (tpl.termsTemplate.isNotBlank() && terms.isBlank()) terms = tpl.termsTemplate
                                    },
                            ) {
                                Text(
                                    text = MicroContractCodec.categoryLabel(tpl.category),
                                    fontFamily = VistaFontFamily,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) colors.surface else colors.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(0.7.dp, colors.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            GroupedContractField(
                                label = "موضوع توافق",
                                placeholder = "مثلاً: طراحی رابط کاربری یا امانت مبلغ",
                                value = title,
                                onValueChange = { if (it.length <= 100) title = it },
                                singleLine = true,
                            )
                            HorizontalDivider(modifier = Modifier.padding(start = 14.dp), thickness = 0.5.dp, color = colors.outlineVariant)
                            GroupedContractField(
                                label = "شرح کامل تعهدات",
                                placeholder = "جزئیات دقیق تحویل، شرایط و زمان‌بندی...",
                                value = terms,
                                onValueChange = { if (it.length <= 1500) terms = it },
                                singleLine = false,
                            )
                            HorizontalDivider(modifier = Modifier.padding(start = 14.dp), thickness = 0.5.dp, color = colors.outlineVariant)
                            GroupedContractField(
                                label = "مبلغ یا شرط مالی (اختیاری)",
                                placeholder = "مثلاً: ۱۰ میلیون تومان یا بدون مبلغ",
                                value = amountLabel,
                                onValueChange = { if (it.length <= 80) amountLabel = it },
                                singleLine = true,
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "تاریخ سررسید (شمسی)",
                            fontFamily = VistaFontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurfaceVariant,
                        )
                        if (dueJalaliLabel.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Rounded.CalendarMonth, null, tint = colors.onSurfaceVariant, modifier = Modifier.size(13.dp))
                                Text(
                                    text = dueJalaliLabel,
                                    fontFamily = VistaFontFamily,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.onSurface,
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        DUE_OPTIONS.forEachIndexed { idx, opt ->
                            val selected = selectedDueIdx == idx
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) colors.onSurface else colors.surfaceVariant.copy(alpha = 0.6f),
                                border = BorderStroke(0.6.dp, if (selected) colors.onSurface else colors.outlineVariant),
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
                                    fontSize = 11.5.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) colors.surface else colors.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // Optional attachment SHA-256 fingerprint
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.surfaceVariant.copy(alpha = 0.35f),
                        border = BorderStroke(0.7.dp, colors.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { filePicker.launch(arrayOf("image/*", "application/pdf")) },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.AttachFile, null, tint = colors.onSurfaceVariant, modifier = Modifier.size(17.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = when {
                                        hashingFile -> "در حال محاسبه هش SHA-256..."
                                        attachmentName.isNotBlank() -> attachmentName
                                        else -> "پیوست فایل مرجع (اختیاری • فقط هش ذخیره می‌شود)"
                                    },
                                    fontFamily = VistaFontFamily,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (attachmentSha256.isNotBlank()) {
                                    Text(
                                        text = attachmentSha256.take(24) + "…",
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 10.sp,
                                        color = colors.onSurfaceVariant,
                                    )
                                }
                            }
                            if (attachmentSha256.isNotBlank()) {
                                IconButton(
                                    onClick = {
                                        attachmentName = ""
                                        attachmentSha256 = ""
                                    },
                                    modifier = Modifier.size(26.dp),
                                ) {
                                    Icon(Icons.Rounded.Close, "حذف پیوست", tint = colors.onSurfaceVariant, modifier = Modifier.size(15.dp))
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    Button(
                        onClick = {
                            haptics.tap()
                            step = 1
                        },
                        enabled = canSubmit && !hashingFile,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.onSurface,
                            contentColor = colors.surface,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .vistaPressScale(0.97f, enabled = canSubmit),
                    ) {
                        Text(
                            text = "بررسی و پیش‌نمایش قبل از امضا",
                            fontFamily = VistaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                        )
                    }
                    if (!canSubmit) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "برای ادامه، موضوع (حداقل ۳ کاراکتر) و شرح تعهدات (حداقل ۵ کاراکتر) را وارد کنید.",
                            fontFamily = VistaFontFamily,
                            fontSize = 11.sp,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                    }
                } else {
                    // Step 2: Review & Confirm
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(0.7.dp, colors.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "${MicroContractCodec.categoryLabel(category)} • طرف دوم: ${partnerName.ifBlank { "مخاطب" }}",
                                fontFamily = VistaFontFamily,
                                fontSize = 11.sp,
                                color = colors.onSurfaceVariant,
                            )
                            Text(
                                text = title.trim(),
                                fontFamily = VistaFontFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.onSurface,
                            )
                            Text(
                                text = terms.trim(),
                                fontFamily = VistaFontFamily,
                                fontSize = 12.5.sp,
                                lineHeight = 19.sp,
                                color = colors.onSurface,
                            )
                            HorizontalDivider(thickness = 0.5.dp, color = colors.outlineVariant)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "مبلغ: ${amountLabel.ifBlank { "بدون مبلغ" }}",
                                    fontFamily = VistaFontFamily,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.onSurface,
                                )
                                Text(
                                    text = "سررسید: ${dueJalaliLabel.ifBlank { "بدون سررسید" }}",
                                    fontFamily = VistaFontFamily,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.onSurface,
                                )
                            }
                            if (attachmentSha256.isNotBlank()) {
                                Text(
                                    text = "پیوست: $attachmentName (${attachmentSha256.take(12)}…)",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp,
                                    color = colors.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier.padding(horizontal = 4.dp),
                    ) {
                        Icon(Icons.Rounded.Lock, null, tint = colors.onSurfaceVariant, modifier = Modifier.size(15.dp))
                        Text(
                            text = "پس از امضای طرف مقابل، سند قفل شده و فقط با اقاله (فسخ دوطرفه Ed25519) قابل ابطال است.",
                            fontFamily = VistaFontFamily,
                            fontSize = 11.sp,
                            lineHeight = 16.sp,
                            color = colors.onSurfaceVariant,
                        )
                    }

                    Spacer(Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { step = 0 },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(0.8.dp, colors.outlineVariant),
                            modifier = Modifier.height(48.dp),
                        ) {
                            Text("ویرایش", fontFamily = VistaFontFamily, fontWeight = FontWeight.Bold, color = colors.onSurface)
                        }
                        Button(
                            onClick = {
                                haptics.confirm()
                                onCreateAndSign(
                                    category,
                                    title.trim(),
                                    terms.trim(),
                                    amountLabel.trim(),
                                    dueEpochMillis,
                                    dueJalaliLabel,
                                    attachmentName,
                                    attachmentSha256,
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.onSurface,
                                contentColor = colors.surface,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .vistaPressScale(0.97f),
                        ) {
                            Icon(Icons.Rounded.Fingerprint, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(7.dp))
                            Text(
                                text = "امضا و ارسال قول‌نامه",
                                fontFamily = VistaFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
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
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Text(
            text = label,
            fontFamily = VistaFontFamily,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = colors.onSurfaceVariant,
        )
        Spacer(Modifier.height(4.dp))
        Box(modifier = Modifier.fillMaxWidth()) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    fontFamily = VistaFontFamily,
                    fontSize = 13.sp,
                    color = colors.onSurfaceVariant.copy(alpha = 0.55f),
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = singleLine,
                textStyle = TextStyle(
                    fontFamily = VistaFontFamily,
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp,
                    color = colors.onSurface,
                ),
                cursorBrush = SolidColor(colors.onSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = if (singleLine) 0.dp else 10.dp),
            )
        }
    }
}
