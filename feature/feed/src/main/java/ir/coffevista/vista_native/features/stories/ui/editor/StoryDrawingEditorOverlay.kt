package ir.coffevista.vista_native.features.stories.ui.editor

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.coffevista.vista_native.core.designsystem.glass.VistaGlassPillButton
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
                        detectDragGestures(
                            onDragStart = { offset ->
                                activePointsBuffer.clear()
                                activePointsBuffer.add(
                                    (offset.x / widthPx).coerceIn(0f, 1f) to (offset.y / heightPx).coerceIn(0f, 1f),
                                )
                                activePointVersion.intValue++
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                activePointsBuffer.add(
                                    (change.position.x / widthPx).coerceIn(0f, 1f) to
                                        (change.position.y / heightPx).coerceIn(0f, 1f),
                                )
                                activePointVersion.intValue++
                            },
                            onDragEnd = {
                                if (activePointsBuffer.isNotEmpty()) {
                                    strokes = strokes + StoryStroke(
                                        brush = selectedBrush,
                                        argb = selectedColor.toArgb(),
                                        width = selectedWidth,
                                        points = ArrayList(activePointsBuffer),
                                    )
                                    redoStrokes = emptyList()
                                    activePointsBuffer.clear()
                                    activePointVersion.intValue++
                                }
                            },
                            onDragCancel = {
                                activePointsBuffer.clear()
                                activePointVersion.intValue++
                            },
                        )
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

        // Top HUD Bar with Close, Undo, Redo, Eyedropper, Clear, Done
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.6f)),
            ) {
                Icon(Icons.Default.Close, contentDescription = "انصراف", tint = Color.White)
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = {
                        if (strokes.isNotEmpty()) {
                            val removed = strokes.last()
                            strokes = strokes.dropLast(1)
                            redoStrokes = redoStrokes + removed
                        }
                    },
                    enabled = strokes.isNotEmpty(),
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.6f)),
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Undo,
                        contentDescription = "بازگشت",
                        tint = if (strokes.isNotEmpty()) Color.White else Color.Gray,
                    )
                }

                IconButton(
                    onClick = {
                        if (redoStrokes.isNotEmpty()) {
                            val restored = redoStrokes.last()
                            redoStrokes = redoStrokes.dropLast(1)
                            strokes = strokes + restored
                        }
                    },
                    enabled = redoStrokes.isNotEmpty(),
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.6f)),
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Redo,
                        contentDescription = "انجام مجدد",
                        tint = if (redoStrokes.isNotEmpty()) Color.White else Color.Gray,
                    )
                }

                IconButton(
                    onClick = { isEyedropperActive = !isEyedropperActive },
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(if (isEyedropperActive) VistaBrandColors.Coral else Color.Black.copy(alpha = 0.6f)),
                ) {
                    Icon(
                        Icons.Default.Colorize,
                        contentDescription = "قطره‌چکان رنگ",
                        tint = Color.White,
                    )
                }

                IconButton(
                    onClick = {
                        if (strokes.isNotEmpty()) {
                            redoStrokes = strokes.reversed()
                            strokes = emptyList()
                        }
                    },
                    enabled = strokes.isNotEmpty(),
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.6f)),
                ) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "پاک کردن همه",
                        tint = if (strokes.isNotEmpty()) Color.White else Color.Gray,
                    )
                }
            }

            IconButton(
                onClick = { onDone(strokes) },
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(VistaBrandColors.ViuBlueDeep),
            ) {
                Icon(Icons.Default.Check, contentDescription = "تایید نقاشی", tint = Color.White)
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

        // Bottom Glassmorphic Brush Studio Panel
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xE8141418))
                .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(24.dp))
                .padding(vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BrushModePill(
                    label = "قلم",
                    icon = Icons.Default.Edit,
                    selected = selectedBrush == StoryBrush.Pen,
                    onClick = { selectedBrush = StoryBrush.Pen },
                )
                BrushModePill(
                    label = "نئون",
                    icon = Icons.Default.Bolt,
                    selected = selectedBrush == StoryBrush.Neon,
                    onClick = { selectedBrush = StoryBrush.Neon },
                )
                BrushModePill(
                    label = "ماژیک",
                    icon = Icons.Default.Brush,
                    selected = selectedBrush == StoryBrush.Marker,
                    onClick = { selectedBrush = StoryBrush.Marker },
                )
                BrushModePill(
                    label = "پاک‌کن",
                    icon = Icons.Default.AutoFixNormal,
                    selected = selectedBrush == StoryBrush.Eraser,
                    onClick = { selectedBrush = StoryBrush.Eraser },
                )
            }

            if (selectedBrush != StoryBrush.Eraser) {
                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StoryPalette.presets.forEach { color ->
                        val isSelected = selectedColor == color
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(color)
                                .clickable { selectedColor = color }
                                .then(
                                    if (isSelected) {
                                        Modifier.border(2.5.dp, Color.White, CircleShape)
                                    } else Modifier,
                                ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BrushModePill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
) {
    VistaGlassPillButton(
        text = label,
        icon = icon,
        selected = selected,
        accentColor = VistaBrandColors.ViuBlueDeep,
        onClick = onClick,
    )
}
