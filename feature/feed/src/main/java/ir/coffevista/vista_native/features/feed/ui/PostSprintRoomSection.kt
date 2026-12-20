package ir.coffevista.vista_native.features.feed.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.coffevista.vista_native.core.common.toPersianDigits
import ir.coffevista.vista_native.core.designsystem.component.rememberVistaHaptics
import ir.coffevista.vista_native.core.designsystem.motion.vistaPressScale
import ir.coffevista.vista_native.core.designsystem.theme.vistaColors
import ir.coffevista.vista_native.core.designsystem.tokens.VistaBrandColors
import ir.coffevista.vista_native.features.feed.data.PostSprintRoomDto
import kotlinx.coroutines.delay

@Composable
internal fun PostSprintRoomSection(
    sprintState: PostSprintUiState,
    onOpenCreateSheet: () -> Unit,
    onJoinRoom: (PostSprintRoomDto) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tonalSurface = MaterialTheme.colorScheme.surfaceVariant
    val hairline = MaterialTheme.colorScheme.outlineVariant
    val inkPrimary = MaterialTheme.colorScheme.onSurface
    val inkSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    val coral = MaterialTheme.vistaColors.coral
    val green = MaterialTheme.vistaColors.success
    val haptics = rememberVistaHaptics()

    val room = sprintState.room ?: return
    var remainingSeconds by rememberSaveable(room.id, room.remainingSeconds) {
        mutableLongStateOf(room.remainingSeconds)
    }
    LaunchedEffect(room.id, room.status, room.remainingSeconds) {
        remainingSeconds = room.remainingSeconds
        while (room.status == "active" && remainingSeconds > 0L) {
            delay(1000L)
            remainingSeconds = (remainingSeconds - 1L).coerceAtLeast(0L)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        when {
            room.status == "active" && remainingSeconds > 0L -> {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = tonalSurface,
                    border = BorderStroke(0.5.dp, hairline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.Bolt, contentDescription = null, tint = coral, modifier = Modifier.size(16.dp))
                            Text(
                                text = "اتاق اسپرینت فعال",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = inkPrimary,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = formatSprintRemainingText(remainingSeconds),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = inkSecondary,
                            )
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = hairline)
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = room.topic,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = inkPrimary,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Icon(
                                        Icons.Rounded.Groups,
                                        contentDescription = null,
                                        tint = inkSecondary,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Text(
                                        text = "${room.participantCount.toString().toPersianDigits()} مشارکت‌کننده • ${room.durationMinutes.toString().toPersianDigits()} دقیقه",
                                        fontSize = 11.5.sp,
                                        color = inkSecondary,
                                    )
                                }
                                Button(
                                    onClick = {
                                        haptics.confirm()
                                        onJoinRoom(room)
                                    },
                                    enabled = !sprintState.isSubmitting,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary,
                                    ),
                                ) {
                                    Text(
                                        text = if (sprintState.isSubmitting) "در حال ورود…" else "ورود به اتاق",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                val summary = room.summary
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = tonalSurface,
                    border = BorderStroke(0.5.dp, hairline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = inkSecondary, modifier = Modifier.size(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (summary?.usedAi == true) "جمع‌بندی هوشمند اسپرینت قبلی" else "جمع‌بندی اسپرینت قبلی",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = inkSecondary,
                                )
                                Text(
                                    text = room.topic,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = inkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(0.5.dp, hairline),
                                modifier = Modifier
                                    .vistaPressScale()
                                    .clickable(enabled = !sprintState.isSubmitting) {
                                        haptics.tap()
                                        onOpenCreateSheet()
                                    },
                            ) {
                                Text(
                                    text = "اسپرینت جدید",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = inkPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                )
                            }
                        }

                        if (summary != null) {
                            HorizontalDivider(thickness = 0.5.dp, color = hairline)
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                if (summary.overview.isNotBlank()) {
                                    Text(
                                        text = summary.overview,
                                        fontSize = 13.sp,
                                        lineHeight = 20.sp,
                                        color = inkPrimary.copy(alpha = 0.92f),
                                    )
                                }
                                summary.consensusPoints.forEach { pt ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = green,
                                            modifier = Modifier.padding(top = 2.dp).size(14.dp),
                                        )
                                        Text(
                                            text = pt,
                                            fontSize = 12.5.sp,
                                            lineHeight = 19.sp,
                                            color = inkPrimary,
                                        )
                                    }
                                }
                                summary.keyQuotes.forEach { quote ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(
                                            Icons.Rounded.FormatQuote,
                                            contentDescription = null,
                                            tint = inkSecondary,
                                            modifier = Modifier.padding(top = 2.dp).size(14.dp),
                                        )
                                        Text(
                                            text = quote,
                                            fontSize = 12.sp,
                                            color = inkSecondary,
                                        )
                                    }
                                }
                                if (summary.actionItems.isNotEmpty()) {
                                    HorizontalDivider(thickness = 0.5.dp, color = hairline)
                                    summary.actionItems.forEach { action ->
                                        Text(
                                            text = "• $action",
                                            fontSize = 12.sp,
                                            lineHeight = 18.sp,
                                            color = inkPrimary.copy(alpha = 0.88f),
                                        )
                                    }
                                }
                            }
                        } else {
                            HorizontalDivider(thickness = 0.5.dp, color = hairline)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "زمان این اتاق به پایان رسیده است.",
                                    fontSize = 12.sp,
                                    color = inkSecondary,
                                )
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(0.5.dp, hairline),
                                    modifier = Modifier
                                        .vistaPressScale()
                                        .clickable(enabled = !sprintState.isSubmitting) {
                                            haptics.tap()
                                            onJoinRoom(room)
                                        },
                                ) {
                                    Text(
                                        text = "مشاهده گفتگو",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = inkPrimary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun CreatePostSprintSheet(
    initialExcerpt: String,
    isSubmitting: Boolean,
    error: String? = null,
    onDismiss: () -> Unit,
    onSubmit: (topic: String, excerpt: String, durationMinutes: Int) -> Unit,
) {
    val haptics = rememberVistaHaptics()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sheetSurface = MaterialTheme.colorScheme.surface
    val tonalSurface = MaterialTheme.colorScheme.surfaceVariant
    val hairline = MaterialTheme.colorScheme.outlineVariant
    val inkPrimary = MaterialTheme.colorScheme.onSurface
    val inkSecondary = MaterialTheme.colorScheme.onSurfaceVariant

    var topic by rememberSaveable { mutableStateOf("") }
    var excerpt by rememberSaveable(initialExcerpt) {
        mutableStateOf(trimExcerptAtWordBoundary(initialExcerpt, 200))
    }
    var durationMinutes by rememberSaveable { mutableIntStateOf(60) }

    val durations = listOf(
        30 to "۳۰ دقیقه",
        60 to "۱ ساعت",
        180 to "۳ ساعت",
    )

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
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 16.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "اتاق اسپرینت",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = inkPrimary,
                        )
                        Text(
                            text = "ساخت گروه بحث زمان‌دار با جمع‌بندی هوشمند",
                            fontSize = 12.sp,
                            color = inkSecondary,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "بستن",
                            tint = inkSecondary,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = tonalSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                            Text(
                                text = "موضوع بحث",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = inkSecondary,
                            )
                            Spacer(Modifier.height(6.dp))
                            BasicTextField(
                                value = topic,
                                onValueChange = { if (it.length <= 120) topic = it },
                                textStyle = TextStyle(
                                    fontSize = 14.5.sp,
                                    color = inkPrimary,
                                    fontWeight = FontWeight.Medium,
                                ),
                                cursorBrush = SolidColor(inkPrimary),
                                modifier = Modifier.fillMaxWidth(),
                                decorationBox = { inner ->
                                    if (topic.isEmpty()) {
                                        Text(
                                            text = "مثلاً: بررسی راهکارهای پیاده‌سازی این ایده",
                                            fontSize = 14.sp,
                                            color = inkSecondary.copy(alpha = 0.6f),
                                        )
                                    }
                                    inner()
                                },
                            )
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = hairline)
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                            Text(
                                text = "پیش‌زمینه پست",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = inkSecondary,
                            )
                            Spacer(Modifier.height(6.dp))
                            BasicTextField(
                                value = excerpt,
                                onValueChange = { if (it.length <= 240) excerpt = it },
                                textStyle = TextStyle(
                                    fontSize = 13.5.sp,
                                    color = inkPrimary,
                                ),
                                cursorBrush = SolidColor(inkPrimary),
                                modifier = Modifier.fillMaxWidth(),
                                decorationBox = { inner ->
                                    if (excerpt.isEmpty()) {
                                        Text(
                                            text = "نکته اصلی پست برای شروع بحث گروهی…",
                                            fontSize = 13.sp,
                                            color = inkSecondary.copy(alpha = 0.6f),
                                        )
                                    }
                                    inner()
                                },
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
                Text(
                    text = "مدت زمان",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = inkSecondary,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = tonalSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        durations.forEach { (mins, label) ->
                            val selected = durationMinutes == mins
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        haptics.tap()
                                        durationMinutes = mins
                                    },
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 9.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 12.5.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else inkSecondary,
                                    )
                                }
                            }
                        }
                    }
                }

                if (!error.isNullOrBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = error,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 18.dp),
                    )
                }

                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = {
                        haptics.confirm()
                        onSubmit(topic.trim(), excerpt.trim(), durationMinutes)
                    },
                    enabled = topic.trim().isNotEmpty() && !isSubmitting,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .height(48.dp),
                ) {
                    Text(
                        text = if (isSubmitting) "در حال ساخت…" else "ساخت گروه و شروع",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

private fun formatSprintRemainingText(remainingSeconds: Long): String {
    val remSec = remainingSeconds.coerceAtLeast(0L)
    if (remSec <= 0L) return "پایان زمان"
    val mins = remSec / 60L
    val secs = remSec % 60L
    return if (mins >= 60L) {
        val h = mins / 60L
        val m = mins % 60L
        "${h.toString().toPersianDigits()} ساعت و ${m.toString().toPersianDigits()} دقیقه"
    } else {
        "${mins.toString().padStart(2, '0').toPersianDigits()}:${secs.toString().padStart(2, '0').toPersianDigits()}"
    }
}

private fun trimExcerptAtWordBoundary(text: String, maxChars: Int): String {
    val clean = text.trim()
    if (clean.length <= maxChars) return clean
    val slice = clean.take(maxChars)
    val lastSpace = slice.lastIndexOfAny(charArrayOf(' ', '\n', '\t'))
    return if (lastSpace > maxChars / 2) {
        slice.substring(0, lastSpace).trimEnd()
    } else {
        slice.trimEnd()
    }
}
