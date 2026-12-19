package ir.coffevista.vista_native.features.chat.presentation.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.coffevista.vista_native.core.common.toPersianDigits
import ir.coffevista.vista_native.core.designsystem.component.rememberVistaHaptics
import ir.coffevista.vista_native.core.designsystem.component.resolveMusicTitle
import ir.coffevista.vista_native.core.designsystem.icon.VistaIcons
import ir.coffevista.vista_native.core.designsystem.motion.vistaPressScale
import ir.coffevista.vista_native.core.designsystem.theme.VistaFontFamily
import ir.coffevista.vista_native.core.designsystem.theme.vistaColors
import ir.coffevista.vista_native.core.designsystem.tokens.VistaBrandColors
import ir.coffevista.vista_native.features.chat.domain.model.AttachmentKind
import ir.coffevista.vista_native.features.chat.domain.model.AudioPinRange
import ir.coffevista.vista_native.features.chat.domain.model.AudioPinReplyCodec
import ir.coffevista.vista_native.features.chat.domain.model.Message
import ir.coffevista.vista_native.features.chat.presentation.audio.AudioWaveformExtractor
import ir.coffevista.vista_native.features.chat.presentation.audio.ChatAudioKind
import ir.coffevista.vista_native.features.chat.presentation.audio.ChatAudioPlayer
import ir.coffevista.vista_native.features.chat.presentation.audio.ChatAudioTrack
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * شیت حرفه‌ای انتخاب بازه‌ی دقیق روی ویوفرم ویس یا موزیک (الگوبرداری از تریم‌اسکرابر تلگرام):
 * - پس‌زمینه‌ی مات بدون نشت متن چت
 * - نمایش حباب ذره‌بین شناور زمان بالای دستگیره هنگام کشیدن
 * - دکمه‌های تنظیم دقیق ۱ ثانیه‌ای + پخش پیش‌نمایش زنده
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoicePinReplySheet(
    message: Message?,
    senderName: String,
    onConfirmRange: (Message, AudioPinRange) -> Unit,
    onDismiss: () -> Unit,
) {
    if (message == null) return
    val attachment = message.attachment ?: return
    val isMusic = attachment.kind == AttachmentKind.AUDIO
    val audioUrl = attachment.localUri?.takeIf(String::isNotBlank)
        ?: attachment.remoteUrl?.takeIf(String::isNotBlank)
        ?: return

    val context = LocalContext.current
    LaunchedEffect(context) { ChatAudioPlayer.attach(context) }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = rememberVistaHaptics()
    val density = LocalDensity.current
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    val totalDurationMs = ((attachment.durationSeconds ?: 1).coerceAtLeast(1) * 1000L)
    val minFrac = (AudioPinReplyCodec.MIN_SLICE_MS.toFloat() / totalDurationMs.toFloat()).coerceIn(0.04f, 0.9f)
    val maxFrac = (AudioPinReplyCodec.MAX_SLICE_MS.toFloat() / totalDurationMs.toFloat()).coerceIn(minFrac, 1f)
    val oneSecondFrac = (1000f / totalDurationMs.toFloat()).coerceIn(0.02f, 0.5f)

    var startFraction by remember(message.stableKey) {
        mutableFloatStateOf(0.10f.coerceIn(0f, (1f - minFrac).coerceAtLeast(0f)))
    }
    var endFraction by remember(message.stableKey) {
        mutableFloatStateOf((startFraction + minOf(0.35f, maxFrac)).coerceIn(startFraction + minFrac, 1f))
    }
    var draggingHandle by remember(message.stableKey) { mutableIntStateOf(0) } // 0=none, 1=start, 2=end, 3=window
    var lastHapticBucket by remember { mutableIntStateOf(-1) }

    val startMs = (startFraction * totalDurationMs).toLong()
    val endMs = (endFraction * totalDurationMs).toLong().coerceAtLeast(startMs + 500L)
    val selectedRange = remember(startMs, endMs, isMusic) {
        AudioPinReplyCodec.clamp(startMs, endMs, totalDurationMs, isMusic)
    }

    val track = remember(message.stableKey, audioUrl) {
        ChatAudioTrack(
            id = message.stableKey,
            url = audioUrl,
            kind = if (isMusic) ChatAudioKind.MUSIC else ChatAudioKind.VOICE,
            title = if (isMusic) resolveMusicTitle(attachment.audioTitle, attachment.fileName ?: audioUrl) else senderName,
            artist = attachment.audioArtist,
            durationMs = totalDurationMs,
            senderName = senderName,
            conversationId = message.conversationId,
            createdAtEpochMillis = message.createdAtEpochMillis,
            fallbackUrl = attachment.remoteUrl?.takeIf { it.isNotBlank() && it != audioUrl },
        )
    }

    val playerState by ChatAudioPlayer.state.collectAsState()
    val globalPosMs by ChatAudioPlayer.position.collectAsState()
    val activeRange by ChatAudioPlayer.activeRange.collectAsState()

    val isPreviewPlaying = playerState.isActive(track.id) &&
        playerState.isPlaying &&
        activeRange?.trackId == track.id

    val playheadFraction = if (playerState.isActive(track.id) && activeRange?.trackId == track.id && totalDurationMs > 0L) {
        (globalPosMs.toFloat() / totalDurationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        -1f
    }

    val suppliedWave = attachment.parsedWaveform
    val hasSupplied = remember(suppliedWave) { AudioWaveformExtractor.hasMeaningfulVariation(suppliedWave) }
    var extractedWave by remember(audioUrl) { mutableStateOf(AudioWaveformExtractor.getCached(audioUrl)) }
    LaunchedEffect(audioUrl, hasSupplied) {
        if (!hasSupplied && extractedWave == null) {
            AudioWaveformExtractor.extract(context, audioUrl, targetBars = 56)?.let {
                extractedWave = it
            }
        }
    }
    val amplitudes = remember(suppliedWave, hasSupplied, extractedWave) {
        when {
            hasSupplied -> {
                val min = suppliedWave.minOrNull() ?: 0f
                val max = suppliedWave.maxOrNull() ?: 1f
                val span = (max - min).coerceAtLeast(0.01f)
                suppliedWave.map { ((it - min) / span * 0.85f + 0.15f).coerceIn(0.12f, 1f) }
            }
            !extractedWave.isNullOrEmpty() -> extractedWave!!
            else -> List(48) { idx -> 0.25f + 0.55f * abs(kotlin.math.sin(idx * 0.45f)).toFloat() }
        }
    }

    // Opaque Telegram-grade surfaces
    val sheetSurface = if (isDark) Color(0xFF14171E) else Color(0xFFF3F5F8)
    val cardSurface = if (isDark) Color(0xFF1D212A) else Color(0xFFFFFFFF)
    val subtleBorder = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.07f)
    val viuBlue = MaterialTheme.vistaColors.viuBlue

    ModalBottomSheet(
        onDismissRequest = {
            if (isPreviewPlaying) ChatAudioPlayer.pause()
            onDismiss()
        },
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
                    .padding(horizontal = 18.dp, vertical = 8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.vistaColors.viuBlueContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = VistaIcons.VoicePinReply,
                            contentDescription = null,
                            tint = viuBlue,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "انتخاب ثانیه دقیق برای ریپلای",
                            fontFamily = VistaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.5.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "دستگیره‌های آبی را بکشید یا با + / - تنظیم کنید",
                            fontFamily = VistaFontFamily,
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = {
                            if (isPreviewPlaying) ChatAudioPlayer.pause()
                            onDismiss()
                        },
                        modifier = Modifier.size(34.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "بستن",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cardSurface,
                    border = BorderStroke(0.7.dp, subtleBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.vistaColors.viuBlueContainer,
                            ) {
                                val sliceSecs = ((selectedRange.durationMs + 500L) / 1000L).toInt().coerceAtLeast(1)
                                Text(
                                    text = "${AudioPinReplyCodec.formatRangeCompact(selectedRange)}  •  ${sliceSecs.toPersianDigits()} ثانیه",
                                    fontFamily = VistaFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
                                    color = viuBlue,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = viuBlue,
                                modifier = Modifier
                                    .vistaPressScale(0.94f)
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable {
                                        haptics.tap()
                                        if (isPreviewPlaying) {
                                            ChatAudioPlayer.pause()
                                        } else {
                                            ChatAudioPlayer.playRange(
                                                track = track,
                                                startMs = selectedRange.startMs,
                                                endMs = selectedRange.endMs,
                                            )
                                        }
                                    },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    AnimatedContent(
                                        targetState = isPreviewPlaying,
                                        transitionSpec = {
                                            (fadeIn(tween(130)) + scaleIn(tween(130))) togetherWith
                                                (fadeOut(tween(100)) + scaleOut(tween(100)))
                                        },
                                        label = "pin_preview_play",
                                    ) { playing ->
                                        Icon(
                                            imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = null,
                                            tint = MaterialTheme.vistaColors.onViuBlue,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                    Text(
                                        text = if (isPreviewPlaying) "توقف" else "پیش‌نمایش",
                                        fontFamily = VistaFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.vistaColors.onViuBlue,
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        // Interactive Waveform Scrubber with Floating Handle Magnifier Pill
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                val trackWidthPx = with(density) { (maxWidth - 20.dp).toPx() }.coerceAtLeast(1f)
                                val activeMagnifierFrac = when (draggingHandle) {
                                    1 -> startFraction
                                    2 -> endFraction
                                    3 -> (startFraction + endFraction) / 2f
                                    else -> -1f
                                }
                                val magnifierText = when (draggingHandle) {
                                    1 -> AudioPinReplyCodec.formatClock(selectedRange.startMs)
                                    2 -> AudioPinReplyCodec.formatClock(selectedRange.endMs)
                                    3 -> AudioPinReplyCodec.formatRangeCompact(selectedRange)
                                    else -> ""
                                }

                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(26.dp),
                                    ) {
                                        androidx.compose.animation.AnimatedVisibility(
                                            visible = draggingHandle != 0 && activeMagnifierFrac >= 0f,
                                            enter = fadeIn(tween(100)) + scaleIn(tween(100), initialScale = 0.85f),
                                            exit = fadeOut(tween(100)) + scaleOut(tween(100)),
                                            modifier = Modifier.offset {
                                                val padPx = with(density) { 10.dp.toPx() }
                                                val xPx = (padPx + activeMagnifierFrac * trackWidthPx - with(density) { 26.dp.toPx() })
                                                    .coerceIn(0f, (trackWidthPx - with(density) { 36.dp.toPx() }).coerceAtLeast(0f))
                                                IntOffset(xPx.roundToInt(), 0)
                                            },
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = viuBlue,
                                                shadowElevation = 4.dp,
                                            ) {
                                                Text(
                                                    text = magnifierText,
                                                    fontFamily = VistaFontFamily,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                )
                                            }
                                        }
                                    }

                                    val dimmedBar = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.24f)
                                    val handleFill = viuBlue
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(74.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(sheetSurface.copy(alpha = 0.85f))
                                            .pointerInput(message.stableKey, totalDurationMs) {
                                                detectTapGestures { offset ->
                                                    if (size.width <= 0) return@detectTapGestures
                                                    val tapFrac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                                    val halfSpan = ((endFraction - startFraction) / 2f).coerceAtLeast(minFrac / 2f)
                                                    var ns = (tapFrac - halfSpan).coerceIn(0f, (1f - halfSpan * 2f).coerceAtLeast(0f))
                                                    val ne = (ns + halfSpan * 2f).coerceIn(ns + minFrac, 1f)
                                                    ns = (ne - halfSpan * 2f).coerceAtLeast(0f)
                                                    startFraction = ns
                                                    endFraction = ne
                                                    haptics.tap()
                                                }
                                            }
                                            .pointerInput(message.stableKey, totalDurationMs) {
                                                detectHorizontalDragGestures(
                                                    onDragStart = { offset ->
                                                        if (size.width <= 0) return@detectHorizontalDragGestures
                                                        val xFrac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                                        val distStart = abs(xFrac - startFraction)
                                                        val distEnd = abs(xFrac - endFraction)
                                                        draggingHandle = when {
                                                            distStart <= distEnd && distStart < 0.12f -> 1
                                                            distEnd < 0.12f -> 2
                                                            xFrac in startFraction..endFraction -> 3
                                                            distStart <= distEnd -> 1
                                                            else -> 2
                                                        }
                                                    },
                                                    onHorizontalDrag = { change, dragAmount ->
                                                        change.consume()
                                                        if (size.width <= 0) return@detectHorizontalDragGestures
                                                        val deltaFrac = dragAmount / size.width.toFloat()
                                                        when (draggingHandle) {
                                                            1 -> {
                                                                val next = (startFraction + deltaFrac).coerceIn(
                                                                    (endFraction - maxFrac).coerceAtLeast(0f),
                                                                    (endFraction - minFrac).coerceAtLeast(0f),
                                                                )
                                                                startFraction = next
                                                            }
                                                            2 -> {
                                                                val next = (endFraction + deltaFrac).coerceIn(
                                                                    (startFraction + minFrac).coerceAtMost(1f),
                                                                    (startFraction + maxFrac).coerceAtMost(1f),
                                                                )
                                                                endFraction = next
                                                            }
                                                            3 -> {
                                                                val span = endFraction - startFraction
                                                                val ns = (startFraction + deltaFrac).coerceIn(0f, (1f - span).coerceAtLeast(0f))
                                                                startFraction = ns
                                                                endFraction = ns + span
                                                            }
                                                        }
                                                        val bucket = ((startFraction * totalDurationMs) / 1_500L).toInt()
                                                        if (bucket != lastHapticBucket) {
                                                            lastHapticBucket = bucket
                                                            haptics.tap()
                                                        }
                                                    },
                                                    onDragEnd = { draggingHandle = 0 },
                                                    onDragCancel = { draggingHandle = 0 },
                                                )
                                            }
                                            .padding(horizontal = 10.dp, vertical = 10.dp),
                                    ) {
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            val w = size.width
                                            val h = size.height
                                            if (w <= 0f || h <= 0f) return@Canvas

                                            val leftX = (startFraction * w).coerceIn(0f, w)
                                            val rightX = (endFraction * w).coerceIn(leftX, w)

                                            drawRoundRect(
                                                color = viuBlue.copy(alpha = 0.14f),
                                                topLeft = Offset(leftX, 0f),
                                                size = Size((rightX - leftX).coerceAtLeast(2f), h),
                                                cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                                            )

                                            val barWidth = 2.6.dp.toPx()
                                            val barPitch = 4.4.dp.toPx()
                                            val barCount = (w / barPitch).toInt().coerceIn(20, 76)
                                            val totalDrawnWidth = (barCount - 1) * barPitch + barWidth
                                            val originX = ((w - totalDrawnWidth) / 2f).coerceAtLeast(0f)
                                            val maxBarH = (h - 10.dp.toPx()).coerceAtLeast(8.dp.toPx())
                                            val minBarH = 4.dp.toPx()
                                            val barCorner = CornerRadius(barWidth / 2f, barWidth / 2f)

                                            for (i in 0 until barCount) {
                                                val samplePos = if (barCount > 1) {
                                                    (i.toFloat() / (barCount - 1).toFloat()) * (amplitudes.size - 1)
                                                } else 0f
                                                val lo = samplePos.toInt().coerceIn(0, amplitudes.lastIndex)
                                                val hi = (lo + 1).coerceIn(0, amplitudes.lastIndex)
                                                val frac = samplePos - lo
                                                val amp = amplitudes[lo] * (1f - frac) + amplitudes[hi] * frac
                                                val barH = (minBarH + amp * (maxBarH - minBarH)).coerceIn(minBarH, maxBarH)
                                                val x = originX + i * barPitch
                                                val top = (h - barH) / 2f
                                                val inWindow = x + barWidth / 2f in leftX..rightX
                                                drawRoundRect(
                                                    color = if (inWindow) viuBlue else dimmedBar,
                                                    topLeft = Offset(x, top),
                                                    size = Size(barWidth, barH),
                                                    cornerRadius = barCorner,
                                                )
                                            }

                                            if (playheadFraction in 0f..1f) {
                                                val playX = (playheadFraction * w).coerceIn(0f, w)
                                                drawLine(
                                                    color = VistaBrandColors.Coral,
                                                    start = Offset(playX, 2.dp.toPx()),
                                                    end = Offset(playX, h - 2.dp.toPx()),
                                                    strokeWidth = 2.dp.toPx(),
                                                )
                                            }

                                            val handleW = 5.dp.toPx()
                                            val capR = 4.dp.toPx()
                                            drawRoundRect(
                                                color = handleFill,
                                                topLeft = Offset((leftX - handleW / 2f).coerceIn(0f, w - handleW), 0f),
                                                size = Size(handleW, h),
                                                cornerRadius = CornerRadius(handleW / 2f, handleW / 2f),
                                            )
                                            drawCircle(Color.White, radius = capR, center = Offset(leftX, h / 2f))
                                            drawCircle(handleFill, radius = capR * 0.55f, center = Offset(leftX, h / 2f))

                                            drawRoundRect(
                                                color = handleFill,
                                                topLeft = Offset((rightX - handleW / 2f).coerceIn(0f, w - handleW), 0f),
                                                size = Size(handleW, h),
                                                cornerRadius = CornerRadius(handleW / 2f, handleW / 2f),
                                            )
                                            drawCircle(Color.White, radius = capR, center = Offset(rightX, h / 2f))
                                            drawCircle(handleFill, radius = capR * 0.55f, center = Offset(rightX, h / 2f))
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        // Fine-tune +/- 1s Nudge Strip
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            FineTuneNudgeGroup(
                                label = "شروع",
                                onMinus = {
                                    haptics.tap()
                                    startFraction = (startFraction - oneSecondFrac).coerceIn(
                                        (endFraction - maxFrac).coerceAtLeast(0f),
                                        (endFraction - minFrac).coerceAtLeast(0f),
                                    )
                                },
                                onPlus = {
                                    haptics.tap()
                                    startFraction = (startFraction + oneSecondFrac).coerceIn(
                                        (endFraction - maxFrac).coerceAtLeast(0f),
                                        (endFraction - minFrac).coerceAtLeast(0f),
                                    )
                                },
                                subtleBorder = subtleBorder,
                            )
                            FineTuneNudgeGroup(
                                label = "پایان",
                                onMinus = {
                                    haptics.tap()
                                    endFraction = (endFraction - oneSecondFrac).coerceIn(
                                        (startFraction + minFrac).coerceAtMost(1f),
                                        (startFraction + maxFrac).coerceAtMost(1f),
                                    )
                                },
                                onPlus = {
                                    haptics.tap()
                                    endFraction = (endFraction + oneSecondFrac).coerceIn(
                                        (startFraction + minFrac).coerceAtMost(1f),
                                        (startFraction + maxFrac).coerceAtMost(1f),
                                    )
                                },
                                subtleBorder = subtleBorder,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                Button(
                    onClick = {
                        if (isPreviewPlaying) ChatAudioPlayer.pause()
                        haptics.confirm()
                        onConfirmRange(message, selectedRange)
                        onDismiss()
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = viuBlue,
                        contentColor = MaterialTheme.vistaColors.onViuBlue,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .vistaPressScale(0.97f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "تأیید بازه و ریپلای نقطه‌ای",
                        fontFamily = VistaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                    )
                }

                Spacer(Modifier.height(6.dp))
            }
        }
    }
}

@Composable
private fun FineTuneNudgeGroup(
    label: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    subtleBorder: Color,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = label,
            fontFamily = VistaFontFamily,
            fontSize = 11.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
            border = BorderStroke(0.6.dp, subtleBorder),
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onMinus),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Remove,
                    contentDescription = "۱ ثانیه قبل",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(15.dp),
                )
            }
        }
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
            border = BorderStroke(0.6.dp, subtleBorder),
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onPlus),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "۱ ثانیه بعد",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(15.dp),
                )
            }
        }
    }
}

