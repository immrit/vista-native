package ir.coffevista.vista_native.features.stories.ui.editor

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoFixNormal
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Colorize
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.coffevista.vista_native.core.designsystem.tokens.VistaBrandColors
import ir.coffevista.vista_native.features.stories.ui.canvas.StoryStage
import ir.coffevista.vista_native.features.stories.ui.components.StoryWedgeSlider
import ir.coffevista.vista_native.features.stories.ui.render.LocalStoryDominantColors
import ir.coffevista.vista_native.features.stories.ui.render.RdpStrokeSimplifier
import ir.coffevista.vista_native.features.stories.ui.render.StoryBrush
import ir.coffevista.vista_native.features.stories.ui.render.StoryDrawingLayer
import ir.coffevista.vista_native.features.stories.ui.render.StoryPalette
import ir.coffevista.vista_native.features.stories.ui.render.StoryStroke
import kotlin.math.roundToInt

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun StoryDrawingEditorOverlay(
    initialStrokes: List<StoryStroke>,
    onDone: (List<StoryStroke>) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    referenceBitmap: Bitmap? = null,
) {
    var strokes by remember { mutableStateOf(initialStrokes) }
    var redoStrokes by remember { mutableStateOf(listOf<StoryStroke>()) }
    // Append-only scratch buffer + version counter read ONLY inside Canvas DrawScope to avoid
    // O(N^2) list copying and full overlay recomposition on every finger move.
    val activePointsBuffer = remember { ArrayList<Pair<Float, Float>>(256) }
    val activePointVersion = remember { mutableIntStateOf(0) }
    var selectedBrush by remember { mutableStateOf(StoryBrush.Pen) }
    var selectedColor by remember { mutableStateOf(Color.White) }
    var selectedWidth by remember { mutableFloatStateOf(8f) }

    val strokeBytes by remember {
        derivedStateOf { RdpStrokeSimplifier.estimateDrawingPayloadBytes(strokes) }
    }
    val nearPayloadCap = strokeBytes >= RdpStrokeSimplifier.SOFT_WARNING_BYTES
    val overPayloadCap = strokeBytes > RdpStrokeSimplifier.MAX_PAYLOAD_BYTES

    var isEyedropperActive by remember { mutableStateOf(false) }
    var eyedropperNormPos by remember { mutableStateOf(Offset(0.5f, 0.5f)) }
    val dominantColors = LocalStoryDominantColors.current

    BackHandler {
        if (isEyedropperActive) {
            isEyedropperActive = false
        } else {
            onDone(strokes)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.18f)),
    ) {
        val activeStrokeSpec = remember(selectedBrush, selectedColor, selectedWidth) {
            StoryStroke(
                brush = selectedBrush,
                argb = selectedColor.toArgb(),
                width = selectedWidth,
                points = emptyList(),
            )
        }

        // Exact 9:16 LTR stage so live strokes match canvas & 1080x1920 export 1:1
        StoryStage(modifier = Modifier.fillMaxSize()) { stage ->
            val widthPx = stage.width.coerceAtLeast(1f)
            val heightPx = stage.height.coerceAtLeast(1f)

            StoryDrawingLayer(
                strokes = strokes,
                activeStroke = activeStrokeSpec,
                activePointsProvider = { activePointsBuffer },
                activeVersionProvider = { activePointVersion.intValue },
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(selectedBrush, selectedColor, selectedWidth, isEyedropperActive, widthPx, heightPx) {
                        if (isEyedropperActive) return@pointerInput
                        val minStepPx = 2.0f
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            activePointsBuffer.clear()
                            var lastPx = down.position
                            activePointsBuffer.add(
                                (lastPx.x / widthPx).coerceIn(0f, 1f) to
                                    (lastPx.y / heightPx).coerceIn(0f, 1f),
                            )
                            activePointVersion.intValue++
                            var completedCleanly = false
                            try {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    var addedAny = false
                                    change.historical.forEach { hist ->
                                        val hp = hist.position
                                        if ((hp - lastPx).getDistance() >= minStepPx) {
                                            activePointsBuffer.add(
                                                (hp.x / widthPx).coerceIn(0f, 1f) to
                                                    (hp.y / heightPx).coerceIn(0f, 1f),
                                            )
                                            lastPx = hp
                                            addedAny = true
                                        }
                                    }
                                    val curPos = change.position
                                    val minDist = if (!change.pressed) 0.5f else minStepPx
                                    if ((curPos - lastPx).getDistance() >= minDist) {
                                        activePointsBuffer.add(
                                            (curPos.x / widthPx).coerceIn(0f, 1f) to
                                                (curPos.y / heightPx).coerceIn(0f, 1f),
                                        )
                                        lastPx = curPos
                                        addedAny = true
                                    }
                                    if (addedAny) {
                                        activePointVersion.intValue++
                                    }
                                    if (change.pressed) {
                                        change.consume()
                                    } else {
                                        change.consume()
                                        completedCleanly = true
                                        break
                                    }
                                }
                                if (completedCleanly && activePointsBuffer.isNotEmpty()) {
                                    strokes = strokes + StoryStroke(
                                        brush = selectedBrush,
                                        argb = selectedColor.toArgb(),
                                        width = selectedWidth,
                                        points = ArrayList(activePointsBuffer),
                                    )
                                    redoStrokes = emptyList()
                                }
                            } finally {
                                activePointsBuffer.clear()
                                activePointVersion.intValue++
                            }
                        }
                    },
            )

            // Live Eyedropper Loupe in Drawing Mode (inside LTR stage coordinates)
            if (isEyedropperActive) {
                val density = LocalDensity.current
                val loupeRadiusPx = with(density) { 38.dp.toPx() }
                val currentSampledColor = remember(eyedropperNormPos, referenceBitmap, dominantColors) {
                    sampleColorAtNormalizedPoint(
                        normX = eyedropperNormPos.x,
                        normY = eyedropperNormPos.y,
                        bitmap = referenceBitmap,
                        dominantTop = dominantColors.topColor,
                        dominantBottom = dominantColors.bottomColor,
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(referenceBitmap, dominantColors, widthPx, heightPx) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    eyedropperNormPos = Offset(
                                        (offset.x / widthPx).coerceIn(0.05f, 0.95f),
                                        (offset.y / heightPx).coerceIn(0.08f, 0.88f),
                                    )
                                    selectedColor = sampleColorAtNormalizedPoint(
                                        eyedropperNormPos.x,
                                        eyedropperNormPos.y,
                                        referenceBitmap,
                                        dominantColors.topColor,
                                        dominantColors.bottomColor,
                                    )
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    eyedropperNormPos = Offset(
                                        (change.position.x / widthPx).coerceIn(0.05f, 0.95f),
                                        (change.position.y / heightPx).coerceIn(0.08f, 0.88f),
                                    )
                                    selectedColor = sampleColorAtNormalizedPoint(
                                        eyedropperNormPos.x,
                                        eyedropperNormPos.y,
                                        referenceBitmap,
                                        dominantColors.topColor,
                                        dominantColors.bottomColor,
                                    )
                                },
                                onDragEnd = { isEyedropperActive = false },
                            )
                        },
                ) {
                    val loupeCenterX = (eyedropperNormPos.x * widthPx).roundToInt()
                    val loupeCenterY = ((eyedropperNormPos.y * heightPx) - loupeRadiusPx * 1.4f).roundToInt()
                    Canvas(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    x = loupeCenterX - loupeRadiusPx.roundToInt(),
                                    y = loupeCenterY - loupeRadiusPx.roundToInt(),
                                )
                            }
                            .size(76.dp),
                    ) {
                        val c = Offset(size.width * 0.5f, size.height * 0.5f)
                        val r = size.minDimension * 0.46f
                        drawCircle(color = currentSampledColor, radius = r, center = c)
                        drawCircle(color = Color.White, radius = r, center = c, style = Stroke(width = 4.dp.toPx()))
                        drawCircle(color = Color.Black.copy(alpha = 0.45f), radius = r + 2.dp.toPx(), center = c, style = Stroke(width = 1.5.dp.toPx()))
                    }
                }
            }
        }

        // Top HUD Bar with sleek frosted-glass circles and crisp white Done circle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            EditorGlassCircleButton(
                icon = Icons.Default.Close,
                contentDescription = "انصراف",
                onClick = onDismiss,
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                EditorGlassCircleSlot(
                    enabled = strokes.isNotEmpty(),
                    onClick = {
                        if (strokes.isNotEmpty()) {
                            val removed = strokes.last()
                            strokes = strokes.dropLast(1)
                            redoStrokes = redoStrokes + removed
                        }
                    },
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Undo,
                        contentDescription = "بازگشت",
                        tint = Color.White,
                        modifier = Modifier.size(19.dp),
                    )
                }

                EditorGlassCircleSlot(
                    enabled = redoStrokes.isNotEmpty(),
                    onClick = {
                        if (redoStrokes.isNotEmpty()) {
                            val restored = redoStrokes.last()
                            redoStrokes = redoStrokes.dropLast(1)
                            strokes = strokes + restored
                        }
                    },
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Redo,
                        contentDescription = "انجام مجدد",
                        tint = Color.White,
                        modifier = Modifier.size(19.dp),
                    )
                }

                EditorGlassCircleButton(
                    icon = Icons.Default.Colorize,
                    contentDescription = "قطره‌چکان رنگ",
                    active = isEyedropperActive,
                    onClick = { isEyedropperActive = !isEyedropperActive },
                )

                EditorGlassCircleSlot(
                    enabled = strokes.isNotEmpty(),
                    onClick = {
                        if (strokes.isNotEmpty()) {
                            redoStrokes = strokes.reversed()
                            strokes = emptyList()
                        }
                    },
                ) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "پاک کردن همه",
                        tint = Color.White,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }

            EditorGlassCircleSlot(
                onClick = { onDone(strokes) },
                containerColor = Color.White,
            ) {
                Icon(
                    Icons.Default.Check,
                    contentDescription = "تایید نقاشی",
                    tint = Color(0xFF0E1016),
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        // Leading-edge vertical tapered wedge slider for brush stroke width
        StoryWedgeSlider(
            value = selectedWidth,
            valueRange = 2f..32f,
            onValueChange = { selectedWidth = it },
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 10.dp),
        )

        // Soft / Hard payload budget warning pill (32 KB video JSON cap)
        if (nearPayloadCap) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 60.dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (overPayloadCap) VistaBrandColors.Coral.copy(alpha = 0.92f)
                        else Color(0xD91A1D28),
                    )
                    .border(
                        width = 0.9.dp,
                        color = if (overPayloadCap) Color.White.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(50),
                    )
                    .padding(horizontal = 14.dp, vertical = 6.dp),
            ) {
                Text(
                    text = if (overPayloadCap) {
                        "حجم نقاشی از سقف ۳۲ کیلوبایت بیشتر شد"
                    } else {
                        "حجم نقاشی به سقف مجاز نزدیک است"
                    },
                    color = Color.White,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        // Airy two-tier floating brush studio dock (no bulky bordered card box)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AnimatedVisibility(
                visible = selectedBrush != StoryBrush.Eraser,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StoryPalette.presets.forEach { color ->
                        val isSelected = selectedColor == color
                        val swatchScale by animateFloatAsState(
                            targetValue = if (isSelected) 1.18f else 1f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioLowBouncy,
                                stiffness = Spring.StiffnessMedium,
                            ),
                            label = "brush_swatch_scale",
                        )
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .graphicsLayer {
                                    scaleX = swatchScale
                                    scaleY = swatchScale
                                }
                                .clip(CircleShape)
                                .background(color, CircleShape)
                                .border(
                                    width = if (isSelected) 2.2.dp else 1.dp,
                                    color = if (isSelected) Color.White else Color.White.copy(alpha = 0.28f),
                                    shape = CircleShape,
                                )
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { selectedColor = color },
                                ),
                        )
                    }
                }
            }

            DrawingSegmentedBrushDock(
                selectedBrush = selectedBrush,
                onSelectBrush = { selectedBrush = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
            )
        }
    }
}

