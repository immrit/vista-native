package ir.coffevista.vista_native.features.chat.presentation.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Forward
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntOffset
import androidx.activity.compose.BackHandler
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import ir.coffevista.vista_native.core.designsystem.component.VistaEmoji
import ir.coffevista.vista_native.core.designsystem.glass.LocalVistaGlassState
import ir.coffevista.vista_native.core.designsystem.glass.VistaGlassState
import ir.coffevista.vista_native.core.designsystem.glass.VistaGlassTokens
import ir.coffevista.vista_native.core.designsystem.glass.vistaGlass
import ir.coffevista.vista_native.core.designsystem.icon.VistaIcons
import ir.coffevista.vista_native.core.designsystem.tokens.VistaBrandColors
import ir.coffevista.vista_native.features.chat.domain.model.Message
import ir.coffevista.vista_native.features.chat.domain.model.AttachmentKind
import androidx.compose.material.icons.filled.BookmarkBorder
import kotlin.math.roundToInt

/**
 * منوی بازشوی کانتکست و واکنش‌ها (Reactions) با طراحی مدرن و زبان فارسی:
 * - پیام در همان موقعیت فیزیکی خود در لیست چت بدون جابجایی باقی می‌ماند
 * - فضای پس‌زمینه با لایه تیره مات می‌شود
 * - نوار واکنش‌ها و کارت گزینه‌ها به موقعیت حباب پیام متصل و مهار می‌شوند
 */
