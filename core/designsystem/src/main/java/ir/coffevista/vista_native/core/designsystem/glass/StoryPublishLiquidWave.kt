package ir.coffevista.vista_native.core.designsystem.glass

import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import android.provider.Settings
import android.view.HapticFeedbackConstants
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import ir.coffevista.vista_native.core.designsystem.tokens.VistaBrandColors
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import java.util.UUID
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin

enum class StoryWavePhase {
    /** Fired right as the user hits Publish and returns to the Feed. */
    LAUNCHED,

    /** Fired when the background upload finishes publishing successfully. */
    COMPLETED,
}

@Stable
data class StoryPublishWaveEvent(
    val id: String = UUID.randomUUID().toString(),
    val phase: StoryWavePhase,
    val accentColor: Color = VistaBrandColors.ViuBlue,
    val rimColor: Color = VistaBrandColors.Coral,
    val originNormalized: Offset = Offset(0.5f, 0.08f),
)

/**
 * Process-wide event hub connecting Story publishing (feature:feed) with the
 * full-screen root overlay hosted inside VistaShell (feature:shell) so the
 * AirDrop-style liquid glass wave survives navigation popBackStack().
 */
object StoryPublishWaveController {
    private val _events = MutableSharedFlow<StoryPublishWaveEvent>(
        replay = 0,
        extraBufferCapacity = 4,
    )
    val events: SharedFlow<StoryPublishWaveEvent> = _events.asSharedFlow()

    fun emit(event: StoryPublishWaveEvent) {
        _events.tryEmit(event)
    }

    fun emitLaunched(
        accentColor: Color = VistaBrandColors.ViuBlue,
        rimColor: Color = VistaBrandColors.Coral,
        originNormalized: Offset = Offset(0.5f, 0.08f),
    ) {
        emit(
            StoryPublishWaveEvent(
                phase = StoryWavePhase.LAUNCHED,
                accentColor = accentColor,
                rimColor = rimColor,
                originNormalized = originNormalized,
            ),
        )
    }

    fun emitCompleted(
        accentColor: Color = VistaBrandColors.ViuBlue,
        rimColor: Color = VistaBrandColors.Coral,
        originNormalized: Offset = Offset(0.5f, 0.12f),
    ) {
        emit(
            StoryPublishWaveEvent(
                phase = StoryWavePhase.COMPLETED,
                accentColor = accentColor,
                rimColor = rimColor,
                originNormalized = originNormalized,
            ),
        )
    }
}

/**
 * Root-level Apple AirDrop / NameDrop-inspired full-screen liquid glass ripple host.
 *
 * - On Android 13+ (API 33+): Applies a live AGSL Snell-refraction shockwave RenderEffect
 *   with subtle chromatic dispersion, Gaussian meniscus band, specular rim highlight, and
 *   IGN anti-banding directly over the real screen content (NavHost + bottom island).
 * - On Android < 13: Renders a crisp, zero-jank Canvas radial glass wave + subtle scale
 *   pulse using BlendMode.Screen.
 * - Cleans up `renderEffect = null` as soon as the wave exits so zero permanent GPU overhead
 *   remains on the screen.
 * - Respects system `ANIMATOR_DURATION_SCALE == 0` (reduced motion).
 * - Never intercepts touch events so scrolling and taps stay immediately responsive.
 */
