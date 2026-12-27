package ir.coffevista.vista_native.features.stories.ui.export

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import ir.coffevista.vista_native.features.stories.domain.StoryElement
import ir.coffevista.vista_native.features.stories.ui.render.HybridPhotoExportRequest
import ir.coffevista.vista_native.features.stories.ui.render.HybridStoryExportController
import ir.coffevista.vista_native.features.stories.ui.render.HybridStoryExportHost
import ir.coffevista.vista_native.features.stories.ui.render.LocalStoryDominantColors
import ir.coffevista.vista_native.features.stories.ui.render.StoryDominantColors
import ir.coffevista.vista_native.features.stories.ui.render.StoryElementLayers
import ir.coffevista.vista_native.features.stories.ui.canvas.StageSize
import ir.coffevista.vista_native.features.stories.ui.canvas.StoryTransform
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.UUID
import java.util.concurrent.atomic.AtomicReference

@RunWith(AndroidJUnit4::class)
class StoryExportParityTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun hybridOffViewportExportMatchesLiveComposeStageAboveSsimThreshold() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val controller = HybridStoryExportController()
        val outputFile = File(context.cacheDir, "parity_test_${System.currentTimeMillis()}.jpg")
        val dominant = StoryDominantColors(
            topColor = Color(0xFF1E2B4D),
            bottomColor = Color(0xFF0E1324),
        )
        val elements = listOf(
            StoryElement(
                id = "draw-parity",
                type = "drawing",
                content = "p:#FFFFFFFF:10.00:0.1500,0.2000;0.8500,0.2200",
                schema = 2,
            ),
            StoryElement(
                id = "txt-parity",
                type = "text",
                content = "تست رندر دقیق استوری فارسی",
                color = "#FFFFFF",
                backgroundColor = "#0097C7",
                variant = 1,
                xNorm = 0.5f,
                yNorm = 0.5f,
                scale = 1f,
                schema = 2,
            ),
        )

        try {
            composeRule.setContent {
                HybridStoryExportHost(controller = controller)
                CompositionLocalProvider(
                    LocalDensity provides Density(density = 1f, fontScale = 1f),
                    LocalLayoutDirection provides LayoutDirection.Rtl,
                    LocalStoryDominantColors provides dominant,
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 1080.dp, height = 1920.dp)
                            .testTag("live_stage")
                            .background(Brush.verticalGradient(listOf(dominant.topColor, dominant.bottomColor))),
                    ) {
                        StoryElementLayers(
                            elements = elements,
                            stage = StageSize(width = 1080f, height = 1920f),
                        )
                    }
                }
            }

            composeRule.waitForIdle()
            val liveBitmap = composeRule.onNodeWithTag("live_stage").captureToImage().asAndroidBitmap()

            val exportRef = AtomicReference<Result<File>?>(null)
            val testScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
            try {
                composeRule.runOnUiThread {
                    testScope.launch {
                        exportRef.set(
                            controller.captureOffViewport(
                                HybridPhotoExportRequest(
                                    id = UUID.randomUUID().toString(),
                                    mediaUri = null,
                                    mediaTransform = StoryTransform(cx = 0.5f, cy = 0.5f, scale = 1f, rotation = 0f),
                                    dominantColors = dominant,
                                    elementsToRender = elements,
                                    outputFile = outputFile,
                                    jpegQuality = 95,
                                ),
                            ),
                        )
                    }
                }
                composeRule.waitUntil(timeoutMillis = 15_000L) { exportRef.get() != null }
            } finally {
                testScope.cancel()
            }

            val exportResult = exportRef.get()
            assertNotNull("Timed out waiting for hybrid export result", exportResult)
            assertTrue("Expected export success: ${exportResult!!.exceptionOrNull()}", exportResult.isSuccess)
            val exportedBitmap = BitmapFactory.decodeFile(outputFile.absolutePath)
            try {
                assertEquals(1080, exportedBitmap.width)
                assertEquals(1920, exportedBitmap.height)

                val ssim = computeGlobalSsim(
                    scaleForComparison(liveBitmap, 270, 480),
                    scaleForComparison(exportedBitmap, 270, 480),
                )
                assertTrue("Expected SSIM >= 0.98, got $ssim", ssim >= 0.98)
            } finally {
                exportedBitmap.recycle()
                if (!liveBitmap.isRecycled) liveBitmap.recycle()
            }
        } finally {
            runCatching { outputFile.delete() }
        }
    }

    private fun scaleForComparison(src: Bitmap, w: Int, h: Int): Bitmap =
        Bitmap.createScaledBitmap(src, w, h, true)

    private fun computeGlobalSsim(a: Bitmap, b: Bitmap): Double {
        val w = a.width
        val h = a.height
        val n = (w * h).toDouble()
        var meanA = 0.0
        var meanB = 0.0
        val lumA = DoubleArray(w * h)
        val lumB = DoubleArray(w * h)

        var idx = 0
        for (y in 0 until h) {
            for (x in 0 until w) {
                val pa = a.getPixel(x, y)
                val pb = b.getPixel(x, y)
                val la = 0.299 * android.graphics.Color.red(pa) +
                    0.587 * android.graphics.Color.green(pa) +
                    0.114 * android.graphics.Color.blue(pa)
                val lb = 0.299 * android.graphics.Color.red(pb) +
                    0.587 * android.graphics.Color.green(pb) +
                    0.114 * android.graphics.Color.blue(pb)
                lumA[idx] = la
                lumB[idx] = lb
                meanA += la
                meanB += lb
                idx++
            }
        }
        meanA /= n
        meanB /= n

        var varA = 0.0
        var varB = 0.0
        var cov = 0.0
        for (i in 0 until lumA.size) {
            val da = lumA[i] - meanA
            val db = lumB[i] - meanB
            varA += da * da
            varB += db * db
            cov += da * db
        }
        varA /= n
        varB /= n
        cov /= n

        val c1 = (0.01 * 255.0) * (0.01 * 255.0)
        val c2 = (0.03 * 255.0) * (0.03 * 255.0)
        val numerator = (2.0 * meanA * meanB + c1) * (2.0 * cov + c2)
        val denominator = (meanA * meanA + meanB * meanB + c1) * (varA + varB + c2)
        return if (denominator == 0.0) 1.0 else numerator / denominator
    }
}
