package ir.coffevista.vista_native.features.services.ui.nearby

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import ir.coffevista.vista_native.features.services.data.nearby.NearbyIntentType

/**
 * Cohesive bespoke 24dp vector iconography for «اطراف من».
 * Keeps all Nearby chrome free of raw Unicode emojis and generic stock clutter.
 */
object NearbyIcons {

    val ShieldHeart: ImageVector by lazy {
        ImageVector.Builder("NearbyShieldHeart", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 2.75f)
                lineTo(19f, 5.75f)
                verticalLineTo(11.5f)
                curveTo(19f, 16.2f, 15.9f, 19.8f, 12f, 21.25f)
                curveTo(8.1f, 19.8f, 5f, 16.2f, 5f, 11.5f)
                verticalLineTo(5.75f)
                close()
            }
            path(fill = SolidColor(Color.Black), pathFillType = PathFillType.NonZero) {
                moveTo(12f, 15.6f)
                curveTo(12f, 15.6f, 8.8f, 13.4f, 8.8f, 11.1f)
                curveTo(8.8f, 9.9f, 9.75f, 9.1f, 10.8f, 9.1f)
                curveTo(11.45f, 9.1f, 11.82f, 9.45f, 12f, 9.8f)
                curveTo(12.18f, 9.45f, 12.55f, 9.1f, 13.2f, 9.1f)
                curveTo(14.25f, 9.1f, 15.2f, 9.9f, 15.2f, 11.1f)
                curveTo(15.2f, 13.4f, 12f, 15.6f, 12f, 15.6f)
                close()
            }
        }.build()
    }

    val ReportShield: ImageVector by lazy {
        ImageVector.Builder("NearbyReportShield", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 3f)
                lineTo(19f, 6f)
                verticalLineTo(11.6f)
                curveTo(19f, 16.1f, 15.9f, 19.6f, 12f, 21f)
                curveTo(8.1f, 19.6f, 5f, 16.1f, 5f, 11.6f)
                verticalLineTo(6f)
                close()
                moveTo(12f, 8.5f)
                verticalLineTo(12.5f)
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 15.2f)
                arcTo(1.05f, 1.05f, 0f, true, true, 11.99f, 15.2f)
                close()
            }
        }.build()
    }

    val PassClose: ImageVector by lazy {
        ImageVector.Builder("NearbyPassClose", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.3f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(6.5f, 6.5f)
                lineTo(17.5f, 17.5f)
                moveTo(17.5f, 6.5f)
                lineTo(6.5f, 17.5f)
            }
        }.build()
    }

    val LikeHeartFilled: ImageVector by lazy {
        ImageVector.Builder("NearbyLikeHeartFilled", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.Black), pathFillType = PathFillType.NonZero) {
                moveTo(12f, 20.6f)
                curveTo(12f, 20.6f, 3.6f, 15.2f, 3.6f, 9.4f)
                curveTo(3.6f, 6.35f, 5.95f, 4.2f, 8.6f, 4.2f)
                curveTo(10.25f, 4.2f, 11.45f, 5.05f, 12f, 6.05f)
                curveTo(12.55f, 5.05f, 13.75f, 4.2f, 15.4f, 4.2f)
                curveTo(18.05f, 4.2f, 20.4f, 6.35f, 20.4f, 9.4f)
                curveTo(20.4f, 15.2f, 12f, 20.6f, 12f, 20.6f)
                close()
            }
        }.build()
    }

    val WaveChat: ImageVector by lazy {
        ImageVector.Builder("NearbyWaveChat", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4.5f, 6.5f)
                curveTo(4.5f, 5.12f, 5.62f, 4f, 7f, 4f)
                horizontalLineTo(17f)
                curveTo(18.38f, 4f, 19.5f, 5.12f, 19.5f, 6.5f)
                verticalLineTo(14.5f)
                curveTo(19.5f, 15.88f, 18.38f, 17f, 17f, 17f)
                horizontalLineTo(10.5f)
                lineTo(6f, 20.4f)
                verticalLineTo(17f)
                curveTo(5.17f, 17f, 4.5f, 15.88f, 4.5f, 14.5f)
                close()
                moveTo(8.5f, 10.5f)
                horizontalLineTo(15.5f)
                moveTo(8.5f, 13.5f)
                horizontalLineTo(13f)
            }
        }.build()
    }

    val DeckCards: ImageVector by lazy {
        ImageVector.Builder("NearbyDeckCards", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(6.5f, 6.5f)
                horizontalLineTo(17.5f)
                verticalLineTo(19.5f)
                horizontalLineTo(6.5f)
                close()
                moveTo(8.5f, 4f)
                horizontalLineTo(15.5f)
            }
        }.build()
    }

    val PhotoGrid: ImageVector by lazy {
        ImageVector.Builder("NearbyPhotoGrid", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4f, 4.5f)
                horizontalLineTo(10.2f)
                verticalLineTo(10.7f)
                horizontalLineTo(4f)
                close()
                moveTo(13.8f, 4.5f)
                horizontalLineTo(20f)
                verticalLineTo(10.7f)
                horizontalLineTo(13.8f)
                close()
                moveTo(4f, 13.3f)
                horizontalLineTo(10.2f)
                verticalLineTo(19.5f)
                horizontalLineTo(4f)
                close()
                moveTo(13.8f, 13.3f)
                horizontalLineTo(20f)
                verticalLineTo(19.5f)
                horizontalLineTo(13.8f)
                close()
            }
        }.build()
    }

    val FilterSliders: ImageVector by lazy {
        ImageVector.Builder("NearbyFilterSliders", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4f, 7f)
                horizontalLineTo(10f)
                moveTo(14f, 7f)
                horizontalLineTo(20f)
                moveTo(12f, 5f)
                verticalLineTo(9f)
                moveTo(4f, 12f)
                horizontalLineTo(6.5f)
                moveTo(10.5f, 12f)
                horizontalLineTo(20f)
                moveTo(8.5f, 10f)
                verticalLineTo(14f)
                moveTo(4f, 17f)
                horizontalLineTo(14f)
                moveTo(18f, 17f)
                horizontalLineTo(20f)
                moveTo(16f, 15f)
                verticalLineTo(19f)
            }
        }.build()
    }

    val UndoArrow: ImageVector by lazy {
        ImageVector.Builder("NearbyUndoArrow", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(9f, 7f)
                lineTo(4.5f, 11f)
                lineTo(9f, 15f)
                moveTo(5f, 11f)
                horizontalLineTo(14.5f)
                curveTo(17.5f, 11f, 19.5f, 13f, 19.5f, 16f)
                curveTo(19.5f, 17.5f, 18.8f, 18.6f, 17.5f, 19.3f)
            }
        }.build()
    }

    val CoffeeCup: ImageVector by lazy {
        ImageVector.Builder("NearbyCoffeeCup", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4.5f, 9f)
                horizontalLineTo(16.5f)
                verticalLineTo(14.5f)
                curveTo(16.5f, 17.5f, 13.9f, 19.8f, 10.5f, 19.8f)
                curveTo(7.1f, 19.8f, 4.5f, 17.5f, 4.5f, 14.5f)
                close()
                moveTo(16.5f, 10.5f)
                horizontalLineTo(18.5f)
                curveTo(19.7f, 10.5f, 20.5f, 11.4f, 20.5f, 12.6f)
                curveTo(20.5f, 13.8f, 19.7f, 14.7f, 18.5f, 14.7f)
                horizontalLineTo(16.5f)
                moveTo(8f, 4.5f)
                verticalLineTo(6.3f)
                moveTo(12.5f, 4.5f)
                verticalLineTo(6.3f)
            }
        }.build()
    }

    val LaptopDesk: ImageVector by lazy {
        ImageVector.Builder("NearbyLaptopDesk", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(5.5f, 6f)
                horizontalLineTo(18.5f)
                verticalLineTo(15f)
                horizontalLineTo(5.5f)
                close()
                moveTo(3f, 18f)
                horizontalLineTo(21f)
            }
        }.build()
    }

    val OpenBook: ImageVector by lazy {
        ImageVector.Builder("NearbyOpenBook", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 6.5f)
                curveTo(9.8f, 5f, 6.5f, 5f, 4f, 5.8f)
                verticalLineTo(18f)
                curveTo(6.5f, 17.2f, 9.8f, 17.2f, 12f, 18.7f)
                curveTo(14.2f, 17.2f, 17.5f, 17.2f, 20f, 18f)
                verticalLineTo(5.8f)
                curveTo(17.5f, 5f, 14.2f, 5f, 12f, 6.5f)
                close()
                moveTo(12f, 6.5f)
                verticalLineTo(18.7f)
            }
        }.build()
    }

    val GamePad: ImageVector by lazy {
        ImageVector.Builder("NearbyGamePad", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(6.5f, 7.5f)
                horizontalLineTo(17.5f)
                curveTo(19.7f, 7.5f, 21f, 9.5f, 20.5f, 12.2f)
                lineTo(19.6f, 16.5f)
                curveTo(19.3f, 17.9f, 17.7f, 18.4f, 16.7f, 17.3f)
                lineTo(14.8f, 15.2f)
                horizontalLineTo(9.2f)
                lineTo(7.3f, 17.3f)
                curveTo(6.3f, 18.4f, 4.7f, 17.9f, 4.4f, 16.5f)
                lineTo(3.5f, 12.2f)
                curveTo(3f, 9.5f, 4.3f, 7.5f, 6.5f, 7.5f)
                close()
                moveTo(8f, 10.2f)
                verticalLineTo(13f)
                moveTo(6.6f, 11.6f)
                horizontalLineTo(9.4f)
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(16.2f, 11.4f)
                arcTo(1.0f, 1.0f, 0f, true, true, 16.19f, 11.4f)
                close()
            }
        }.build()
    }

    val RunningPulse: ImageVector by lazy {
        ImageVector.Builder("NearbyRunningPulse", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(3.5f, 12.5f)
                horizontalLineTo(7f)
                lineTo(9.5f, 6.5f)
                lineTo(13.5f, 17.5f)
                lineTo(16f, 11f)
                lineTo(17.5f, 12.5f)
                horizontalLineTo(20.5f)
            }
        }.build()
    }

    val CityCompass: ImageVector by lazy {
        ImageVector.Builder("NearbyCityCompass", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 3.2f)
                curveTo(16.86f, 3.2f, 20.8f, 7.14f, 20.8f, 12f)
                curveTo(20.8f, 16.86f, 16.86f, 20.8f, 12f, 20.8f)
                curveTo(7.14f, 20.8f, 3.2f, 16.86f, 3.2f, 12f)
                curveTo(3.2f, 7.14f, 7.14f, 3.2f, 12f, 3.2f)
                close()
                moveTo(15.2f, 8.8f)
                lineTo(13.4f, 13.4f)
                lineTo(8.8f, 15.2f)
                lineTo(10.6f, 10.6f)
                close()
            }
        }.build()
    }
}

fun NearbyIntentType.vectorIcon(): ImageVector = when (this) {
    NearbyIntentType.COFFEE -> NearbyIcons.CoffeeCup
    NearbyIntentType.COWORK -> NearbyIcons.LaptopDesk
    NearbyIntentType.STUDY -> NearbyIcons.OpenBook
    NearbyIntentType.GAMING -> NearbyIcons.GamePad
    NearbyIntentType.SPORT -> NearbyIcons.RunningPulse
    NearbyIntentType.EXPLORE -> NearbyIcons.CityCompass
}