@Composable
fun StoryPublishLiquidWaveHost(
    modifier: Modifier = Modifier,
    suppressCompletedWave: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current

    var activeEvent by remember { mutableStateOf<StoryPublishWaveEvent?>(null) }
    val progress = remember { Animatable(0f) }
    var currentProgress by remember { mutableFloatStateOf(0f) }

    val agslShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            createAirDropWaveShaderOrNull()
        } else {
            null
        }
    }

    val latestSuppressCompleted by rememberUpdatedState(suppressCompletedWave)

    LaunchedEffect(Unit) {
        StoryPublishWaveController.events.collect { event ->
            if (event.phase == StoryWavePhase.COMPLETED && latestSuppressCompleted) {
                return@collect
            }
            val animatorScale = runCatching {
                Settings.Global.getFloat(
                    context.contentResolver,
                    Settings.Global.ANIMATOR_DURATION_SCALE,
                    1f,
                )
            }.getOrDefault(1f)

            val hapticConstant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                HapticFeedbackConstants.CONFIRM
            } else {
                HapticFeedbackConstants.VIRTUAL_KEY
            }
            runCatching { view.performHapticFeedback(hapticConstant) }

            if (animatorScale <= 0f) {
                return@collect
            }

            activeEvent = event
            currentProgress = 0f
            try {
                progress.snapTo(0f)
                val durationMs = if (event.phase == StoryWavePhase.COMPLETED) 1080 else 860
                progress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = durationMs, easing = FastOutSlowInEasing),
                ) {
                    currentProgress = value
                }
            } finally {
                currentProgress = 0f
                activeEvent = null
            }
        }
    }

    val event = activeEvent
    val waveActive = event != null && currentProgress > 0.001f && currentProgress < 0.999f

    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    if (!waveActive || event == null) {
                        scaleX = 1f
                        scaleY = 1f
                        renderEffect = null
                        return@graphicsLayer
                    }
                    val p = currentProgress.coerceIn(0f, 1f)
                    val w = size.width.coerceAtLeast(1f)
                    val h = size.height.coerceAtLeast(1f)

                    // Subtle AirDrop screen-breathe impulse (1.0 -> 1.018 -> 1.0)
                    val breathe = sin(p * Math.PI.toFloat()).coerceAtLeast(0f)
                    val peakScale = if (event.phase == StoryWavePhase.COMPLETED) 0.018f else 0.012f
                    val s = 1f + peakScale * breathe.pow(1.4f)
                    scaleX = s
                    scaleY = s

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && agslShader != null) {
                        val originX = event.originNormalized.x.coerceIn(0f, 1f) * w
                        val originY = event.originNormalized.y.coerceIn(0f, 1f) * h
                        val maxRadius = hypot(
                            maxOf(originX, w - originX),
                            maxOf(originY, h - originY),
                        ) + 220f
                        val radius = maxRadius * p
                        val waveWidth = (150f + 130f * breathe).coerceAtLeast(60f)
                        val strengthEnvelope = (sin(p * Math.PI.toFloat())).pow(0.75f) *
                            if (event.phase == StoryWavePhase.COMPLETED) 1f else 0.78f

                        renderEffect = runCatching {
                            agslShader.setFloatUniform("resolution", w, h)
                            agslShader.setFloatUniform("origin", originX, originY)
                            agslShader.setFloatUniform("radius", radius)
                            agslShader.setFloatUniform("waveWidth", waveWidth)
                            agslShader.setFloatUniform("strength", strengthEnvelope)
                            agslShader.setFloatUniform(
                                "tintColor",
                                event.accentColor.red,
                                event.accentColor.green,
                                event.accentColor.blue,
                            )
                            agslShader.setFloatUniform(
                                "rimAccent",
                                event.rimColor.red,
                                event.rimColor.green,
                                event.rimColor.blue,
                            )
                            AndroidRenderEffect.createRuntimeShaderEffect(agslShader, "content")
                                .asComposeRenderEffect()
                        }.getOrNull()
                    } else {
                        renderEffect = null
                    }
                },
            content = content,
        )

        // Luminous glass sheen overlay (subtle boost on API 33+, primary glass wave on API < 33)
        if (waveActive && event != null) {
            val isAgslActive = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && agslShader != null
            Canvas(modifier = Modifier.fillMaxSize()) {
                val p = currentProgress.coerceIn(0f, 1f)
                val w = size.width
                val h = size.height
                val origin = Offset(
                    event.originNormalized.x.coerceIn(0f, 1f) * w,
                    event.originNormalized.y.coerceIn(0f, 1f) * h,
                )
                val maxRadius = hypot(
                    maxOf(origin.x, w - origin.x),
                    maxOf(origin.y, h - origin.y),
                ) + 200f
                val r = maxRadius * p
                val fade = sin(p * Math.PI.toFloat()).coerceIn(0f, 1f)
                val alphaMul = if (isAgslActive) 0.30f else 0.72f

                // Outer frosted ring aura
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.Transparent,
                            event.accentColor.copy(alpha = 0.24f * fade * alphaMul),
                            Color.White.copy(alpha = 0.52f * fade * alphaMul),
                            event.rimColor.copy(alpha = 0.28f * fade * alphaMul),
                            Color.Transparent,
                        ),
                        center = origin,
                        radius = (r + 120f).coerceAtLeast(1f),
                    ),
                    center = origin,
                    radius = (r + 120f).coerceAtLeast(1f),
                    blendMode = BlendMode.Screen,
                )

                // Crisp specular crest arc
                if (r > 4f) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.42f * fade * alphaMul),
                        radius = r,
                        center = origin,
                        style = Stroke(width = (10f + 16f * fade)),
                        blendMode = BlendMode.Screen,
                    )
                }

                // Initial ignition bead at the top edge
                if (p < 0.38f) {
                    val beadFade = (1f - p / 0.38f).coerceIn(0f, 1f)
                    val beadR = 110f + 180f * (p / 0.38f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.65f * beadFade),
                                event.accentColor.copy(alpha = 0.38f * beadFade),
                                Color.Transparent,
                            ),
                            center = origin,
                            radius = beadR,
                        ),
                        center = origin,
                        radius = beadR,
                        blendMode = BlendMode.Screen,
                    )
                }
            }
        }
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun createAirDropWaveShaderOrNull(): RuntimeShader? = runCatching {
    RuntimeShader(AIRDROP_LIQUID_GLASS_WAVE_AGSL)
}.getOrNull()

