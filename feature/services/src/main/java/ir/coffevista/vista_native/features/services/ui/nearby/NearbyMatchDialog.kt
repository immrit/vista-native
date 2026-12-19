package ir.coffevista.vista_native.features.services.ui.nearby

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import ir.coffevista.vista_native.core.designsystem.theme.VistaFontFamily
import ir.coffevista.vista_native.core.designsystem.tokens.VistaBrandColors
import ir.coffevista.vista_native.features.services.R
import ir.coffevista.vista_native.features.services.data.nearby.NearbyCandidate
import ir.coffevista.vista_native.features.services.data.nearby.NearbyLikeResult

@Composable
fun NearbyMatchDialog(
    matchResult: NearbyLikeResult,
    candidate: NearbyCandidate?,
    onDismiss: () -> Unit,
    onStartChat: (matchId: String, otherUserId: String, username: String, avatarUrl: String) -> Unit,
) {
    val isDark = isSystemInDarkTheme()
    val cardSurface = if (isDark) Color(0xFF171B24) else Color.White
    val name = matchResult.match?.fullName ?: candidate?.fullName ?: "کاربر"
    val avatar = matchResult.match?.avatarUrl ?: candidate?.avatarUrl ?: ""
    val username = matchResult.match?.username ?: candidate?.username ?: ""
    val userId = matchResult.match?.userId ?: candidate?.userId ?: ""
    val matchId = matchResult.matchId

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.88f)
                    .clip(RoundedCornerShape(28.dp)),
                color = cardSurface,
                shape = RoundedCornerShape(28.dp),
                shadowElevation = 12.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.viu_nearby_match),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(132.dp),
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "هر دو همدیگر را پسندیدید!",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = VistaFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 21.sp,
                        ),
                        textAlign = TextAlign.Center,
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "الان می‌توانید با $name با احترام و بدون محدودیت گفتگو کنید.",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = VistaFontFamily,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.5.sp,
                            textAlign = TextAlign.Center,
                            lineHeight = 20.sp,
                        ),
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    if (avatar.isNotBlank()) {
                        AsyncImage(
                            model = avatar,
                            contentDescription = name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(82.dp)
                                .clip(CircleShape),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(82.dp)
                                .background(VistaBrandColors.ViuBlueDeep.copy(alpha = 0.16f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = name.firstOrNull()?.toString() ?: "؟",
                                fontFamily = VistaFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 30.sp,
                                color = VistaBrandColors.ViuBlueDeep,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(22.dp))

                    Button(
                        onClick = {
                            if (matchId.isNotBlank() && userId.isNotBlank()) {
                                onStartChat(matchId, userId, username, avatar)
                            } else {
                                onDismiss()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = VistaBrandColors.ViuBlueDeep,
                            contentColor = Color.White,
                        ),
                    ) {
                        Icon(
                            imageVector = NearbyIcons.WaveChat,
                            contentDescription = null,
                            modifier = Modifier.size(19.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "شروع گفتگو",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = VistaFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                            ),
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "بعداً پیام می‌دهم",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = VistaFontFamily,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 13.5.sp,
                            ),
                        )
                    }
                }
            }
        }
    }
}
