package ir.coffevista.vista_native.features.services.ui.nearby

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import ir.coffevista.vista_native.core.common.toPersianDigits
import ir.coffevista.vista_native.core.designsystem.theme.VistaFontFamily
import ir.coffevista.vista_native.core.designsystem.tokens.VistaBrandColors
import ir.coffevista.vista_native.features.services.data.nearby.NearbyCandidate
import ir.coffevista.vista_native.features.services.data.nearby.NearbySafetyGuard

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NearbyCard(
    candidate: NearbyCandidate,
    onTap: () -> Unit,
    onReport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = isSystemInDarkTheme()
    val ageLabel = if (candidate.age > 0) "، ${candidate.age.toString().toPersianDigits()}" else ""
    val title = "${candidate.fullName}$ageLabel"
    val safeBio = NearbySafetyGuard.sanitizeForDisplay(candidate.bio)
    val safeStatus = NearbySafetyGuard.sanitizeForDisplay(candidate.statusText)
    val safeIntentNote = candidate.activeIntent?.note?.let(NearbySafetyGuard::sanitizeForDisplay).orEmpty()

    Surface(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(26.dp))
            .clickable(onClick = onTap),
        shape = RoundedCornerShape(26.dp),
        border = BorderStroke(0.8.dp, if (isDark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.06f)),
        shadowElevation = 6.dp,
        color = Color(0xFF151923),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (candidate.avatarUrl.isNotBlank()) {
                AsyncImage(
                    model = candidate.avatarUrl,
                    contentDescription = candidate.fullName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(Color(0xFF1D2736), VistaBrandColors.ViuBlueDeep),
                            ),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = candidate.fullName.firstOrNull()?.toString() ?: "؟",
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontFamily = VistaFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 84.sp,
                        ),
                    )
                }
            }

            // Editorial readability scrim
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to Color.Black.copy(alpha = 0.28f),
                                0.24f to Color.Transparent,
                                0.52f to Color.Black.copy(alpha = 0.16f),
                                1.0f to Color(0xFF0A0D14).copy(alpha = 0.94f),
                            ),
                        ),
                    ),
            )

            // Top row: Presence badge + 1-tap Report button (plain labels for universal readability)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Black.copy(alpha = 0.54f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (candidate.isOnlineNow) Color(0xFF22C55E) else Color(0xFF94A3B8)),
                        )
                        Text(
                            text = if (candidate.isOnlineNow) "آنلاین در دسترس" else "نزدیک شما",
                            fontFamily = VistaFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                        )
                    }
                }

                Surface(
                    onClick = onReport,
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Black.copy(alpha = 0.54f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = NearbyIcons.ReportShield,
                            contentDescription = "گزارش تخلف",
                            tint = Color.White.copy(alpha = 0.92f),
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = "گزارش",
                            fontFamily = VistaFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White,
                        )
                    }
                }
            }

            // Bottom editorial identity block
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 18.dp),
            ) {
                candidate.activeIntent?.let { intent ->
                    val intentColor = Color(intent.intentType.accentColorArgb)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = intentColor.copy(alpha = 0.92f),
                        modifier = Modifier.padding(bottom = 10.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = intent.intentType.vectorIcon(),
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = buildString {
                                    append("پایه ")
                                    append(intent.intentType.titleFa)
                                    if (safeIntentNote.isNotBlank()) {
                                        append(" • ")
                                        append(safeIntentNote)
                                    }
                                },
                                fontFamily = VistaFontFamily,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        fontFamily = VistaFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 26.sp,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (candidate.isVerified) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = "حساب تاییدشده",
                            tint = Color(0xFF38BDF8),
                            modifier = Modifier.size(21.dp),
                        )
                    }
                }

                if (candidate.locationLine.isNotBlank()) {
                    Spacer(modifier = Modifier.height(5.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = candidate.locationLine.toPersianDigits(),
                            fontFamily = VistaFontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.90f),
                        )
                    }
                }

                if (safeBio.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = safeBio,
                        fontFamily = VistaFontFamily,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = Color.White.copy(alpha = 0.92f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (safeStatus.isNotBlank()) {
                        NearbyEditorialChip(label = safeStatus)
                    }
                    if (candidate.gender.isNotBlank()) {
                        NearbyEditorialChip(
                            label = if (candidate.gender.lowercase() in listOf("male", "مرد")) "آقا" else "خانم",
                        )
                    }
                    if (candidate.maritalStatus.isNotBlank()) {
                        NearbyEditorialChip(
                            label = if (candidate.maritalStatus.lowercase() in listOf("single", "مجرد")) "مجرد" else "متأهل",
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NearbyEditorialChip(label: String) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color.White.copy(alpha = 0.16f),
    ) {
        Text(
            text = label,
            fontFamily = VistaFontFamily,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
        )
    }
}