/**
 * مینی-ویوفرم واقعی برش صوتی (در صورت وجود نمونه‌های واقعی ویس، همان موج برش‌خورده نمایش داده می‌شود).
 */
@Composable
fun AudioSliceMiniWaveform(
    barColor: Color,
    activeBarColor: Color = barColor,
    progress: Float = 1f,
    amplitudes: List<Float> = emptyList(),
    modifier: Modifier = Modifier,
) {
    val heights = remember(amplitudes) {
        if (amplitudes.size >= 6) amplitudes
        else listOf(0.35f, 0.72f, 0.52f, 0.94f, 0.68f, 0.40f, 0.85f, 0.60f, 0.90f, 0.48f, 0.76f, 0.38f, 0.64f, 0.82f, 0.44f, 0.70f)
    }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Canvas(modifier = modifier) {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@Canvas
            val count = heights.size
            val pitch = w / count
            val barW = (pitch * 0.56f).coerceIn(1.5.dp.toPx(), 2.8.dp.toPx())
            val corner = CornerRadius(barW / 2f, barW / 2f)
            val splitX = w * progress.coerceIn(0f, 1f)

            heights.forEachIndexed { idx, amp ->
                val x = idx * pitch + (pitch - barW) / 2f
                val barH = (h * amp).coerceAtLeast(3.dp.toPx())
                val top = (h - barH) / 2f
                val color = if (x <= splitX) activeBarColor else barColor.copy(alpha = 0.34f)
                drawRoundRect(
                    color = color,
                    topLeft = Offset(x, top),
                    size = Size(barW, barH),
                    cornerRadius = corner,
                )
            }
        }
    }
}