@Composable
internal fun MessageContextMenu(
    message: Message,
    bubbleBounds: Rect? = null,
    capabilities: MessageContextCapabilities = MessageContextCapabilities(),
    onDismiss: () -> Unit,
    onReact: (String) -> Unit,
    onReply: () -> Unit,
    onPinRangeReply: (() -> Unit)? = null,
    onCopy: () -> Unit,
    onForward: () -> Unit,
    onTogglePinned: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onRetry: () -> Unit = {},
    onSelect: () -> Unit = {},
    onInfo: () -> Unit = {},
    onToggleSaveGif: (() -> Unit)? = null,
    isGifSaved: Boolean = false,
    onSaveAttachment: (() -> Unit)? = null,
    glassState: VistaGlassState? = LocalVistaGlassState.current,
) {
    val isDark = isSystemInDarkTheme()
    val quickReactions = remember { listOf("❤️", "👍", "🔥", "👎", "😂", "🎉", "🙏") }
    val policy = remember(message, capabilities) { message.contextActionPolicy(capabilities) }
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val scrimProgress by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(durationMillis = 120),
        label = "contextScrim",
    )
    val menuProgress by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 650f),
        label = "contextMenu",
    )
    val reactionProgress by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.74f, stiffness = 560f),
        label = "contextReactions",
    )
    val menuTransformOrigin = if (message.isMine) {
        TransformOrigin(1f, 0f)
    } else {
        TransformOrigin(0f, 0f)
    }

    val colors = messageContextMenuColors()
    val focusedBubbleCornerRadiusPx = with(density) { 18.dp.toPx() }
    var menuSizePx by remember { mutableStateOf(IntSize.Zero) }
    var reactionsSizePx by remember { mutableStateOf(IntSize.Zero) }
    var overlayBounds by remember { mutableStateOf(Rect.Zero) }

    BackHandler(enabled = true, onBack = onDismiss)

    // محاسبه مختصات حباب در فضای محلی این لایه اورلی
    val overlayAnchor = remember(bubbleBounds, overlayBounds) {
        bubbleBounds?.let { anchor ->
            Rect(
                left = anchor.left - overlayBounds.left,
                top = anchor.top - overlayBounds.top,
                right = anchor.right - overlayBounds.left,
                bottom = anchor.bottom - overlayBounds.top,
            )
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(999f)
                .onGloballyPositioned { overlayBounds = it.boundsInWindow() }
                // رسم پس‌زمینه مات و روزنه حباب پیام در لایه گرافیکی مستقل
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                .drawWithContent {
                    // ۱. ابتدا لایه تیره سراسری (Scrim) کشیده می‌شود
                    drawRect(colors.scrim.copy(alpha = colors.scrim.alpha * scrimProgress))

                    // ۲. سپس روزنه شفاف دقیقاً در محل فیزیکی حباب پیام پانچ می‌شود
                    overlayAnchor?.let { bounds ->
                        drawRoundRect(
                            color = Color.Transparent,
                            topLeft = Offset(bounds.left, bounds.top),
                            size = Size(bounds.width, bounds.height),
                            cornerRadius = CornerRadius(
                                focusedBubbleCornerRadiusPx,
                                focusedBubbleCornerRadiusPx,
                            ),
                            blendMode = BlendMode.Clear,
                        )
                    }

                    // ۳. در نهایت، نوار واکنش‌ها و کارت منوی شیشه‌ای روی لایه کشیده می‌شوند
                    drawContent()
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
        ) {
            val insetPadding = WindowInsets.statusBars
                .union(WindowInsets.navigationBars)
                .union(WindowInsets.ime)
                .asPaddingValues()
            val menuScrollState = rememberScrollState()
            val menuMaxHeight = (
                maxHeight -
                    insetPadding.calculateTopPadding() -
                    insetPadding.calculateBottomPadding() -
                    24.dp -
                    (if (policy.canReact) 52.dp else 0.dp)
                ).coerceAtLeast(48.dp)
            if (overlayAnchor != null) {
                val placement = remember(
                    overlayAnchor,
                    constraints.maxWidth,
                    constraints.maxHeight,
                    policy.visibleActionCount,
                    policy.canReact,
                    message.isMine,
                    menuSizePx,
                    reactionsSizePx,
                    insetPadding,
                    layoutDirection,
                ) {
                    with(density) {
                        calculateMessageContextMenuPlacement(
                            anchor = overlayAnchor,
                            viewport = androidx.compose.ui.unit.IntSize(
                                maxWidth.toPx().roundToInt(),
                                maxHeight.toPx().roundToInt(),
                            ),
                            safeInsets = MessageContextMenuSafeInsets(
                                left = insetPadding.calculateLeftPadding(layoutDirection).toPx(),
                                top = insetPadding.calculateTopPadding().toPx(),
                                right = insetPadding.calculateRightPadding(layoutDirection).toPx(),
                                bottom = insetPadding.calculateBottomPadding().toPx(),
                            ),
                            isMine = message.isMine,
                            menuWidth = 204.dp.toPx(),
                            menuHeight = menuSizePx.height.takeIf { it > 0 }?.toFloat()
                                ?: (policy.visibleActionCount * 42 + 16).dp.toPx(),
                            reactionsWidth = reactionsSizePx.width.takeIf { it > 0 }?.toFloat()
                                ?: 304.dp.toPx(),
                            reactionsHeight = reactionsSizePx.height.takeIf { it > 0 }?.toFloat()
                                ?: 46.dp.toPx(),
                            showReactions = policy.canReact,
                            edgeGap = 12.dp.toPx(),
                            elementGap = 8.dp.toPx(),
                        )
                    }
                }

                    if (policy.canReact) Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = if (glassState != null) Color.Transparent else colors.surface,
                        shadowElevation = if (glassState != null) 0.dp else 8.dp,
                        tonalElevation = if (glassState != null) 0.dp else 4.dp,
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    placement.reactions!!.x.roundToInt(),
                                    placement.reactions.y.roundToInt(),
                                )
                            }
                            .zIndex(1f)
                            .onSizeChanged { reactionsSizePx = it }
                            .graphicsLayer {
                                alpha = reactionProgress
                                scaleX = 0.86f + reactionProgress * 0.14f
                                scaleY = 0.86f + reactionProgress * 0.14f
                                transformOrigin = menuTransformOrigin
                            }
                            .then(
                                if (glassState != null) {
                                    Modifier.vistaGlass(
                                        state = glassState,
                                        shape = RoundedCornerShape(24.dp),
                                        tint = colors.surface,
                                        isDark = isDark,
                                        blurRadius = VistaGlassTokens.PopupBlur,
                                        tintAlphaOverride = if (isDark) 0.86f else 0.90f,
                                        rimWidth = 0.8.dp,
                                        shadowElevation = 10.dp,
                                    )
                                } else {
                                    Modifier
                                },
                            )
                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            quickReactions.forEach { emoji ->
                                val isMyReaction = message.reactions[emoji]
                                    ?.any { it.equals(message.accountId, ignoreCase = true) } == true
                                Box(
                                    modifier = Modifier
                                        .size(35.dp)
                                        .clip(CircleShape)
                                        .then(
                                            if (isMyReaction) {
                                                Modifier
                                                    .background(
                                                        MaterialTheme.colorScheme.primary.copy(
                                                            alpha = if (isDark) 0.30f else 0.18f,
                                                        ),
                                                        CircleShape,
                                                    )
                                                    .border(
                                                        width = 1.dp,
                                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                                                        shape = CircleShape,
                                                    )
                                            } else {
                                                Modifier
                                            },
                                        )
                                        .semantics { contentDescription = "واکنش $emoji" }
                                        .clickable(role = Role.Button) { onReact(emoji) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    VistaEmoji(
                                        emoji = emoji,
                                        size = 23.dp,
                                    )
                                }
                            }
                        }
                    }

                    // ۲. کارت دستورات پیام (Action Menu Card)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (glassState != null) Color.Transparent else colors.surface,
                        shadowElevation = if (glassState != null) 0.dp else 10.dp,
                        tonalElevation = if (glassState != null) 0.dp else 6.dp,
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    placement.menu.x.roundToInt(),
                                    placement.menu.y.roundToInt(),
                                )
                            }
                            .zIndex(0f)
                            .width(204.dp)
                            .onSizeChanged { menuSizePx = it }
                            .graphicsLayer {
                                alpha = menuProgress
                                scaleX = 0.92f + menuProgress * 0.08f
                                scaleY = 0.92f + menuProgress * 0.08f
                                transformOrigin = menuTransformOrigin
                            }
                            .then(
                                if (glassState != null) {
                                    Modifier.vistaGlass(
                                        state = glassState,
                                        shape = RoundedCornerShape(16.dp),
                                        tint = colors.surface,
                                        isDark = isDark,
                                        blurRadius = VistaGlassTokens.PopupBlur,
                                        tintAlphaOverride = if (isDark) 0.88f else 0.91f,
                                        rimWidth = 0.8.dp,
                                        enableRefraction = false,
                                        shadowElevation = 12.dp,
                                    )
                                } else {
                                    Modifier
                                },
                            )
                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            MessageContextMenuActions(
                                message = message,
                                policy = policy,
                                modifier = Modifier
                                    .heightIn(max = menuMaxHeight)
                                    .verticalScroll(menuScrollState),
                                iconPrimaryColor = colors.icon,
                                textPrimaryColor = colors.text,
                                dividerColor = colors.divider,
                                deleteColor = colors.delete,
                                onReply = onReply,
                                onPinRangeReply = onPinRangeReply,
                                onCopy = onCopy,
                                onForward = onForward,
                                onSelect = onSelect,
                                onInfo = onInfo,
                                onTogglePinned = onTogglePinned,
                                onEdit = onEdit,
                                onDelete = onDelete,
                                onRetry = onRetry,
                                onToggleSaveGif = onToggleSaveGif,
                                isGifSaved = isGifSaved,
                                onSaveAttachment = onSaveAttachment,
                            )
                        }
                    }
                } else {
                    // Fallback اگر موقعیت در دسترس نبود
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.surface,
                            shadowElevation = 10.dp,
                            modifier = Modifier
                                .width(195.dp)
                                .graphicsLayer {
                                    alpha = menuProgress
                                    scaleX = 0.92f + menuProgress * 0.08f
                                    scaleY = 0.92f + menuProgress * 0.08f
                                    transformOrigin = TransformOrigin.Center
                                }
                                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
                        ) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                MessageContextMenuActions(
                                    message = message,
                                    policy = policy,
                                    modifier = Modifier
                                        .heightIn(max = menuMaxHeight)
                                        .verticalScroll(menuScrollState),
                                    iconPrimaryColor = colors.icon,
                                    textPrimaryColor = colors.text,
                                    dividerColor = colors.divider,
                                    deleteColor = colors.delete,
                                    onReply = onReply,
                                    onPinRangeReply = onPinRangeReply,
                                    onCopy = onCopy,
                                    onForward = onForward,
                                    onSelect = onSelect,
                                    onInfo = onInfo,
                                    onTogglePinned = onTogglePinned,
                                    onEdit = onEdit,
                                    onDelete = onDelete,
                                    onRetry = onRetry,
                                    onToggleSaveGif = onToggleSaveGif,
                                    isGifSaved = isGifSaved,
                                    onSaveAttachment = onSaveAttachment,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

private data class MessageContextMenuColors(
    val surface: Color,
    val text: Color,
    val icon: Color,
    val divider: Color,
    val delete: Color,
    val scrim: Color,
)

@Composable
private fun messageContextMenuColors(): MessageContextMenuColors {
    val isDark = isSystemInDarkTheme()
    val scheme = MaterialTheme.colorScheme
    return MessageContextMenuColors(
        surface = if (isDark) Color(0xFF1E2631) else Color(0xFFFDFEFF),
        text = if (isDark) Color(0xFFF3F4F6) else Color(0xFF111215),
        icon = if (isDark) Color.White.copy(alpha = 0.78f) else Color(0xFF334155),
        divider = if (isDark) Color.White.copy(alpha = 0.10f) else Color(0xFFCBD5E1).copy(alpha = 0.65f),
        delete = scheme.error,
        scrim = Color.Black.copy(alpha = if (isDark) 0.44f else 0.28f),
    )
}

@Composable
private fun MessageContextMenuActions(
    message: Message,
    policy: MessageContextActionPolicy,
    modifier: Modifier = Modifier,
    iconPrimaryColor: Color,
    textPrimaryColor: Color,
    dividerColor: Color,
    deleteColor: Color,
    onReply: () -> Unit,
    onPinRangeReply: (() -> Unit)? = null,
    onCopy: () -> Unit,
    onForward: () -> Unit,
    onSelect: () -> Unit,
    onInfo: () -> Unit,
    onTogglePinned: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onRetry: () -> Unit = {},
    onToggleSaveGif: (() -> Unit)? = null,
    isGifSaved: Boolean = false,
    onSaveAttachment: (() -> Unit)? = null,
) {
    Column(modifier = modifier.padding(vertical = 5.dp)) {
        if (policy.canRetry) {
            MessageContextMenuItem(
                icon = Icons.Default.Refresh,
                label = "تلاش مجدد",
                iconColor = MaterialTheme.colorScheme.primary,
                textColor = MaterialTheme.colorScheme.primary,
                onClick = onRetry,
            )
        }
        if (policy.canReply) {
            MessageContextMenuItem(
                icon = Icons.AutoMirrored.Filled.Reply,
                label = "پاسخ",
                iconColor = iconPrimaryColor,
                textColor = textPrimaryColor,
                onClick = onReply,
            )
            if (onPinRangeReply != null &&
                (message.attachment?.kind == AttachmentKind.VOICE || message.attachment?.kind == AttachmentKind.AUDIO)
            ) {
                MessageContextMenuItem(
                    icon = VistaIcons.VoicePinReply,
                    label = "ریپلای روی ثانیه دقیق",
                    iconColor = VistaBrandColors.ViuBlue,
                    textColor = textPrimaryColor,
                    onClick = onPinRangeReply,
                )
            }
        }
        if (policy.canCopy) {
            MessageContextMenuItem(
                icon = Icons.Default.ContentCopy,
                label = "کپی متن",
                iconColor = iconPrimaryColor,
                textColor = textPrimaryColor,
                onClick = onCopy,
            )
        }
        if (policy.canSaveToDevice && onSaveAttachment != null) {
            val saveLabel = when (message.attachment?.kind) {
                AttachmentKind.IMAGE, AttachmentKind.VIDEO, AttachmentKind.GIF -> "ذخیره در گالری"
                AttachmentKind.AUDIO -> "ذخیره موسیقی"
                AttachmentKind.VOICE -> "ذخیره صدا"
                else -> "ذخیره فایل"
            }
            MessageContextMenuItem(
                icon = Icons.Default.Download,
                label = saveLabel,
                iconColor = iconPrimaryColor,
                textColor = textPrimaryColor,
                onClick = onSaveAttachment,
            )
        }
        if (message.attachment?.kind == AttachmentKind.GIF && onToggleSaveGif != null) {
            MessageContextMenuItem(
                icon = Icons.Default.BookmarkBorder,
                label = if (isGifSaved) "حذف از گیف‌های من" else "ذخیره در گیف‌ها",
                iconColor = iconPrimaryColor,
                textColor = textPrimaryColor,
                onClick = onToggleSaveGif,
            )
        }
        if (policy.canForward) {
            MessageContextMenuItem(
                icon = Icons.AutoMirrored.Filled.Forward,
                label = "هدایت پیام",
                iconColor = iconPrimaryColor,
                textColor = textPrimaryColor,
                onClick = onForward,
            )
        }
        if (policy.canTogglePinned) {
            MessageContextMenuItem(
                icon = Icons.Default.PushPin,
                label = if (message.isPinned) "برداشتن سنجاق" else "سنجاق کردن",
                iconColor = iconPrimaryColor,
                textColor = textPrimaryColor,
                onClick = onTogglePinned,
            )
        }
        if (policy.canEdit) {
            MessageContextMenuItem(
                icon = Icons.Default.Edit,
                label = "ویرایش",
                iconColor = iconPrimaryColor,
                textColor = textPrimaryColor,
                onClick = onEdit,
            )
        }
        if (policy.canSelect) {
            MessageContextMenuItem(
                icon = Icons.Default.CheckCircleOutline,
                label = "انتخاب پیام",
                iconColor = iconPrimaryColor,
                textColor = textPrimaryColor,
                onClick = onSelect,
            )
        }
        if (policy.canViewInfo) {
            MessageContextMenuItem(
                icon = Icons.Default.Info,
                label = "جزئیات پیام",
                iconColor = iconPrimaryColor,
                textColor = textPrimaryColor,
                onClick = onInfo,
            )
        }
        if (policy.canDelete && policy.visibleActionCount > 1) {
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 4.dp, horizontal = 14.dp),
                thickness = 0.5.dp,
                color = dividerColor,
            )
        }
        if (policy.canDelete) {
            MessageContextMenuItem(
                icon = Icons.Default.Delete,
                label = "حذف پیام",
                iconColor = deleteColor,
                textColor = deleteColor,
                onClick = onDelete,
                isDestructive = true,
            )
        }
    }
}

@Composable
private fun MessageContextMenuItem(
    icon: ImageVector,
    label: String,
    iconColor: Color,
    textColor: Color,
    onClick: () -> Unit,
    isDestructive: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = label }
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconColor,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = label,
            color = textColor,
            fontSize = 14.sp,
            fontWeight = if (isDestructive) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
        )
    }
}
