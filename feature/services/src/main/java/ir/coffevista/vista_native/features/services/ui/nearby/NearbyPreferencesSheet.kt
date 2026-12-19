package ir.coffevista.vista_native.features.services.ui.nearby

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.coffevista.vista_native.core.designsystem.theme.VistaFontFamily
import ir.coffevista.vista_native.core.designsystem.tokens.VistaBrandColors
import ir.coffevista.vista_native.features.services.data.nearby.NearbyPreferences
import ir.coffevista.vista_native.features.services.data.nearby.NearbySafetyGuard
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.runtime.CompositionLocalProvider

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NearbyPreferencesSheet(
    preferences: NearbyPreferences,
    coins: Long = 0L,
    requestsAvailable: Int = 0,
    onOpenShop: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    onSave: (NearbyPreferences) -> Unit,
    onToggleEnable: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var currentPrefs by remember(preferences) { mutableStateOf(preferences) }
    val statusCheck = remember(currentPrefs.statusText) {
        NearbySafetyGuard.checkCleanSpace(currentPrefs.statusText)
    }
    val statusPresets = remember {
        listOf("پایه گفتگو و آشنایی", "دنبال دوست خوب", "هم‌صحبت آنلاین", "گپ دوستانه")
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        containerColor = ir.coffevista.vista_native.core.designsystem.component.rememberVistaScreenColors().card,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 12.dp)
                .padding(bottom = 24.dp),
        ) {
            // Drag Handle
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(40.dp)
                    .height(4.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant, CircleShape)
            )

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "تنظیمات کاوش",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = VistaFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                ),
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Enable / Disable discovery toggle card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(VistaBrandColors.ViuBlueDeep.copy(alpha = 0.08f))
                    .border(1.dp, VistaBrandColors.ViuBlueDeep.copy(alpha = 0.2f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "نمایش من در «اطراف من»",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = VistaFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                            ),
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "روشن باشه تا دیده بشی و بقیه رو ببینی",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = VistaFontFamily,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 11.5.sp,
                            ),
                        )
                    }
                    ir.coffevista.vista_native.core.designsystem.component.VistaSwitch(
                        checked = currentPrefs.isEnabled,
                        onCheckedChange = { enabled ->
                            currentPrefs = currentPrefs.copy(isEnabled = enabled)
                            onToggleEnable(enabled)
                        },
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Interested In
            Text(
                text = "علاقه‌مند به",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = VistaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                ),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PrefSelectableChip(
                    label = "همه",
                    selected = currentPrefs.interestedIn == "all",
                    onClick = { currentPrefs = currentPrefs.copy(interestedIn = "all") },
                    modifier = Modifier.weight(1f),
                )
                PrefSelectableChip(
                    label = "خانم",
                    selected = currentPrefs.interestedIn == "female",
                    onClick = { currentPrefs = currentPrefs.copy(interestedIn = "female") },
                    modifier = Modifier.weight(1f),
                )
                PrefSelectableChip(
                    label = "آقا",
                    selected = currentPrefs.interestedIn == "male",
                    onClick = { currentPrefs = currentPrefs.copy(interestedIn = "male") },
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Marital Status
            Text(
                text = "وضعیت تأهل",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = VistaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                ),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PrefSelectableChip(
                    label = "فرقی نداره",
                    selected = currentPrefs.maritalPref == "all",
                    onClick = { currentPrefs = currentPrefs.copy(maritalPref = "all") },
                    modifier = Modifier.weight(1f),
                )
                PrefSelectableChip(
                    label = "مجرد",
                    selected = currentPrefs.maritalPref == "single",
                    onClick = { currentPrefs = currentPrefs.copy(maritalPref = "single") },
                    modifier = Modifier.weight(1f),
                )
                PrefSelectableChip(
                    label = "متأهل",
                    selected = currentPrefs.maritalPref == "married",
                    onClick = { currentPrefs = currentPrefs.copy(maritalPref = "married") },
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Hide Exact Distance Privacy Toggle
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "مخفی‌سازی فاصله دقیق",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = VistaFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                            ),
                        )
                        Text(
                            text = "فاصله کیلومتری شما به دیگران نمایش داده نمی‌شود",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = VistaFontFamily,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 11.sp,
                            ),
                        )
                    }
                    ir.coffevista.vista_native.core.designsystem.component.VistaSwitch(
                        checked = currentPrefs.hideDistance,
                        onCheckedChange = { hide ->
                            currentPrefs = currentPrefs.copy(hideDistance = hide)
                        },
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Short Nearby Status / Mood Tag
            Text(
                text = "وضعیت من در رادار اطراف من",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = VistaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                ),
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                statusPresets.forEach { preset ->
                    val selected = currentPrefs.statusText == preset
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (selected) VistaBrandColors.ViuBlueDeep else MaterialTheme.colorScheme.surfaceVariant,
                            )
                            .clickable {
                                currentPrefs = currentPrefs.copy(statusText = if (selected) "" else preset)
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = preset,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = VistaFontFamily,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = currentPrefs.statusText,
                onValueChange = { if (it.length <= 60) currentPrefs = currentPrefs.copy(statusText = it) },
                isError = !statusCheck.allowed,
                placeholder = {
                    Text(
                        text = "یک متن کوتاه و محترمانه (حداکثر ۶۰ کاراکتر)...",
                        fontFamily = VistaFontFamily,
                        fontSize = 12.sp,
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            if (!statusCheck.allowed) {
                Text(
                    text = statusCheck.reasonFa,
                    fontFamily = VistaFontFamily,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFEF4444),
                    modifier = Modifier.padding(top = 6.dp),
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Max Distance Slider
            Text(
                text = "سقف فاصله جستجو: ${currentPrefs.maxDistanceKm} کیلومتر",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = VistaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                ),
            )
            Slider(
                value = currentPrefs.maxDistanceKm.toFloat().coerceIn(5f, 200f),
                onValueChange = { dist ->
                    currentPrefs = currentPrefs.copy(maxDistanceKm = dist.toInt())
                },
                valueRange = 5f..200f,
                colors = SliderDefaults.colors(
                    thumbColor = VistaBrandColors.ViuBlueDeep,
                    activeTrackColor = VistaBrandColors.ViuBlueDeep,
                ),
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Age Range
            val safeMinAge = currentPrefs.minAge.toFloat().coerceIn(18f, 80f)
            val safeMaxAge = currentPrefs.maxAge.toFloat().coerceIn(safeMinAge, 80f)
            Text(
                text = "بازه سنی: ${safeMinAge.toInt()} تا ${safeMaxAge.toInt()} سال",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = VistaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                ),
            )
            RangeSlider(
                value = safeMinAge..safeMaxAge,
                onValueChange = { range ->
                    val newMin = range.start.toInt().coerceIn(18, 80)
                    val newMax = range.endInclusive.toInt().coerceIn(newMin, 80)
                    currentPrefs = currentPrefs.copy(
                        minAge = newMin,
                        maxAge = newMax,
                    )
                },
                valueRange = 18f..80f,
                steps = 61,
                colors = SliderDefaults.colors(
                    thumbColor = VistaBrandColors.ViuBlueDeep,
                    activeTrackColor = VistaBrandColors.ViuBlueDeep,
                ),
            )

            Spacer(modifier = Modifier.height(24.dp))

            if (onOpenShop != null) {
                androidx.compose.material3.Surface(
                    onClick = {
                        onDismiss()
                        onOpenShop()
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = VistaBrandColors.ViuBlueDeep.copy(alpha = 0.09f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 14.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text(
                                text = "کیف‌پول و بسته‌های گفتگو",
                                fontFamily = VistaFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "$coins سکه • $requestsAvailable درخواست چت",
                                fontFamily = VistaFontFamily,
                                fontSize = 11.5.sp,
                                color = VistaBrandColors.ViuBlueDeep,
                            )
                        }
                        Text(
                            text = "مشاهده",
                            fontFamily = VistaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp,
                            color = VistaBrandColors.ViuBlueDeep,
                        )
                    }
                }
            }

            // Save Button
            Button(
                onClick = { if (statusCheck.allowed) onSave(currentPrefs) },
                enabled = statusCheck.allowed,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = VistaBrandColors.ViuBlueDeep,
                ),
            ) {
                Text(
                    text = "ذخیره تنظیمات",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = VistaFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 15.sp,
                    ),
                )
            }
        }
        }
    }
}

@Composable
private fun PrefSelectableChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (selected) VistaBrandColors.ViuBlueDeep else MaterialTheme.colorScheme.surfaceVariant
            )
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = VistaFontFamily,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp,
            ),
        )
    }
}