/**
 * کارت تودرتوی ریپلای نقطه‌ای درون حباب پیام با رینگ پیشرفت دایره‌ای زنده و موج واقعی همان بازه.
 */
@Composable
fun AudioSliceQuoteCard(
    senderLabel: String,
    range: AudioPinRange,
    targetTrack: ChatAudioTrack?,
    isOutgoingBubble: Boolean,
    containerColor: Color,
    accentColor: Color,
    primaryTextColor: Color,
    secondaryTextColor: Color,
    onJumpToRepliedMessage: () -> Unit,
    slicedAmplitudes: List<Float> = emptyList(),
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    LaunchedEffect(context) { ChatAudioPlayer.attach(context) }
    val haptics = rememberVistaHaptics()

    val playerState by ChatAudioPlayer.state.collectAsState()
    val globalPosMs by ChatAudioPlayer.position.collectAsState()
    val activeRange by ChatAudioPlayer.activeRange.collectAsState()

    val isPlayingThisSlice = targetTrack != null &&
        playerState.isActive(targetTrack.id) &&
        playerState.isPlaying &&
        activeRange?.trackId == targetTrack.id &&
        activeRange?.startMs == range.startMs &&
        activeRange?.endMs == range.endMs

    val sliceProgress = if (isPlayingThisSlice && range.durationMs > 0L) {
        ((globalPosMs - range.startMs).toFloat() / range.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    val ringTrackColor = if (isOutgoingBubble) Color.White.copy(alpha = 0.25f) else MaterialTheme.vistaColors.viuBlue.copy(alpha = 0.22f)
    val ringActiveColor = if (isOutgoingBubble) Color.White else MaterialTheme.vistaColors.viuBlue

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(containerColor)
            .clickable(onClick = onJumpToRepliedMessage)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(36.dp)
                .clip(RoundedCornerShape(1.5.dp))
                .background(accentColor),
        )
        Spacer(Modifier.width(8.dp))

        if (targetTrack != null) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(
                        if (isOutgoingBubble) Color.White.copy(alpha = 0.18f)
                        else MaterialTheme.vistaColors.viuBlueContainer,
                    )
                    .vistaPressScale(0.9f)
                    .clickable {
                        haptics.tap()
                        if (isPlayingThisSlice) {
                            ChatAudioPlayer.pause()
                        } else {
                            ChatAudioPlayer.playRange(
                                track = targetTrack,
                                startMs = range.startMs,
                                endMs = range.endMs,
                            )
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                if (isPlayingThisSlice) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(1.5.dp)) {
                        drawArc(
                            color = ringTrackColor,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
                        )
                        drawArc(
                            color = ringActiveColor,
                            startAngle = -90f,
                            sweepAngle = 360f * sliceProgress,
                            useCenter = false,
                            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
                        )
                    }
                }
                Icon(
                    imageVector = if (isPlayingThisSlice) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlayingThisSlice) "توقف برش" else "پخش این بازه",
                    tint = if (isOutgoingBubble) Color.White else MaterialTheme.vistaColors.viuBlue,
                    modifier = Modifier.size(17.dp),
                )
            }
            Spacer(Modifier.width(8.dp))
        }

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "پاسخ به $senderLabel",
                    fontFamily = VistaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            if (isOutgoingBubble) Color.White.copy(alpha = 0.18f)
                            else MaterialTheme.vistaColors.viuBlueContainer,
                        )
                        .padding(horizontal = 6.dp, vertical = 1.dp),
                ) {
                    Text(
                        text = AudioPinReplyCodec.formatRangeCompact(range),
                        fontFamily = VistaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = if (isOutgoingBubble) Color.White else MaterialTheme.vistaColors.viuBlue,
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                AudioSliceMiniWaveform(
                    barColor = secondaryTextColor,
                    activeBarColor = if (isPlayingThisSlice) {
                        if (isOutgoingBubble) Color.White else MaterialTheme.vistaColors.viuBlue
                    } else {
                        primaryTextColor.copy(alpha = 0.72f)
                    },
                    progress = if (isPlayingThisSlice) sliceProgress else 1f,
                    amplitudes = slicedAmplitudes,
                    modifier = Modifier
                        .width(74.dp)
                        .height(14.dp),
                )
                Text(
                    text = if (range.isMusic) "بخش موسیقی" else "بخش ویس",
                    fontFamily = VistaFontFamily,
                    fontSize = 11.sp,
                    color = secondaryTextColor,
                    maxLines = 1,
                )
            }
        }
    }
}
