package ir.coffevista.vista_native.core.designsystem.glass

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import ir.coffevista.vista_native.core.designsystem.theme.VistaFontFamily

private val GlassSheetScrimStatic = Color(0x7A06070C)
private val GlassSheetScrimLive = Color(0xB8090B12)
private val GlassSheetSurfaceStatic = Brush.verticalGradient(
    colors = listOf(Color(0xE8161924), Color(0xF50E1018)),
)
private val GlassSheetSurfaceLive = Brush.verticalGradient(
    colors = listOf(Color(0xF0141722), Color(0xFA0D0F16)),
)
private val GlassSpecularRim = Brush.verticalGradient(
    colors = listOf(
        Color.White.copy(alpha = 0.24f),
        Color.White.copy(alpha = 0.08f),
        Color.White.copy(alpha = 0.04f),
    ),
)

/**
 * Dialog-backed Liquid Glass bottom sheet.
 *
 * Wraps [Dialog] with [DialogProperties.usePlatformDefaultWidth] = false so
 * [VistaWindowBlurEffect] resolves `DialogWindowProvider` reliably on API 31+.
 * When [isLiveMediaBackdrop] is true (live camera preview or playing video),
 * window blur is bypassed in favor of a calibrated translucent dark scrim and
 * specular crescent rim so SurfaceFlinger never blurs live frames.
 */
@Composable
fun VistaGlassSheet(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    isLiveMediaBackdrop: Boolean = false,
    showHandle: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        if (!isLiveMediaBackdrop) {
            VistaWindowBlurEffect(
                blurBehindRadius = 18.dp,
                backgroundBlurRadius = 26.dp,
            )
        }
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(if (isLiveMediaBackdrop) GlassSheetScrimLive else GlassSheetScrimStatic)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
            contentAlignment = Alignment.BottomCenter,
        ) {
            val usableMaxHeight = maxHeight
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .imePadding(),
                contentAlignment = Alignment.BottomCenter,
            ) {
                Column(
                    modifier = modifier
                        .fillMaxWidth()
                        .heightIn(max = usableMaxHeight * 0.88f)
                        .clip(sheetShape)
                        .background(if (isLiveMediaBackdrop) GlassSheetSurfaceLive else GlassSheetSurfaceStatic, sheetShape)
                        .border(width = 0.9.dp, brush = GlassSpecularRim, shape = sheetShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        )
                        .navigationBarsPadding()
                        .padding(bottom = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (showHandle) {
                        Spacer(Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .size(width = 38.dp, height = 4.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.28f)),
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                    content()
                }
            }
        }
    }
}

/**
 * Dialog-backed centered Liquid Glass modal card.
 *
 * Applies [VistaWindowBlurEffect] only when [isLiveMediaBackdrop] is false.
 */
@Composable
fun VistaGlassDialog(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    isLiveMediaBackdrop: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val cardShape = RoundedCornerShape(26.dp)
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        if (!isLiveMediaBackdrop) {
            VistaWindowBlurEffect(
                blurBehindRadius = 18.dp,
                backgroundBlurRadius = 26.dp,
            )
        }
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(if (isLiveMediaBackdrop) GlassSheetScrimLive else GlassSheetScrimStatic)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                )
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            val maxDialogHeight = maxHeight * 0.92f
            Column(
                modifier = modifier
                    .fillMaxWidth()
                    .heightIn(max = maxDialogHeight)
                    .clip(cardShape)
                    .background(if (isLiveMediaBackdrop) GlassSheetSurfaceLive else GlassSheetSurfaceStatic, cardShape)
                    .border(width = 1.dp, brush = GlassSpecularRim, shape = cardShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .padding(20.dp),
                content = content,
            )
        }
    }
}

/**
 * Custom capsule glass button replacing raw Material3 `FilterChip` and `Button`.
 */
@Composable
fun VistaGlassPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true,
    accentColor: Color = Color.White,
    icon: ImageVector? = null,
    fillMaxWidth: Boolean = false,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.95f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "glass_pill_scale",
    )
    val bgColor by animateColorAsState(
        targetValue = when {
            !enabled -> Color(0x52141720)
            selected -> accentColor.copy(alpha = if (accentColor.luminance() > 0.55f) 0.96f else 0.90f)
            else -> Color(0xB8141720)
        },
        animationSpec = tween(140),
        label = "glass_pill_bg",
    )
    val contentColor = when {
        !enabled -> Color.White.copy(alpha = 0.36f)
        selected && accentColor.luminance() > 0.55f -> Color(0xFF0E1016)
        else -> Color.White
    }
    val borderBrush = Brush.verticalGradient(
        colors = if (selected && enabled) {
            listOf(Color.White.copy(alpha = 0.42f), accentColor.copy(alpha = 0.25f))
        } else {
            listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.05f))
        },
    )
    val shape = RoundedCornerShape(50)

    Row(
        modifier = modifier
            .then(if (fillMaxWidth) Modifier.fillMaxWidth() else Modifier)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(bgColor, shape)
            .border(width = 0.75.dp, brush = borderBrush, shape = shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick,
            )
            .padding(horizontal = 13.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(15.dp),
            )
            Spacer(Modifier.width(5.dp))
        }
        BasicText(
            text = text,
            style = TextStyle(
                fontFamily = VistaFontFamily,
                fontSize = 12.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                color = contentColor,
                textDirection = TextDirection.Content,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Custom frosted glass text field replacing raw Material3 `OutlinedTextField`.
 */
@Composable
fun VistaGlassTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    accentColor: Color = Color.White,
) {
    var isFocused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(16.dp)
    val borderColor by animateColorAsState(
        targetValue = if (isFocused) accentColor.copy(alpha = 0.82f) else Color.White.copy(alpha = 0.14f),
        animationSpec = tween(140),
        label = "glass_field_border",
    )
    val bgColor by animateColorAsState(
        targetValue = if (isFocused) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.06f),
        animationSpec = tween(140),
        label = "glass_field_bg",
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bgColor, shape)
            .border(width = 1.dp, color = borderColor, shape = shape)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (leadingIcon != null) {
            leadingIcon()
        }
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (value.isEmpty()) {
                BasicText(
                    text = placeholder,
                    style = TextStyle(
                        fontFamily = VistaFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Normal,
                        color = Color.White.copy(alpha = 0.46f),
                        textDirection = TextDirection.Content,
                    ),
                    maxLines = if (singleLine) 1 else 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = singleLine,
                textStyle = TextStyle(
                    fontFamily = VistaFontFamily,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White,
                    textDirection = TextDirection.Content,
                ),
                cursorBrush = SolidColor(accentColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { isFocused = it.isFocused },
            )
        }
        if (trailingIcon != null) {
            trailingIcon()
        }
    }
}
