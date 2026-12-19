package ir.coffevista.vista_native.features.services.ui.nearby

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Schedule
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
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.coffevista.vista_native.core.designsystem.component.rememberVistaHaptics
import ir.coffevista.vista_native.core.designsystem.motion.vistaPressScale
import ir.coffevista.vista_native.core.designsystem.theme.VistaFontFamily
import ir.coffevista.vista_native.features.services.data.nearby.ActiveNearbyIntent
import ir.coffevista.vista_native.features.services.data.nearby.NearbyIntentType
import ir.coffevista.vista_native.features.services.data.nearby.NearbySafetyGuard

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SetNearbyIntentSheet(
    currentIntent: ActiveNearbyIntent?,
    onSave: (type: NearbyIntentType, note: String, venueHint: String, ttlMinutes: Int) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
) {
    val isDark = isSystemInDarkTheme()
    val haptics = rememberVistaHaptics()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sheetSurface = if (isDark) Color(0xFF14171E) else Color(0xFFF6F7F9)
    val groupSurface = if (isDark) Color(0xFF1C212C) else Color(0xFFFFFFFF)
    val hairline = if (isDark) Color(0x16FFFFFF) else Color(0x14000000)

    var selectedType by remember(currentIntent) {
        mutableStateOf(currentIntent?.intentType ?: NearbyIntentType.COFFEE)
    }
    var note by rememberSaveable(currentIntent) {
        mutableStateOf(currentIntent?.note.orEmpty())
    }
    var venueHint by rememberSaveable(currentIntent) {
        mutableStateOf(currentIntent?.venueHint.orEmpty())
    }
    var ttlMinutes by rememberSaveable {
        mutableIntStateOf(120)
    }

    val noteCheck = remember(note) { NearbySafetyGuard.checkCleanSpace(note) }
    val venueCheck = remember(venueHint) { NearbySafetyGuard.checkCleanSpace(venueHint) }
    val safetyError = when {
        !noteCheck.allowed -> noteCheck.reasonFa
        !venueCheck.allowed -> venueCheck.reasonFa
        else -> null
    }

    val accentColor by animateColorAsState(
        targetValue = Color(selectedType.accentColorArgb),
        animationSpec = tween(260),
        label = "intent_sheet_accent",
    )

    val ttlOptions = listOf(
        60 to "۱ ساعت",
        120 to "۲ ساعت",
        240 to "۴ ساعت",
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
                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f)),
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
                    .padding(bottom = 20.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(accentColor.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = selectedType.vectorIcon(),
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "الان پایه چی هستی؟",
                            fontFamily = VistaFontFamily,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "دوستان هم‌فکر اطرافت راحت‌تر پیدات می‌کنن",
                            fontFamily = VistaFontFamily,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(38.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "بستن", modifier = Modifier.size(20.dp))
                    }
                }

                Spacer(Modifier.height(10.dp))

                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    maxItemsInEachRow = 2,
                ) {
                    NearbyIntentType.entries.forEach { intent ->
                        val isSelected = intent == selectedType
                        val itemAccent = Color(intent.accentColorArgb)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSelected) itemAccent.copy(alpha = 0.14f) else groupSurface,
                            border = BorderStroke(
                                width = if (isSelected) 1.3.dp else 0.6.dp,
                                color = if (isSelected) itemAccent else hairline,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .vistaPressScale()
                                .clickable {
                                    haptics.tap()
                                    selectedType = intent
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(itemAccent.copy(alpha = if (isSelected) 0.22f else 0.12f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = intent.vectorIcon(),
                                        contentDescription = null,
                                        tint = itemAccent,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = intent.titleFa,
                                        fontFamily = VistaFontFamily,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = intent.subtitleFa,
                                        fontFamily = VistaFontFamily,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = groupSurface,
                    border = BorderStroke(0.6.dp, if (safetyError != null) Color(0xFFEF4444) else hairline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                            Text(
                                text = "توضیح کوتاه و محترمانه (اختیاری)",
                                fontFamily = VistaFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = accentColor,
                            )
                            Spacer(Modifier.height(6.dp))
                            BasicTextField(
                                value = note,
                                onValueChange = { if (it.length <= 80) note = it },
                                textStyle = TextStyle(
                                    fontFamily = VistaFontFamily,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                ),
                                cursorBrush = SolidColor(accentColor),
                                modifier = Modifier.fillMaxWidth(),
                                decorationBox = { inner ->
                                    if (note.isEmpty()) {
                                        Text(
                                            text = "مثلاً: هم‌صحبتی کتاب و چای حوالی پارک",
                                            fontFamily = VistaFontFamily,
                                            fontSize = 13.5.sp,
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
                                text = "محدوده یا محله حدودی (اختیاری)",
                                fontFamily = VistaFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(6.dp))
                            BasicTextField(
                                value = venueHint,
                                onValueChange = { if (it.length <= 60) venueHint = it },
                                textStyle = TextStyle(
                                    fontFamily = VistaFontFamily,
                                    fontSize = 13.5.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                ),
                                cursorBrush = SolidColor(accentColor),
                                modifier = Modifier.fillMaxWidth(),
                                decorationBox = { inner ->
                                    if (venueHint.isEmpty()) {
                                        Text(
                                            text = "مثلاً: حوالی ونک یا میدان آزادی",
                                            fontFamily = VistaFontFamily,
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

                AnimatedVisibility(visible = safetyError != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFEF4444).copy(alpha = 0.12f),
                        border = BorderStroke(0.8.dp, Color(0xFFEF4444).copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = NearbyIcons.ReportShield,
                                contentDescription = null,
                                tint = Color(0xFFEF4444),
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = safetyError.orEmpty(),
                                fontFamily = VistaFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFEF4444),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ttlOptions.forEach { (mins, label) ->
                        val selected = ttlMinutes == mins
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) accentColor else groupSurface,
                            border = BorderStroke(0.6.dp, if (selected) accentColor else hairline),
                            modifier = Modifier
                                .vistaPressScale()
                                .clickable {
                                    haptics.tap()
                                    ttlMinutes = mins
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = label,
                                    fontFamily = VistaFontFamily,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = accentColor.copy(alpha = 0.08f),
                    border = BorderStroke(0.5.dp, accentColor.copy(alpha = 0.22f)),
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
                            imageVector = NearbyIcons.ShieldHeart,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "حریم خصوصی: آدرس دقیق شما دیده نمی‌شود. نوشتن شماره تماس، آیدی یا مطالب نامتعارف مجاز نیست.",
                            fontFamily = VistaFontFamily,
                            fontSize = 11.5.sp,
                            lineHeight = 17.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (currentIntent != null) {
                        OutlinedButton(
                            onClick = {
                                haptics.tap()
                                onClear()
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(50.dp),
                        ) {
                            Text("حذف حالت", fontFamily = VistaFontFamily, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Button(
                        onClick = {
                            if (safetyError == null) {
                                haptics.confirm()
                                onSave(selectedType, note.trim(), venueHint.trim(), ttlMinutes)
                            }
                        },
                        enabled = safetyError == null,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = Color.White),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                    ) {
                        Text("ثبت حالت", fontFamily = VistaFontFamily, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
