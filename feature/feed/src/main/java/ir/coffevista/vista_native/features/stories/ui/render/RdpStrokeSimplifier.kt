package ir.coffevista.vista_native.features.stories.ui.render

import ir.coffevista.vista_native.features.stories.domain.StoryElement
import ir.coffevista.vista_native.features.stories.ui.plugins.StoryStickerPluginRegistry
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Pure-JVM Ramer-Douglas-Peucker stroke simplifier and story payload budget enforcer.
 *
 * Keeps serialized `interactive_elements` within the backend's 20-element and 32 KB JSON caps
 * while preserving `StoryDrawingCodec`'s 4-decimal normalized coordinate format.
 */
internal object RdpStrokeSimplifier {
    const val MAX_ELEMENTS = 20
    const val MAX_PAYLOAD_BYTES = 32 * 1024
    const val SOFT_WARNING_BYTES = 26 * 1024
    val EPSILON_STEPS = floatArrayOf(0.002f, 0.004f, 0.008f)

    private val defaultJson = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    data class PayloadBudgetResult(
        val elements: List<StoryElement>,
        val byteSize: Int,
        val appliedEpsilon: Float?,
        val withinBudget: Boolean,
        val nearLimit: Boolean,
        val warningMessage: String? = null,
    )

    fun quantize4(value: Float): Float = (value * 10_000f).roundToInt() / 10_000f

    fun simplifyStroke(stroke: StoryStroke, epsilon: Float = EPSILON_STEPS[0]): StoryStroke {
        val pts = stroke.points
        if (pts.size <= 2) {
            return stroke.copy(points = pts.map { (x, y) -> quantize4(x) to quantize4(y) })
        }
        val simplified = rdp(pts, epsilon.coerceAtLeast(0.0001f))
            .map { (x, y) -> quantize4(x) to quantize4(y) }
        return stroke.copy(points = simplified)
    }

    fun simplifyStrokes(
        strokes: List<StoryStroke>,
        epsilon: Float = EPSILON_STEPS[0],
    ): List<StoryStroke> = strokes.map { simplifyStroke(it, epsilon) }

    fun estimateDrawingPayloadBytes(strokes: List<StoryStroke>): Int =
        StoryDrawingCodec.encode(strokes).toByteArray(Charsets.UTF_8).size

    fun enforceStoryPayloadBudget(
        elements: List<StoryElement>,
        json: Json = defaultJson,
    ): PayloadBudgetResult {
        var current = elements
        var appliedEpsilon: Float? = null
        var byteSize = serializedByteSize(current, json)

        if (byteSize > MAX_PAYLOAD_BYTES) {
            for (eps in EPSILON_STEPS) {
                current = current.map { el ->
                    if (el.type == "drawing" && !el.content.isNullOrBlank()) {
                        val decoded = StoryDrawingCodec.decode(el.content)
                        val simplified = simplifyStrokes(decoded, eps)
                        el.copy(content = StoryDrawingCodec.encode(simplified))
                    } else {
                        el
                    }
                }
                appliedEpsilon = eps
                byteSize = serializedByteSize(current, json)
                if (byteSize <= MAX_PAYLOAD_BYTES) break
            }
        }

        val nonTransformCount = current.count { !StoryStickerPluginRegistry.isSkippedOverlayType(it.type) }
        val withinElementCap = nonTransformCount <= MAX_ELEMENTS
        val withinByteCap = byteSize <= MAX_PAYLOAD_BYTES
        val withinBudget = withinElementCap && withinByteCap
        val nearLimit = byteSize >= SOFT_WARNING_BYTES

        val warning = when {
            !withinElementCap -> "حداکثر $MAX_ELEMENTS المان تعاملی روی هر استوری مجاز است."
            !withinByteCap -> "حجم نقاشی و المان‌ها از حد مجاز (۳۲ کیلوبایت) بیشتر است؛ چند خط را پاک کنید."
            nearLimit -> "حجم نقاشی به سقف مجاز نزدیک شده است."
            else -> null
        }

        return PayloadBudgetResult(
            elements = current,
            byteSize = byteSize,
            appliedEpsilon = appliedEpsilon,
            withinBudget = withinBudget,
            nearLimit = nearLimit,
            warningMessage = warning,
        )
    }

    private fun serializedByteSize(elements: List<StoryElement>, json: Json): Int =
        json.encodeToString(elements).toByteArray(Charsets.UTF_8).size

    private fun rdp(
        points: List<Pair<Float, Float>>,
        epsilon: Float,
    ): List<Pair<Float, Float>> {
        if (points.size <= 2) return points
        val start = points.first()
        val end = points.last()
        var maxDist = 0f
        var index = 0
        for (i in 1 until points.lastIndex) {
            val d = perpendicularDistance(points[i], start, end)
            if (d > maxDist) {
                maxDist = d
                index = i
            }
        }
        return if (maxDist > epsilon) {
            val left = rdp(points.subList(0, index + 1), epsilon)
            val right = rdp(points.subList(index, points.size), epsilon)
            left.dropLast(1) + right
        } else {
            listOf(start, end)
        }
    }

    private fun perpendicularDistance(
        point: Pair<Float, Float>,
        lineStart: Pair<Float, Float>,
        lineEnd: Pair<Float, Float>,
    ): Float {
        val dx = lineEnd.first - lineStart.first
        val dy = lineEnd.second - lineStart.second
        val length = hypot(dx, dy)
        if (length < 1e-6f) {
            return hypot(point.first - lineStart.first, point.second - lineStart.second)
        }
        val num = kotlin.math.abs(
            dy * point.first - dx * point.second + lineEnd.first * lineStart.second - lineEnd.second * lineStart.first,
        )
        return num / length
    }
}