private const val AIRDROP_LIQUID_GLASS_WAVE_AGSL = """
uniform shader content;
uniform float2 resolution;
uniform float2 origin;
uniform float radius;
uniform float waveWidth;
uniform float strength;
uniform float3 tintColor;
uniform float3 rimAccent;

half4 main(float2 fragCoord) {
    float2 delta = fragCoord - origin;
    float dist = max(length(delta), 0.0001);
    float2 dir = delta / dist;

    float signedBand = (dist - radius) / max(waveWidth, 1.0);
    float bell = exp(-signedBand * signedBand * 3.6);
    float waveShape = sin(clamp(signedBand, -1.0, 1.0) * 3.1415926);
    float displacement = waveShape * bell * strength * 44.0;

    float dispersion = bell * strength * 5.2;
    float2 maxCoord = max(resolution - float2(1.0), float2(1.0));
    float2 uvR = clamp(fragCoord - dir * (displacement + dispersion), float2(0.0), maxCoord);
    float2 uvG = clamp(fragCoord - dir * displacement,                float2(0.0), maxCoord);
    float2 uvB = clamp(fragCoord - dir * (displacement - dispersion), float2(0.0), maxCoord);

    half r = content.eval(uvR).r;
    half g = content.eval(uvG).g;
    half b = content.eval(uvB).b;
    half a = content.eval(uvG).a;
    half3 color = half3(r, g, b);

    float crestBand = (signedBand - 0.14) * 3.4;
    float crest = exp(-(crestBand * crestBand)) * strength;
    color = mix(color, half3(tintColor), half(bell * strength * 0.15));
    color += half3(1.0, 1.0, 1.0) * half(crest * 0.36);
    color += half3(rimAccent) * half(crest * 0.18);

    float ign = fract(52.9829189 * fract(dot(fragCoord, float2(0.06711056, 0.00583715)))) - 0.5;
    color += half3(ign * (1.0 / 255.0));

    return half4(color, a);
}
"""
