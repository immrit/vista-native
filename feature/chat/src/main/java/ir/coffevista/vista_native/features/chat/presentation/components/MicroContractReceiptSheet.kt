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
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Verified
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
import ir.coffevista.vista_native.features.chat.domain.model.MicroContractCodec
import ir.coffevista.vista_native.features.chat.domain.model.MicroContractEvent
import ir.coffevista.vista_native.features.chat.domain.model.MicroContractPayload
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MicroContractReceiptSheet(
    contract: MicroContractPayload?,
    currentUserId: String = "",
    events: List<MicroContractEvent> = emptyList(),
    onOpenWebPrint: (MicroContractPayload) -> Unit = {},
    onRequestTermination: (MicroContractPayload) -> Unit = {},
    onConfirmTermination: (MicroContractPayload) -> Unit = {},
    onDispute: (MicroContractPayload) -> Unit = {},
    onDismiss: () -> Unit,
) {
    if (contract == null) return

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = rememberVistaHaptics()
    val clipboard = LocalClipboardManager.current
    val colors = MaterialTheme.colorScheme
    val successColor = MaterialTheme.vistaColors.success

    val partyAValid = remember(contract) { contract.verifyPartyA() }
    val partyBValid = remember(contract) { contract.verifyPartyB() }
    val payloadHash = remember(contract) { contract.payloadSha256Hex() }
    val trackingCode = contract.displayTrackingCode
    val verifyUrl = remember(trackingCode) { "https://cafevista.ir/verify-seal/$trackingCode" }
    val qrBitmap = remember(verifyUrl) { generateQrBitmap(verifyUrl, sizePx = 360) }

    var copiedCode by remember { mutableStateOf(false) }
    var copiedProof by remember { mutableStateOf(false) }
    LaunchedEffect(copiedCode) {
        if (copiedCode) {
            delay(1600)
            copiedCode = false
        }
    }
    LaunchedEffect(copiedProof) {
        if (copiedProof) {
            delay(1600)
            copiedProof = false
        }
    }

    val isPartyA = currentUserId.isNotBlank() && currentUserId == contract.partyAId
    val isPartyB = currentUserId.isNotBlank() && currentUserId == contract.partyBId
    val canRequestTerm = (contract.status == MicroContractPayload.STATUS_SEALED || contract.status == MicroContractPayload.STATUS_DISPUTED) && (isPartyA || isPartyB)
    val canConfirmTerm = contract.status == MicroContractPayload.STATUS_TERMINATION_REQUESTED &&
        (isPartyA || isPartyB) && currentUserId != contract.terminationRequestedBy
    val canDispute = (contract.status == MicroContractPayload.STATUS_SEALED || contract.status == MicroContractPayload.STATUS_TERMINATION_REQUESTED) && (isPartyA || isPartyB)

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
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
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
                        Icon(
                            imageVector = if (contract.isTerminated) Icons.Rounded.Block else VistaIcons.SealVerified,
                            contentDescription = null,
                            tint = if (contract.isTerminated) colors.error else if (partyAValid) successColor else colors.error,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "گواهی اصالت و جزئیات قول‌نامه",
                            fontFamily = VistaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = colors.onSurface,
                        )
                        Text(
                            text = contract.title,
                            fontFamily = VistaFontFamily,
                            fontSize = 11.5.sp,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Rounded.Close, "بستن", tint = colors.onSurfaceVariant, modifier = Modifier.size(20.dp))
                    }
                }

                // Primary Web Print Action
                Button(
                    onClick = {
                        haptics.confirm()
                        onOpenWebPrint(contract)
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.onSurface,
                        contentColor = colors.surface,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .vistaPressScale(0.97f),
                ) {
                    Icon(Icons.Rounded.Print, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "باز کردن نسخه امنیتی و چاپی A4 در وب",
                        fontFamily = VistaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                    )
                    Spacer(Modifier.width(5.dp))
                    Icon(Icons.Rounded.OpenInBrowser, null, modifier = Modifier.size(15.dp))
                }

                // QR + Verification Card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(0.7.dp, colors.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(9.dp),
                    ) {
                        if (qrBitmap != null) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White,
                                modifier = Modifier.size(136.dp),
                            ) {
                                Image(
                                    bitmap = qrBitmap.asImageBitmap(),
                                    contentDescription = "QR استعلام قول‌نامه",
                                    modifier = Modifier.padding(8.dp),
                                )
                            }
                        }

                        // Tracking Code Chip
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = colors.surface,
                            border = BorderStroke(0.7.dp, colors.outlineVariant),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    clipboard.setText(AnnotatedString(trackingCode))
                                    haptics.tap()
                                    copiedCode = true
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = if (copiedCode) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                    contentDescription = null,
                                    tint = if (copiedCode) successColor else colors.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = trackingCode,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = colors.onSurface,
                                    style = TextStyle(textDirection = TextDirection.Ltr),
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = when {
                                    contract.isTerminated -> colors.error
                                    partyAValid -> successColor
                                    else -> colors.error
                                },
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = when {
                                    contract.isTerminated -> "این قول‌نامه با امضای دوطرفه فسخ (اقاله) شده است"
                                    partyAValid && partyBValid -> "هر دو امضای Ed25519 و سلامت متن تأیید شد"
                                    partyAValid -> "امضای طرف اول معتبر است (در انتظار امضای دوم)"
                                    else -> "عدم تطابق امضای دیجیتال!"
                                },
                                fontFamily = VistaFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp,
                                color = when {
                                    contract.isTerminated -> colors.error
                                    partyAValid -> successColor
                                    else -> colors.error
                                },
                            )
                        }
                    }
                }

                // Cryptographic Fingerprints
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surfaceVariant.copy(alpha = 0.35f),
                    border = BorderStroke(0.7.dp, colors.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        ReceiptInfoRow("هش یکپارچگی SHA-256", payloadHash, mono = true)
                        HorizontalDivider(thickness = 0.5.dp, color = colors.outlineVariant)
                        ReceiptInfoRow(
                            label = "کلید عمومی ${contract.partyAName.takeUnless { it == "شما" } ?: "طرف اول"}",
                            value = contract.partyAPubKey,
                            verified = partyAValid,
                            mono = true,
                        )
                        HorizontalDivider(thickness = 0.5.dp, color = colors.outlineVariant)
                        ReceiptInfoRow(
                            label = "کلید عمومی ${contract.partyBName.takeUnless { it == "شما" } ?: "طرف دوم"}",
                            value = contract.partyBPubKey?.takeIf(String::isNotBlank) ?: "هنوز امضا نشده",
                            verified = if (contract.partyBPubKey != null) partyBValid else null,
                            mono = contract.partyBPubKey != null,
                        )
                        if (contract.attachmentSha256.isNotBlank()) {
                            HorizontalDivider(thickness = 0.5.dp, color = colors.outlineVariant)
                            ReceiptInfoRow(
                                label = "پیوست مرجع (${contract.attachmentName.ifBlank { "فایل" }})",
                                value = contract.attachmentSha256,
                                mono = true,
                            )
                        }
                    }
                }

                // Audit Timeline
                if (events.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.surfaceVariant.copy(alpha = 0.35f),
                        border = BorderStroke(0.7.dp, colors.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "تاریخچه وقایع ثبت‌شده",
                                fontFamily = VistaFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = colors.onSurface,
                            )
                            events.forEachIndexed { idx, ev ->
                                if (idx > 0) HorizontalDivider(thickness = 0.5.dp, color = colors.outlineVariant.copy(alpha = 0.6f))
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = MicroContractCodec.eventLabel(ev.eventType),
                                            fontFamily = VistaFontFamily,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.onSurface,
                                        )
                                        Text(
                                            text = ev.actorName,
                                            fontFamily = VistaFontFamily,
                                            fontSize = 10.5.sp,
                                            color = colors.onSurfaceVariant,
                                        )
                                    }
                                    if (ev.reason.isNotBlank()) {
                                        Text(
                                            text = ev.reason,
                                            fontFamily = VistaFontFamily,
                                            fontSize = 10.5.sp,
                                            color = colors.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Contextual Termination / Dispute Actions
                if (canConfirmTerm || canRequestTerm || canDispute) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (canConfirmTerm) {
                            Button(
                                onClick = {
                                    onDismiss()
                                    onConfirmTermination(contract)
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = colors.error, contentColor = Color.White),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Rounded.Block, null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("تأیید اقاله (فسخ)", fontFamily = VistaFontFamily, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                        } else if (canRequestTerm) {
                            OutlinedButton(
                                onClick = {
                                    onDismiss()
                                    onRequestTermination(contract)
                                },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(0.7.dp, colors.error.copy(alpha = 0.5f)),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Rounded.Block, null, tint = colors.error, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("درخواست فسخ", fontFamily = VistaFontFamily, fontSize = 11.5.sp, color = colors.error, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        if (canDispute) {
                            OutlinedButton(
                                onClick = {
                                    onDismiss()
                                    onDispute(contract)
                                },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(0.7.dp, Color(0xFFEA580C).copy(alpha = 0.5f)),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Rounded.ReportProblem, null, tint = Color(0xFFEA580C), modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("اعلام اختلاف", fontFamily = VistaFontFamily, fontSize = 11.5.sp, color = Color(0xFFEA580C), fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                // Copy Full Proof
                OutlinedButton(
                    onClick = {
                        clipboard.setText(
                            AnnotatedString(
                                "Vista Seal Proof\nTracking: $trackingCode\nID: ${contract.id}\nTitle: ${contract.title}\nStatus: ${contract.status}\nSHA-256: $payloadHash\nVerify: $verifyUrl",
                            ),
                        )
                        haptics.confirm()
                        copiedProof = true
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(0.7.dp, colors.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                ) {
                    Icon(
                        imageVector = if (copiedProof) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        tint = colors.onSurface,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (copiedProof) "کد و لینک استعلام کپی شد" else "کپی کد رهگیری و لینک استعلام",
                        fontFamily = VistaFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.5.sp,
                        color = colors.onSurface,
                    )
                }

                Spacer(Modifier.height(6.dp))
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
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 13.dp, vertical = 9.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, fontFamily = VistaFontFamily, fontSize = 11.sp, color = colors.onSurfaceVariant)
            if (verified != null) {
                Icon(
                    imageVector = Icons.Rounded.Verified,
                    contentDescription = null,
                    tint = if (verified) MaterialTheme.vistaColors.success else colors.error,
                    modifier = Modifier.size(13.dp),
                )
            }
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            fontFamily = if (mono) FontFamily.Monospace else VistaFontFamily,
            fontSize = if (mono) 10.5.sp else 12.5.sp,
            color = colors.onSurface,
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
