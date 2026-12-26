package ir.coffevista.vista_native.features.stories.ui.render

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.graphics.drawable.BitmapDrawable
import android.media.ExifInterface
import android.net.Uri
import androidx.compose.ui.graphics.Color
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import ir.coffevista.vista_native.features.stories.data.StorySecurityGuard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Lightweight bitmap loading & dominant color extraction helper.
 *
 * The legacy parallel Android Canvas render engine (`drawTextElement`, `drawWidgetElement`,
 * `drawPhotoCutoutElement`, `exportStoryToFile`, `exportBaseCanvasToFile`) was retired in Wave 2
 * in favor of 1:1 Compose off-viewport capture via [HybridStoryExportHost].
 */
object StoryRasterizer {

    const val EXPORT_WIDTH = 1080
    const val EXPORT_HEIGHT = 1920

    /**
     * Extracts top and bottom dominant colors from a media bitmap for Layer 0 ambient gradient.
     */
    internal fun extractDominantColors(bitmap: Bitmap?): StoryDominantColors {
        if (bitmap == null || bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) {
            return StoryDominantColors()
        }
        val w = bitmap.width
        val h = bitmap.height
        val sampleCols = 12
        val sampleRows = 6

        fun averageRegion(startY: Int, endY: Int): Color {
            var rSum = 0L
            var gSum = 0L
            var bSum = 0L
            var count = 0L
            val stepX = (w / sampleCols).coerceAtLeast(1)
            val stepY = ((endY - startY) / sampleRows).coerceAtLeast(1)
            var y = startY
            while (y < endY && y < h) {
                var x = 0
                while (x < w) {
                    val px = bitmap.getPixel(x, y)
                    rSum += android.graphics.Color.red(px)
                    gSum += android.graphics.Color.green(px)
                    bSum += android.graphics.Color.blue(px)
                    count++
                    x += stepX
                }
                y += stepY
            }
            if (count == 0L) return Color(0xFF1A1B2F)
            val r = (rSum / count).toInt().coerceIn(0, 255)
            val g = (gSum / count).toInt().coerceIn(0, 255)
            val b = (bSum / count).toInt().coerceIn(0, 255)
            return Color(android.graphics.Color.rgb(r, g, b))
        }

        val top = averageRegion(0, (h * 0.25f).toInt().coerceAtLeast(1))
        val bottom = averageRegion((h * 0.75f).toInt().coerceAtMost(h - 1), h)
        return StoryDominantColors(topColor = top, bottomColor = bottom)
    }

    /**
     * Loads a safe media bitmap downsampled with `inSampleSize` to `<= maxWidth × maxHeight`
     * (default `1080×1920`), applying EXIF orientation and recycling intermediate bitmaps.
     */
    internal suspend fun loadMediaBitmap(
        context: Context,
        uri: Uri,
        maxWidth: Int = EXPORT_WIDTH,
        maxHeight: Int = EXPORT_HEIGHT,
    ): Bitmap? = withContext(Dispatchers.IO) {
        val scheme = uri.scheme?.lowercase(Locale.ROOT).orEmpty()
        val isSafe = when (scheme) {
            "http", "https" -> StorySecurityGuard.normalizeSafeHttpUrl(uri.toString()) != null
            "content", "file" -> StorySecurityGuard.isSafeReadableMediaUri(context, uri)
            else -> false
        }
        if (!isSafe) return@withContext null

        if (scheme == "content" || scheme == "file") {
            val decoded = decodeSampledLocalBitmap(context, uri, maxWidth, maxHeight)
            if (decoded != null) return@withContext decoded
        }

        val request = ImageRequest.Builder(context)
            .data(uri)
            .size(maxWidth, maxHeight)
            .allowHardware(false)
            .build()
        val result = context.imageLoader.execute(request)
        if (result is SuccessResult) {
            val raw = (result.drawable as? BitmapDrawable)?.bitmap ?: return@withContext null
            if (raw.isRecycled) return@withContext null
            raw.copy(Bitmap.Config.ARGB_8888, false)
        } else {
            null
        }
    }

    private fun decodeSampledLocalBitmap(
        context: Context,
        uri: Uri,
        maxWidth: Int,
        maxHeight: Int,
    ): Bitmap? = runCatching {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return null

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(
                srcWidth = boundsOpts.outWidth,
                srcHeight = boundsOpts.outHeight,
                reqWidth = maxWidth,
                reqHeight = maxHeight,
            )
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return null

        val rotationDegrees = readExifRotationDegrees(context, uri)
        if (rotationDegrees == 0f) return raw

        val matrix = Matrix().apply { postRotate(rotationDegrees) }
        val rotated = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
        if (rotated !== raw) {
            raw.recycle()
        }
        rotated
    }.getOrNull()

    private fun readExifRotationDegrees(context: Context, uri: Uri): Float = runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            when (ExifInterface(stream).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        } ?: 0f
    }.getOrDefault(0f)

    internal fun calculateInSampleSize(
        srcWidth: Int,
        srcHeight: Int,
        reqWidth: Int,
        reqHeight: Int,
    ): Int {
        var sampleSize = 1
        if (srcHeight > reqHeight || srcWidth > reqWidth) {
            val halfHeight = srcHeight / 2
            val halfWidth = srcWidth / 2
            while ((halfHeight / sampleSize) >= reqHeight && (halfWidth / sampleSize) >= reqWidth) {
                sampleSize *= 2
            }
        }
        return sampleSize.coerceAtLeast(1)
    }
}
