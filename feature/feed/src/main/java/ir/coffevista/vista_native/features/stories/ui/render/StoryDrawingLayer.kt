package ir.coffevista.vista_native.features.stories.ui.render

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer

private class CachedStrokePath(val stroke: StoryStroke) {
    val path: Path = Path()
    var lastSize: Size = Size.Unspecified
    var lastPointCount: Int = -1

    fun resolvePath(size: Size): Path {
        val count = stroke.points.size
        if (lastSize != size || lastPointCount != count) {
            buildStrokePath(path, stroke.points, size)
            lastSize = size
            lastPointCount = count
        }
        return path
    }
}

private fun buildStrokePath(path: Path, points: List<Pair<Float, Float>>, size: Size) {
    path.reset()
    val count = points.size
    if (count < 2) return
    val w = size.width
    val h = size.height
    val p0 = points[0]
    path.moveTo(p0.first * w, p0.second * h)
    for (i in 1 until count - 1) {
        val curr = points[i]
        val next = points[i + 1]
        val cx = curr.first * w
        val cy = curr.second * h
        val mx = (cx + next.first * w) * 0.5f
        val my = (cy + next.second * h) * 0.5f
        path.quadraticTo(cx, cy, mx, my)
    }
    val last = points[count - 1]
    path.lineTo(last.first * w, last.second * h)
}

@Composable
internal fun StoryDrawingLayer(
    strokes: List<StoryStroke>,
    modifier: Modifier = Modifier,
    activeStroke: StoryStroke? = null,
    activePointsProvider: (() -> List<Pair<Float, Float>>)? = null,
    activeVersionProvider: (() -> Int)? = null,
) {
    val hasLive = activeStroke != null || activePointsProvider != null
    if (strokes.isEmpty() && !hasLive) return

    // Cache committed stroke paths so dragging a new stroke never rebuilds existing strokes' Paths
    // or allocates Offset lists on every frame.
    val cachedPaths = remember(strokes) { strokes.map(::CachedStrokePath) }
    val reusableActivePath = remember { Path() }

    val hasEraser = activeStroke?.brush == StoryBrush.Eraser || strokes.any { it.brush == StoryBrush.Eraser }
    Canvas(
        modifier = modifier.graphicsLayer {
            compositingStrategy = if (hasEraser) CompositingStrategy.Offscreen else CompositingStrategy.Auto
        },
    ) {
        for (i in cachedPaths.indices) {
            val cached = cachedPaths[i]
            drawStoryStrokeWithPath(cached.stroke, cached.stroke.points, cached.resolvePath(size))
        }
        if (activeStroke != null) {
            // Reading activeVersionProvider inside DrawScope invalidates ONLY the Canvas draw phase
            activeVersionProvider?.invoke()
            val pts = activePointsProvider?.invoke() ?: activeStroke.points
            if (pts.isNotEmpty()) {
                buildStrokePath(reusableActivePath, pts, size)
                drawStoryStrokeWithPath(activeStroke, pts, reusableActivePath)
            }
        }
    }
}

internal fun DrawScope.drawStoryStroke(stroke: StoryStroke) {
    if (stroke.points.isEmpty()) return
    val path = Path()
    buildStrokePath(path, stroke.points, size)
    drawStoryStrokeWithPath(stroke, stroke.points, path)
}

private fun DrawScope.drawStoryStrokeWithPath(
    stroke: StoryStroke,
    points: List<Pair<Float, Float>>,
    path: Path,
) {
    if (points.isEmpty()) return
    val unit = size.width / 360f
    val base = Color(stroke.argb)
    val (color, widthPx, blend, cap) = when (stroke.brush) {
        StoryBrush.Pen -> BrushSpec(base, stroke.width * unit, BlendMode.SrcOver, StrokeCap.Round)
        StoryBrush.Marker -> BrushSpec(base.copy(alpha = base.alpha * 0.5f), stroke.width * unit * 1.8f, BlendMode.SrcOver, StrokeCap.Square)
        StoryBrush.Neon -> BrushSpec(base, stroke.width * unit, BlendMode.SrcOver, StrokeCap.Round)
        StoryBrush.Eraser -> BrushSpec(Color.Black, stroke.width * unit * 1.6f, BlendMode.Clear, StrokeCap.Round)
    }
    if (points.size == 1) {
        val center = Offset(points[0].first * size.width, points[0].second * size.height)
        if (stroke.brush == StoryBrush.Neon) {
            drawCircle(color = color.copy(alpha = 0.25f), radius = widthPx * 1.45f, center = center, blendMode = blend)
            drawCircle(color = color.copy(alpha = 0.55f), radius = widthPx * 0.95f, center = center, blendMode = blend)
            drawCircle(color = Color.White, radius = widthPx * 0.42f, center = center, blendMode = blend)
        } else {
            drawCircle(color = color, radius = widthPx / 2f, center = center, blendMode = blend)
        }
        return
    }
    if (stroke.brush == StoryBrush.Neon) {
        // Multi-pass neon glow shader: outer halo, mid glow, and bright white core
        drawPath(
            path = path,
            color = color.copy(alpha = 0.22f),
            style = Stroke(width = widthPx * 2.6f, cap = cap, join = StrokeJoin.Round),
            blendMode = blend,
        )
        drawPath(
            path = path,
            color = color.copy(alpha = 0.55f),
            style = Stroke(width = widthPx * 1.55f, cap = cap, join = StrokeJoin.Round),
            blendMode = blend,
        )
        drawPath(
            path = path,
            color = Color.White.copy(alpha = 0.95f),
            style = Stroke(width = widthPx * 0.58f, cap = cap, join = StrokeJoin.Round),
            blendMode = blend,
        )
    } else {
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = widthPx, cap = cap, join = StrokeJoin.Round),
            blendMode = blend,
        )
    }
}

private data class BrushSpec(val color: Color, val width: Float, val blend: BlendMode, val cap: StrokeCap)
