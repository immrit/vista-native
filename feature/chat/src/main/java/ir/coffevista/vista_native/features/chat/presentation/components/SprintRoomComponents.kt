package ir.coffevista.vista_native.features.chat.presentation.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Shape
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
import ir.coffevista.vista_native.features.chat.domain.model.SprintRoomPayload
import ir.coffevista.vista_native.features.chat.domain.model.SprintSummaryPayload
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CreateSprintRoomSheet(
    conversationTitle: String,
    initialTopic: String = "",
    initialPostExcerpt: String = "",
    onDismiss: () -> Unit,
    onCreateRoom: (topic: String, excerpt: String, durationMinutes: Int) -> Unit,
) {
    val isDark = isSystemInDarkTheme()
    val haptics = rememberVistaHaptics()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sheetSurface = if (isDark) Color(0xFF111215) else Color(0xFFF4F5F7)
    val groupSurface = if (isDark) Color(0xFF1B1E24) else Color(0xFFFFFFFF)
    val hairline = if (isDark) Color(0x18FFFFFF) else Color(0x14000000)
    val accentBlue = MaterialTheme.vistaColors.viuBlue
    val accentCoral = Color(0xFFF0543B)

    var topic by rememberSaveable { mutableStateOf(initialTopic) }
    var excerpt by rememberSaveable { mutableStateOf(initialPostExcerpt) }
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
                        .padding(horizontal = 18.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(accentBlue.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = null,
                            tint = accentBlue,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "اسپرینت بحث گروهی در $conversationTitle",
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "گفتگوی زمان‌دار درباره یک موضوع مشخص با جمع‌بندی هوش مصنوعی ویستا",
                            fontSize = 11.5.sp,
                            color = accentBlue,
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "بستن", modifier = Modifier.size(20.dp))
                    }
                }

                Spacer(Modifier.height(8.dp))

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = groupSurface,
                    border = BorderStroke(0.6.dp, hairline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                            Text(
                                text = "موضوع اسپرینت گفتگو",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = accentBlue,
                            )
                            Spacer(Modifier.height(6.dp))
                            BasicTextField(
                                value = topic,
                                onValueChange = { if (it.length <= 120) topic = it },
                                textStyle = TextStyle(
                                    fontSize = 14.5.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Medium,
                                ),
                                cursorBrush = SolidColor(accentBlue),
                                modifier = Modifier.fillMaxWidth(),
                                decorationBox = { inner ->
                                    if (topic.isEmpty()) {
                                        Text(
                                            text = "مثلاً: جمع‌بندی ویژگی‌های نسخه جدید",
                                            fontSize = 14.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                        )
                                    }
                                    inner()
                                },
                            )
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = hairline)
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                            Text(
                                text = "متن پست یا پیش‌زمینه (اختیاری)",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(6.dp))
                            BasicTextField(
                                value = excerpt,
                                onValueChange = { if (it.length <= 240) excerpt = it },
                                textStyle = TextStyle(
                                    fontSize = 13.5.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                ),
                                cursorBrush = SolidColor(accentBlue),
                                modifier = Modifier.fillMaxWidth(),
                                decorationBox = { inner ->
                                    if (excerpt.isEmpty()) {
                                        Text(
                                            text = "خلاصه نکته یا چالشی که گفتگو روی آن متمرکز می‌شود...",
                                            fontSize = 13.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                        )
                                    }
                                    inner()
                                },
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                Text(
                    text = "مدت زمان اسپرینت",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = accentBlue,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    durations.forEach { (mins, label) ->
                        val selected = durationMinutes == mins
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) accentBlue else groupSurface,
                            border = BorderStroke(0.6.dp, if (selected) accentBlue else hairline),
                            modifier = Modifier
                                .vistaPressScale()
                                .clickable {
                                    haptics.tap()
                                    durationMinutes = mins
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Timer,
                                    contentDescription = null,
                                    tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = label,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = accentBlue.copy(alpha = 0.08f),
                    border = BorderStroke(0.5.dp, accentBlue.copy(alpha = 0.22f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = accentBlue,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "با زدن «جمع‌بندی هوشمند»، فقط پیام‌های فرستاده‌شده پس از شروع این تایمر توسط هوش مصنوعی ویستا تحلیل و خلاصه می‌شوند.",
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = {
                        haptics.confirm()
                        onCreateRoom(topic.trim(), excerpt.trim(), durationMinutes)
                    },
                    enabled = topic.trim().isNotEmpty(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentCoral,
                        contentColor = Color.White,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .height(50.dp),
                ) {
                    Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("شروع اسپرینت گروهی", fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun SprintRoomPinnedHeader(
    room: SprintRoomPayload,
    onSynthesize: (SprintRoomPayload) -> Unit,
    modifier: Modifier = Modifier,
    isBusy: Boolean = false,
    onOpenPost: ((String) -> Unit)? = null,
) {
    val isDark = isSystemInDarkTheme()
    val haptics = rememberVistaHaptics()
    var nowMs by rememberSaveable(room.id) { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(room.id, room.status, room.expiresAtEpochMillis) {
        while (room.status == SprintRoomPayload.STATUS_ACTIVE) {
            nowMs = System.currentTimeMillis()
            if (nowMs >= room.expiresAtEpochMillis) break
            delay(1000L)
        }
    }

    val fraction by animateFloatAsState(
        targetValue = room.remainingFraction(nowMs),
        animationSpec = tween(400),
        label = "sprint_progress",
    )
    val bg = if (isDark) Color(0xFF151922) else Color(0xFFFFFFFF)
    val hairline = if (isDark) Color(0x16FFFFFF) else Color(0x14000000)
    val coral = Color(0xFFF0543B)
    val accentBlue = MaterialTheme.vistaColors.viuBlue
    val isExpired = room.status == SprintRoomPayload.STATUS_ACTIVE && nowMs >= room.expiresAtEpochMillis

    Surface(
        color = bg,
        border = BorderStroke(0.5.dp, hairline),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(coral.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Bolt, contentDescription = null, tint = coral, modifier = Modifier.size(18.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = room.topic,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = if (isExpired) "پایان زمان • آماده جمع‌بندی" else room.remainingText(nowMs),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = coral,
                        )
                        Text(
                            text = "• ${room.participantCount.toString().toPersianDigits()} مشارکت‌کننده",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (onOpenPost != null && room.scope == "post" && room.postId.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = hairline,
                        modifier = Modifier
                            .vistaPressScale()
                            .clickable {
                                haptics.tap()
                                onOpenPost(room.postId)
                            },
                    ) {
                        Text(
                            text = "پست",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                        )
                    }
                }
                if (room.status == SprintRoomPayload.STATUS_ACTIVE) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = accentBlue.copy(alpha = 0.14f),
                        modifier = Modifier
                            .vistaPressScale()
                            .clickable(enabled = !isBusy) {
                                haptics.confirm()
                                onSynthesize(room)
                            },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = accentBlue,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = if (isBusy) "در حال خلاصه‌سازی…" else "جمع‌بندی هوشمند",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = accentBlue,
                            )
                        }
                    }
                }
            }
            LinearProgressIndicator(
                progress = { fraction },
                color = coral,
                trackColor = hairline,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp),
            )
        }
    }
}

@Composable
fun SprintRoomBubble(
    room: SprintRoomPayload,
    onSynthesize: (SprintRoomPayload) -> Unit,
    shape: Shape = RoundedCornerShape(18.dp),
    onOpenPost: ((String) -> Unit)? = null,
) {
    val isDark = isSystemInDarkTheme()
    val cardBg = if (isDark) Color(0xFF171B24) else Color(0xFFFFFFFF)
    val hairline = if (isDark) Color(0x18FFFFFF) else Color(0x14000000)
    val coral = Color(0xFFF0543B)
    val accentBlue = MaterialTheme.vistaColors.viuBlue
    val haptics = rememberVistaHaptics()

    Surface(
        shape = shape,
        color = cardBg,
        border = BorderStroke(0.8.dp, coral.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(coral.copy(alpha = 0.08f))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Rounded.Bolt, contentDescription = null, tint = coral, modifier = Modifier.size(18.dp))
                Text(
                    text = if (room.scope == "post") "اتاق اسپرینت پست" else "اسپرینت بحث گروهی",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (room.status == SprintRoomPayload.STATUS_ACTIVE) coral.copy(alpha = 0.16f) else hairline,
                ) {
                    Text(
                        text = if (room.status == SprintRoomPayload.STATUS_ACTIVE) room.remainingText() else "جمع‌بندی‌شده",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (room.status == SprintRoomPayload.STATUS_ACTIVE) coral else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                    )
                }
            }
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                Text(
                    text = room.topic,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (room.postExcerpt.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = room.postExcerpt,
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            Icons.Rounded.Groups,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = "${room.durationMinutes.toString().toPersianDigits()} دقیقه متمرکز",
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (onOpenPost != null && room.scope == "post" && room.postId.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = hairline,
                                modifier = Modifier
                                    .vistaPressScale()
                                    .clickable {
                                        haptics.tap()
                                        onOpenPost(room.postId)
                                    },
                            ) {
                                Text(
                                    text = "مشاهده پست",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                        }
                        if (room.status == SprintRoomPayload.STATUS_ACTIVE) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = accentBlue.copy(alpha = 0.14f),
                                modifier = Modifier
                                    .vistaPressScale()
                                    .clickable {
                                        haptics.confirm()
                                        onSynthesize(room)
                                    },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = accentBlue,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = "جمع‌بندی هوشمند",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = accentBlue,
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

@Composable
fun SprintSummaryCard(
    summary: SprintSummaryPayload,
    shape: Shape = RoundedCornerShape(18.dp),
) {
    val isDark = isSystemInDarkTheme()
    val cardBg = if (isDark) Color(0xFF151A24) else Color(0xFFFFFFFF)
    val hairline = if (isDark) Color(0x16FFFFFF) else Color(0x14000000)
    val accentBlue = MaterialTheme.vistaColors.viuBlue
    val accentGreen = Color(0xFF10B981)

    Surface(
        shape = shape,
        color = cardBg,
        border = BorderStroke(0.8.dp, accentBlue.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(accentBlue.copy(alpha = 0.10f))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = accentBlue, modifier = Modifier.size(18.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (summary.usedAi) "جمع‌بندی هوش مصنوعی ویستا" else "جمع‌بندی اسپرینت گفتگو",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = accentBlue,
                    )
                    Text(
                        text = summary.topic,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = "${summary.messageCount.toString().toPersianDigits()} پیام • ${summary.participantCount.toString().toPersianDigits()} عضو",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                if (summary.overview.isNotBlank()) {
                    Text(
                        text = summary.overview,
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }
                Text(
                    text = "محورهای اجماع و نکات کلیدی",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = accentGreen,
                )
                Spacer(Modifier.height(6.dp))
                summary.consensusPoints.forEach { point ->
                    Row(
                        modifier = Modifier.padding(vertical = 3.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = accentGreen,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(14.dp),
                        )
                        Text(
                            text = point,
                            fontSize = 12.5.sp,
                            lineHeight = 18.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                if (summary.keyQuotes.isNotEmpty()) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), thickness = 0.5.dp, color = hairline)
                    summary.keyQuotes.forEach { quote ->
                        Row(
                            modifier = Modifier.padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                Icons.Rounded.FormatQuote,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = quote,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                if (summary.actionItems.isNotEmpty()) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), thickness = 0.5.dp, color = hairline)
                    Text(
                        text = "گام‌های پیشنهادی بعدی",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = accentBlue,
                    )
                    Spacer(Modifier.height(4.dp))
                    summary.actionItems.forEach { action ->
                        Text(
                            text = "• $action",
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(vertical = 2.dp),
                        )
                    }
                }
            }
        }
    }
}
