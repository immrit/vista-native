package ir.coffevista.vista_native.core.designsystem.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.coffevista.vista_native.core.designsystem.tokens.VistaBrandColors
import java.time.Duration
import java.time.Instant
import kotlinx.coroutines.delay

private const val NOTE_MAX_LENGTH = 60

/**
 * Vista Liquid Glass note composer bottom sheet.
 * Places an interactive live-editable thought bubble directly above the user's avatar
 * with keyboard-friendly docked controls and animated prompt inspiration.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VistaNoteComposerSheet(
    currentContent: String?,
    expiresAt: String? = null,
    isSaving: Boolean,
    errorMessage: String?,
    prompts: List<String>,
    quickChips: List<String>,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
    onDelete: (() -> Unit)? = null,
    onClearError: () -> Unit = {},
    avatarContent: @Composable (Modifier) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val haptics = LocalHapticFeedback.current
    val focusRequester = remember { FocusRequester() }

    val safePrompts = remember(prompts) {
        prompts.ifEmpty { listOf("به چی فکر می‌کنی؟") }
    }
    var promptIndex by remember { mutableIntStateOf(0) }
    val activePrompt = safePrompts[promptIndex % safePrompts.size]
    var diceRotationTarget by remember { mutableFloatStateOf(0f) }
    val diceRotation by animateFloatAsState(
        targetValue = diceRotationTarget,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "notePromptSpin",
    )

    val initialText = remember(currentContent) { currentContent.orEmpty().take(NOTE_MAX_LENGTH) }
    var fieldValue by remember(initialText) {
        mutableStateOf(TextFieldValue(text = initialText, selection = TextRange(initialText.length)))
    }
    var bubblePulseCount by remember { mutableIntStateOf(0) }
    val bubbleScale by animateFloatAsState(
        targetValue = if (bubblePulseCount > 0) 1.02f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow),
        label = "noteBubblePop",
    )
    LaunchedEffect(bubblePulseCount) {
        if (bubblePulseCount > 0) {
            delay(130)
            bubblePulseCount = 0
        }
    }

    LaunchedEffect(Unit) {
        delay(140)
        runCatching { focusRequester.requestFocus() }
    }

    val sheetBg = if (isDark) Color(0xFF0C1016) else Color(0xFFF7F9FC)
    val glassSurface = if (isDark) Color(0xFF161C26) else Color(0xFFFFFFFF)
    val softSurface = if (isDark) Color(0xFF141922) else Color(0xFFEDF2F7)
    val hairline = if (isDark) Color(0x26FFFFFF) else Color(0x16000000)
    val textPrimary = if (isDark) Color(0xFFF4F6FA) else Color(0xFF101319)
    val textSecondary = if (isDark) Color(0xFF939CA8) else Color(0xFF5D6573)

    val trimmed = fieldValue.text.trim()
    val hasExistingNote = !currentContent.isNullOrBlank()
    val remainingLabel = remember(expiresAt, hasExistingNote) {
        formatRemainingNoteLabel(expiresAt, hasExistingNote)
    }

    ModalBottomSheet(
        onDismissRequest = { if (!isSaving) onDismiss() },
        sheetState = sheetState,
        dragHandle = null,
        containerColor = sheetBg,
        scrimColor = Color.Black.copy(alpha = if (isDark) 0.68f else 0.44f),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = if (isDark) {
                                listOf(Color(0xFF111722), Color(0xFF0B0E14))
                            } else {
                                listOf(Color(0xFFFFFFFF), Color(0xFFF3F6FA))
                            },
                        ),
                    )
                    .imePadding()
                    .navigationBarsPadding(),
            ) {
                // Soft Vista brand ambient glow behind hero stage
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .align(Alignment.TopCenter),
                ) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                VistaBrandColors.ViuBlue.copy(alpha = if (isDark) 0.13f else 0.10f),
                                Color.Transparent,
                            ),
                            center = androidx.compose.ui.geometry.Offset(size.width * 0.5f, size.height * 0.42f),
                            radius = size.minDimension * 0.85f,
                        ),
                        center = androidx.compose.ui.geometry.Offset(size.width * 0.5f, size.height * 0.42f),
                        radius = size.minDimension * 0.85f,
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                VistaBrandColors.CoralSoft.copy(alpha = if (isDark) 0.07f else 0.06f),
                                Color.Transparent,
                            ),
                            center = androidx.compose.ui.geometry.Offset(size.width * 0.34f, size.height * 0.58f),
                            radius = size.minDimension * 0.65f,
                        ),
                        center = androidx.compose.ui.geometry.Offset(size.width * 0.34f, size.height * 0.58f),
                        radius = size.minDimension * 0.65f,
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // 1. Minimal Vista Glass Top Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        GlassCircleActionButton(
                            onClick = { if (!isSaving) onDismiss() },
                            enabled = !isSaving,
                            backgroundColor = softSurface,
                            borderColor = hairline,
                            contentDescription = "بستن",
                        ) {
                            Icon(
                                imageVector = NoteIcons.Close,
                                contentDescription = null,
                                tint = textPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                        }

                        // Subtle center identity pill
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = softSurface.copy(alpha = if (isDark) 0.88f else 0.92f),
                            border = BorderStroke(0.8.dp, hairline),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (hasExistingNote) VistaBrandColors.ViuBlue
                                            else VistaBrandColors.CoralSoft,
                                        ),
                                )
                                Text(
                                    text = "یادداشت وضعیت",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = textPrimary,
                                )
                            }
                        }

                        if (onDelete != null && hasExistingNote) {
                            GlassCircleActionButton(
                                onClick = {
                                    if (!isSaving) {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onDelete()
                                    }
                                },
                                enabled = !isSaving,
                                backgroundColor = VistaBrandColors.Coral.copy(alpha = if (isDark) 0.16f else 0.10f),
                                borderColor = VistaBrandColors.Coral.copy(alpha = 0.34f),
                                contentDescription = "حذف یادداشت",
                            ) {
                                Icon(
                                    imageVector = NoteIcons.Trash,
                                    contentDescription = null,
                                    tint = VistaBrandColors.CoralSoft,
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.size(36.dp))
                        }
                    }

                    // 2. Scrollable Hero Composer Stage (Bubble + Avatar + Quick Moods)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Spacer(modifier = Modifier.height(6.dp))

                        // Interactive Floating Thought Bubble directly above avatar
                        val hasTypedText = fieldValue.text.isNotEmpty()
                        val bubbleBorderBrush = if (hasTypedText) {
                            Brush.linearGradient(
                                listOf(
                                    VistaBrandColors.ViuBlue.copy(alpha = 0.85f),
                                    VistaBrandColors.CoralSoft.copy(alpha = 0.65f),
                                    VistaBrandColors.ViuBlue.copy(alpha = 0.85f),
                                ),
                            )
                        } else {
                            SolidColor(hairline)
                        }

                        val textSizeSpec = when {
                            fieldValue.text.length <= 16 -> Triple(16.sp, 22.sp, 3)
                            fieldValue.text.length <= 36 -> Triple(14.5.sp, 20.sp, 3)
                            else -> Triple(13.5.sp, 18.5.sp, 4)
                        }

                        Box(
                            modifier = Modifier
                                .scale(bubbleScale)
                                .padding(horizontal = 24.dp),
                            contentAlignment = Alignment.TopCenter,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = glassSurface,
                                shadowElevation = if (isDark) 12.dp else 8.dp,
                                border = BorderStroke(if (hasTypedText) 1.25.dp else 1.dp, bubbleBorderBrush),
                                modifier = Modifier
                                    .widthIn(min = 148.dp, max = 272.dp)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                    ) {
                                        runCatching { focusRequester.requestFocus() }
                                    },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(
                                        modifier = Modifier.weight(1f, fill = false),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        BasicTextField(
                                            value = fieldValue,
                                            onValueChange = { incoming ->
                                                val sanitized = incoming.text
                                                    .replace("\r", "")
                                                    .take(NOTE_MAX_LENGTH)
                                                fieldValue = incoming.copy(
                                                    text = sanitized,
                                                    selection = TextRange(
                                                        incoming.selection.start.coerceIn(0, sanitized.length),
                                                        incoming.selection.end.coerceIn(0, sanitized.length),
                                                    ),
                                                )
                                                if (errorMessage != null) onClearError()
                                            },
                                            enabled = !isSaving,
                                            singleLine = false,
                                            maxLines = textSizeSpec.third,
                                            textStyle = TextStyle(
                                                fontSize = textSizeSpec.first,
                                                lineHeight = textSizeSpec.second,
                                                fontWeight = FontWeight.SemiBold,
                                                color = textPrimary,
                                                textAlign = TextAlign.Center,
                                                textDirection = TextDirection.ContentOrRtl,
                                            ),
                                            cursorBrush = SolidColor(VistaBrandColors.ViuBlue),
                                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                            keyboardActions = KeyboardActions(
                                                onDone = {
                                                    if (trimmed.isNotEmpty() && !isSaving) {
                                                        onSave(trimmed)
                                                    }
                                                },
                                            ),
                                            modifier = Modifier
                                                .wrapContentWidth()
                                                .widthIn(min = 104.dp, max = 216.dp)
                                                .focusRequester(focusRequester),
                                            decorationBox = { innerTextField ->
                                                Box(contentAlignment = Alignment.Center) {
                                                    if (fieldValue.text.isEmpty()) {
                                                        AnimatedContent(
                                                            targetState = activePrompt,
                                                            transitionSpec = {
                                                                (fadeIn(tween(180)) + slideInVertically { it / 4 })
                                                                    .togetherWith(fadeOut(tween(140)) + slideOutVertically { -it / 4 })
                                                            },
                                                            label = "promptCrossfade",
                                                        ) { promptText ->
                                                            Text(
                                                                text = promptText,
                                                                style = TextStyle(
                                                                    fontSize = 14.sp,
                                                                    lineHeight = 19.sp,
                                                                    fontWeight = FontWeight.Medium,
                                                                    color = textSecondary.copy(alpha = 0.78f),
                                                                    textAlign = TextAlign.Center,
                                                                    textDirection = TextDirection.ContentOrRtl,
                                                                ),
                                                                maxLines = 2,
                                                                overflow = TextOverflow.Ellipsis,
                                                            )
                                                        }
                                                    }
                                                    innerTextField()
                                                }
                                            },
                                        )
                                    }

                                    if (hasTypedText && !isSaving) {
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(softSurface)
                                                .clickable {
                                                    fieldValue = TextFieldValue("")
                                                    if (errorMessage != null) onClearError()
                                                },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = NoteIcons.Close,
                                                contentDescription = "پاک کردن متن",
                                                tint = textSecondary,
                                                modifier = Modifier.size(11.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Descending Glass Thought Trail Dots
                        Spacer(modifier = Modifier.height(5.dp))
                        Row(modifier = Modifier.padding(end = 30.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(11.dp)
                                    .shadow(4.dp, CircleShape)
                                    .clip(CircleShape)
                                    .background(glassSurface)
                                    .border(0.9.dp, hairline, CircleShape),
                            )
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Row(modifier = Modifier.padding(end = 18.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(6.5.dp)
                                    .shadow(2.dp, CircleShape)
                                    .clip(CircleShape)
                                    .background(glassSurface)
                                    .border(0.75.dp, hairline, CircleShape),
                            )
                        }

                        // User Circular Avatar with Prompt Shuffle Corner Action
                        Box(
                            modifier = Modifier.size(92.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(84.dp)
                                    .shadow(if (isDark) 10.dp else 6.dp, CircleShape)
                                    .clip(CircleShape)
                                    .border(
                                        width = 2.dp,
                                        brush = if (hasTypedText) {
                                            Brush.linearGradient(
                                                listOf(
                                                    VistaBrandColors.ViuBlue,
                                                    VistaBrandColors.CoralSoft,
                                                ),
                                            )
                                        } else {
                                            SolidColor(hairline)
                                        },
                                        shape = CircleShape,
                                    )
                                    .padding(2.5.dp)
                                    .clip(CircleShape),
                            ) {
                                avatarContent(Modifier.fillMaxSize())
                            }

                            // Shuffle Prompt Corner Pill (Vista touch)
                            Surface(
                                shape = CircleShape,
                                color = glassSurface,
                                shadowElevation = 4.dp,
                                border = BorderStroke(1.dp, hairline),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(28.dp)
                                    .clickable(enabled = !isSaving) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        diceRotationTarget += 180f
                                        promptIndex = (promptIndex + 1) % safePrompts.size
                                    },
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = NoteIcons.SparkRefresh,
                                        contentDescription = "پیشنهاد جمله",
                                        tint = VistaBrandColors.ViuBlue,
                                        modifier = Modifier
                                            .size(15.dp)
                                            .rotate(diceRotation),
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Quick Mood Chips Strip
                        if (quickChips.isNotEmpty()) {
                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                items(quickChips, key = { it }) { chip ->
                                    val selected = trimmed == chip
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (selected) {
                                            VistaBrandColors.ViuBlue.copy(alpha = if (isDark) 0.22f else 0.14f)
                                        } else {
                                            softSurface.copy(alpha = if (isDark) 0.78f else 0.92f)
                                        },
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) VistaBrandColors.ViuBlue.copy(alpha = 0.7f) else hairline,
                                        ),
                                        modifier = Modifier.clickable(enabled = !isSaving) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            val next = chip.take(NOTE_MAX_LENGTH)
                                            fieldValue = TextFieldValue(
                                                text = next,
                                                selection = TextRange(next.length),
                                            )
                                            bubblePulseCount++
                                            if (errorMessage != null) onClearError()
                                        },
                                    ) {
                                        Text(
                                            text = chip,
                                            fontSize = 12.sp,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                            color = if (selected) VistaBrandColors.ViuBlue else textSecondary,
                                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                        }
                    }

                    // Inline Error Pill
                    AnimatedVisibility(visible = !errorMessage.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = VistaBrandColors.Coral.copy(alpha = if (isDark) 0.16f else 0.10f),
                            border = BorderStroke(0.8.dp, VistaBrandColors.Coral.copy(alpha = 0.36f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = errorMessage.orEmpty(),
                                color = if (isDark) Color(0xFFFF8A7A) else VistaBrandColors.CoralDeep,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }

                    // 3. Docked Vista Glass Action Bar right above Keyboard
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(softSurface.copy(alpha = if (isDark) 0.56f else 0.78f)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(0.75.dp)
                                .background(hairline),
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            // 24h Badge + Char Ring Progress
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                NoteCharCounterRing(
                                    count = fieldValue.text.length,
                                    max = NOTE_MAX_LENGTH,
                                    isDark = isDark,
                                    textSecondary = textSecondary,
                                )

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = NoteIcons.Clock,
                                        contentDescription = null,
                                        tint = textSecondary,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = remainingLabel,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }

                            // Primary Share / Update Action Pill
                            val canPublish = trimmed.isNotEmpty() && !isSaving
                            Button(
                                onClick = {
                                    if (canPublish) {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onSave(trimmed)
                                    }
                                },
                                enabled = canPublish,
                                shape = RoundedCornerShape(50),
                                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 0.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = VistaBrandColors.ViuBlue,
                                    contentColor = Color.White,
                                    disabledContainerColor = if (isSaving) {
                                        VistaBrandColors.ViuBlue.copy(alpha = 0.78f)
                                    } else if (isDark) {
                                        Color(0xFF1F2631)
                                    } else {
                                        Color(0xFFDDE3EC)
                                    },
                                    disabledContentColor = if (isSaving) {
                                        Color.White
                                    } else {
                                        textSecondary.copy(alpha = 0.6f)
                                    },
                                ),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                modifier = Modifier.height(40.dp),
                            ) {
                                if (isSaving) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(15.dp),
                                        strokeWidth = 2.dp,
                                        color = Color.White,
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "در حال ثبت...",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                } else {
                                    Text(
                                        text = if (hasExistingNote) "به‌روزرسانی" else "اشتراک‌گذاری",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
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
private fun GlassCircleActionButton(
    onClick: () -> Unit,
    enabled: Boolean,
    backgroundColor: Color,
    borderColor: Color,
    contentDescription: String,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = CircleShape,
        color = backgroundColor,
        border = BorderStroke(0.9.dp, borderColor),
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}

@Composable
private fun NoteCharCounterRing(
    count: Int,
    max: Int,
    isDark: Boolean,
    textSecondary: Color,
) {
    val progress = (count.toFloat() / max.toFloat()).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
        label = "charProgress",
    )
    val ringColor = when {
        count >= 55 -> Color(0xFFEF4444)
        count >= 45 -> Color(0xFFF59E0B)
        count > 0 -> VistaBrandColors.ViuBlue
        else -> textSecondary.copy(alpha = 0.45f)
    }
    val trackColor = if (isDark) Color(0x26FFFFFF) else Color(0x1A000000)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier.size(20.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = 2.3.dp.toPx()
                drawArc(
                    color = trackColor,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )
                if (animatedProgress > 0f) {
                    drawArc(
                        color = ringColor,
                        startAngle = -90f,
                        sweepAngle = 360f * animatedProgress,
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )
                }
            }
        }
        Text(
            text = "${max - count}",
            fontSize = 11.5.sp,
            fontWeight = if (count >= 45) FontWeight.Bold else FontWeight.Medium,
            color = if (count >= 45) ringColor else textSecondary,
        )
    }
}

private fun formatRemainingNoteLabel(expiresAt: String?, hasExistingNote: Boolean): String {
    if (!hasExistingNote || expiresAt.isNullOrBlank()) return "نمایش ۲۴ ساعته"
    val expiryInstant = runCatching {
        val trimmed = expiresAt.trim()
        val epochMillis = trimmed.toLongOrNull()
        if (epochMillis != null) Instant.ofEpochMilli(epochMillis) else Instant.parse(trimmed)
    }.getOrNull() ?: return "نمایش ۲۴ ساعته"

    val remaining = Duration.between(Instant.now(), expiryInstant)
    val hours = remaining.toHours()
    val minutes = remaining.toMinutes()
    return when {
        minutes <= 0 -> "در آستانه انقضا"
        hours < 1 -> "${minutes} دقیقه مانده"
        else -> "${hours} ساعت مانده"
    }
}

private object NoteIcons {
    private val StrokeBrush = SolidColor(Color.Black)

    val Close: ImageVector by lazy {
        ImageVector.Builder(
            name = "NoteClose",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                stroke = StrokeBrush,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(18f, 6f)
                lineTo(6f, 18f)
                moveTo(6f, 6f)
                lineTo(18f, 18f)
            }
        }.build()
    }

    val Trash: ImageVector by lazy {
        ImageVector.Builder(
            name = "NoteTrash",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                stroke = StrokeBrush,
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4f, 7f)
                lineTo(20f, 7f)
                moveTo(9.5f, 4f)
                lineTo(14.5f, 4f)
                moveTo(6.5f, 7f)
                lineTo(7.4f, 18.6f)
                curveTo(7.5f, 19.4f, 8.2f, 20f, 9f, 20f)
                lineTo(15f, 20f)
                curveTo(15.8f, 20f, 16.5f, 19.4f, 16.6f, 18.6f)
                lineTo(17.5f, 7f)
            }
        }.build()
    }

    val SparkRefresh: ImageVector by lazy {
        ImageVector.Builder(
            name = "NoteSparkRefresh",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                stroke = StrokeBrush,
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(20f, 11f)
                curveTo(19.5f, 7.2f, 16.2f, 4.5f, 12.2f, 4.5f)
                curveTo(9.4f, 4.5f, 7f, 5.9f, 5.5f, 8f)
                moveTo(4f, 13f)
                curveTo(4.5f, 16.8f, 7.8f, 19.5f, 11.8f, 19.5f)
                curveTo(14.6f, 19.5f, 17f, 18.1f, 18.5f, 16f)
                moveTo(19.8f, 6.2f)
                lineTo(20.2f, 11.2f)
                lineTo(15.2f, 10.6f)
                moveTo(4.2f, 17.8f)
                lineTo(3.8f, 12.8f)
                lineTo(8.8f, 13.4f)
            }
        }.build()
    }

    val Clock: ImageVector by lazy {
        ImageVector.Builder(
            name = "NoteClock",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                stroke = StrokeBrush,
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 21f)
                curveTo(16.97f, 21f, 21f, 16.97f, 21f, 12f)
                curveTo(21f, 7.03f, 16.97f, 3f, 12f, 3f)
                curveTo(7.03f, 3f, 3f, 7.03f, 3f, 12f)
                curveTo(3f, 16.97f, 7.03f, 21f, 12f, 21f)
                close()
                moveTo(12f, 7.5f)
                lineTo(12f, 12f)
                lineTo(15f, 13.8f)
            }
        }.build()
    }
}
