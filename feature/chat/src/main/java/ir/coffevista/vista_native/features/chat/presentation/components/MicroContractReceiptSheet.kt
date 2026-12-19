package ir.coffevista.vista_native.features.chat.presentation.components

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Verified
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import ir.coffevista.vista_native.core.designsystem.component.rememberVistaHaptics
import ir.coffevista.vista_native.core.designsystem.icon.VistaIcons
import ir.coffevista.vista_native.core.designsystem.motion.vistaPressScale
import ir.coffevista.vista_native.core.designsystem.theme.VistaFontFamily
import ir.coffevista.vista_native.core.designsystem.theme.vistaColors
import ir.coffevista.vista_native.features.chat.domain.model.MicroContractPayload
import kotlinx.coroutines.delay

/**
 * شیت رسید رسمی و راستی‌آزمایی زنده رمزنگاری‌شده با Ed25519 و QR کد اختصاصی.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MicroContractReceiptSheet(
    contract: MicroContractPayload?,
    onDismiss: () -> Unit,
) {
    if (contract == null) return

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = rememberVistaHaptics()
    val clipboard = LocalClipboardManager.current
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    val partyAValid = remember(contract) { contract.verifyPartyA() }
    val partyBValid = remember(contract) { contract.verifyPartyB() }
    val payloadHash = remember(contract) { contract.payloadSha256Hex() }
    val verifyUrl = remember(contract.id) { "https://cafevista.ir/verify-seal/${contract.id}" }

    val qrBitmap = remember(verifyUrl) { generateQrBitmap(verifyUrl, sizePx = 360) }
    var copiedProof by remember { mutableStateOf(false) }
    LaunchedEffect(copiedProof) {
        if (copiedProof) {
            delay(1800)
            copiedProof = false
        }
    }

    val sheetSurface = if (isDark) Color(0xFF14171E) else Color(0xFFF2F4F7)
    val groupSurface = if (isDark) Color(0xFF1D212A) else Color(0xFFFFFFFF)
    val hairlineDivider = if (isDark) Color.White.copy(alpha = 0.07f) else Color.Black.copy(alpha = 0.07f)
    val successColor = MaterialTheme.vistaColors.success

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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(successColor.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = VistaIcons.SealVerified,
                            contentDescription = null,
                            tint = successColor,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "گواهی اصالت و رسید رمزنگاری",
                            fontFamily = VistaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.5.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "بررسی مستقیم امضای Ed25519 روی دستگاه",
                            fontFamily = VistaFontFamily,
                            fontSize = 11.sp,
                            color = successColor,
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

                // Verification Banner + QR Card
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = groupSurface,
                    border = BorderStroke(0.8.dp, if (partyAValid) successColor.copy(alpha = 0.35f) else hairlineDivider),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        if (qrBitmap != null) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color.White,
                                modifier = Modifier.size(146.dp),
                            ) {
                                Image(
                                    bitmap = qrBitmap.asImageBitmap(),
                                    contentDescription = "QR راستی‌آزمایی قول‌نامه",
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = if (partyAValid) successColor else MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = when {
                                    partyAValid && partyBValid -> "هر دو امضای Ed25519 و سلامت متن ۱۰۰٪ تأیید شد"
                                    partyAValid -> "امضای طرف اول معتبر است (در انتظار امضای دوم)"
                                    else -> "عدم تطابق امضای دیجیتال!"
                                },
                                fontFamily = VistaFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp,
                                color = if (partyAValid) successColor else MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Cryptographic Fingerprints
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = groupSurface,
                    border = BorderStroke(0.6.dp, hairlineDivider),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        ReceiptInfoRow(
                            label = "شناسه سند",
                            value = contract.id,
                            mono = true,
                        )
                        HorizontalDivider(thickness = 0.5.dp, color = hairlineDivider)
                        ReceiptInfoRow(
                            label = "هش SHA-256 سند",
                            value = payloadHash,
                            mono = true,
                        )
                        HorizontalDivider(thickness = 0.5.dp, color = hairlineDivider)
                        ReceiptInfoRow(
                            label = "کلید عمومی ${contract.partyAName}",
                            value = contract.partyAPubKey,
                            verified = partyAValid,
                            mono = true,
                        )
                        HorizontalDivider(thickness = 0.5.dp, color = hairlineDivider)
                        ReceiptInfoRow(
                            label = "کلید عمومی ${contract.partyBName}",
                            value = contract.partyBPubKey?.takeIf(String::isNotBlank) ?: "هنوز امضا نشده",
                            verified = if (contract.partyBPubKey != null) partyBValid else null,
                            mono = contract.partyBPubKey != null,
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.vistaColors.viuBlue,
                    modifier = Modifier
                        .fillMaxWidth()
                        .vistaPressScale(0.97f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            clipboard.setText(
                                AnnotatedString(
                                    "Vista Seal Proof\nID: ${contract.id}\nTitle: ${contract.title}\nSHA-256: $payloadHash\nVerify: $verifyUrl",
                                ),
                            )
                            haptics.confirm()
                            copiedProof = true
                        },
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 13.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (copiedProof) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                            contentDescription = null,
                            tint = MaterialTheme.vistaColors.onViuBlue,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = if (copiedProof) "کد راستی‌آزمایی کپی شد" else "کپی کد و لینک راستی‌آزمایی",
                            fontFamily = VistaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            color = MaterialTheme.vistaColors.onViuBlue,
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun ReceiptInfoRow(
    label: String,
    value: String,
    verified: Boolean? = null,
    mono: Boolean = false,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                fontFamily = VistaFontFamily,
                fontSize = 11.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (verified != null) {
                Icon(
                    imageVector = Icons.Rounded.Verified,
                    contentDescription = null,
                    tint = if (verified) MaterialTheme.vistaColors.success else MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = value,
            fontFamily = if (mono) FontFamily.Monospace else VistaFontFamily,
            fontSize = if (mono) 11.sp else 13.sp,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = TextStyle(textDirection = if (mono) TextDirection.Ltr else TextDirection.Rtl),
        )
    }
}

private fun generateQrBitmap(content: String, sizePx: Int): Bitmap? = runCatching {
    val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx)
    val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    for (x in 0 until sizePx) {
        for (y in 0 until sizePx) {
            bmp.setPixel(x, y, if (matrix[x, y]) AndroidColor.BLACK else AndroidColor.WHITE)
        }
    }
    bmp
}.getOrNull()