private data class BrushDockOption(
    val brush: StoryBrush,
    val label: String,
    val icon: ImageVector,
)

private val BrushDockOptions = listOf(
    BrushDockOption(StoryBrush.Pen, "قلم", Icons.Default.Edit),
    BrushDockOption(StoryBrush.Neon, "نئون", Icons.Default.Bolt),
    BrushDockOption(StoryBrush.Marker, "ماژیک", Icons.Default.Brush),
    BrushDockOption(StoryBrush.Eraser, "پاک‌کن", Icons.Default.AutoFixNormal),
)

@Composable
private fun DrawingSegmentedBrushDock(
    selectedBrush: StoryBrush,
    onSelectBrush: (StoryBrush) -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectedIndex = BrushDockOptions.indexOfFirst { it.brush == selectedBrush }.coerceAtLeast(0)
    val animatedIndex by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "brush_dock_index",
    )
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val dockShape = RoundedCornerShape(50)

    BoxWithConstraints(
        modifier = modifier
            .height(44.dp)
            .clip(dockShape)
            .background(Color(0xCC11131B), dockShape)
            .border(
                width = 0.75.dp,
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.24f), Color.White.copy(alpha = 0.06f)),
                ),
                shape = dockShape,
            )
            .padding(4.dp),
    ) {
        val segmentWidth = maxWidth / BrushDockOptions.size
        val segmentWidthPx = with(LocalDensity.current) { segmentWidth.toPx() }
        val rtlSign = if (isRtl) -1f else 1f

        // Sliding active indicator rendered strictly in graphicsLayer phase (RTL-aware)
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .width(segmentWidth)
                .fillMaxHeight()
                .graphicsLayer {
                    translationX = animatedIndex * segmentWidthPx * rtlSign
                }
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.94f), RoundedCornerShape(50)),
        )

        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BrushDockOptions.forEach { option ->
                val isSelected = option.brush == selectedBrush
                val tint = if (isSelected) Color(0xFF0E1016) else Color.White.copy(alpha = 0.78f)
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onSelectBrush(option.brush) },
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = option.icon,
                        contentDescription = option.label,
                        tint = tint,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = option.label,
                        color = tint,
                        fontSize = 11.5.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
