package ir.coffevista.vista_native.features.shell

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import ir.coffevista.vista_native.core.designsystem.R as DesignSystemR

@Composable
internal fun VistaNavigationIcon(
    tab: ShellTab,
    selected: Boolean,
    color: Color,
    iconOverride: String = "",
    modifier: Modifier = Modifier,
) {
    val resolvedKey = iconOverride.trim().lowercase().ifBlank {
        when (tab) {
            ShellTab.Feed -> "home"
            ShellTab.Search -> "search"
            ShellTab.Ai -> "vista_ai"
            ShellTab.Services -> "grid"
            ShellTab.Chat -> "chat"
            ShellTab.Profile -> "profile"
        }
    }

    Crossfade(
        targetState = Pair(selected, resolvedKey),
        animationSpec = tween(durationMillis = 160),
        label = "vistaNavIconCrossfade",
    ) { (isSelected, iconKey) ->
        val aiDrawable = if (isSelected) {
            DesignSystemR.drawable.ic_vista_ai
        } else {
            DesignSystemR.drawable.ic_vista_ai_outline
        }
        val drawableRes = when (iconKey) {
            "home", "feed" -> if (isSelected) DesignSystemR.drawable.ic_nav_home else DesignSystemR.drawable.ic_nav_home_outline
            "search", "explore" -> if (isSelected) DesignSystemR.drawable.ic_nav_search else DesignSystemR.drawable.ic_nav_search_outline
            "vista_ai", "sparkles", "ai", "brain", "bot" -> aiDrawable
            "grid", "services" -> if (isSelected) DesignSystemR.drawable.ic_nav_services else DesignSystemR.drawable.ic_nav_services_outline
            "chat" -> if (isSelected) DesignSystemR.drawable.ic_nav_chat else DesignSystemR.drawable.ic_nav_chat_outline
            "profile" -> if (isSelected) DesignSystemR.drawable.ic_nav_profile else DesignSystemR.drawable.ic_nav_profile_outline
            "compass", "bolt", "gamepad", "bell", "notifications", "plus", "star" -> null
            else -> aiDrawable
        }

        if (drawableRes != null) {
            Icon(
                painter = painterResource(id = drawableRes),
                contentDescription = null,
                tint = color,
                modifier = modifier.size(22.dp),
            )
        } else {
            val vector = when (iconKey) {
                "compass" -> NavVectors.compass()
                "bolt" -> NavVectors.bolt()
                "gamepad" -> NavVectors.gamepad()
                "bell", "notifications" -> Icons.Rounded.Notifications
                "plus" -> Icons.Rounded.Add
                "star" -> Icons.Rounded.Star
                else -> Icons.Rounded.Star
            }
            Icon(
                imageVector = vector,
                contentDescription = null,
                tint = color,
                modifier = modifier.size(22.dp),
            )
        }
    }
}

private object NavVectors {
    private val Black = SolidColor(Color.Black)

    fun compass(): ImageVector = CompassIcon
    fun bolt(): ImageVector = BoltIcon
    fun gamepad(): ImageVector = GamepadIcon

    private val CompassIcon: ImageVector by lazy {
        ImageVector.Builder("NavCompass", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = Black,
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 2.5f)
                arcTo(9.5f, 9.5f, 0f, true, true, 11.99f, 2.5f)
                close()
                moveTo(15.5f, 8.5f)
                lineTo(13.5f, 13.5f)
                lineTo(8.5f, 15.5f)
                lineTo(10.5f, 10.5f)
                close()
            }
        }.build()
    }

    private val BoltIcon: ImageVector by lazy {
        ImageVector.Builder("NavBolt", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = Black) {
                moveTo(13f, 2f)
                lineTo(4.5f, 13.5f)
                horizontalLineTo(11f)
                lineTo(10f, 22f)
                lineTo(19.5f, 10.5f)
                horizontalLineTo(13f)
                close()
            }
        }.build()
    }

    private val GamepadIcon: ImageVector by lazy {
        ImageVector.Builder("NavGamepad", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = Black,
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(6f, 8f)
                horizontalLineTo(18f)
                curveTo(20f, 8f, 21.5f, 10f, 21f, 13f)
                lineTo(20.2f, 17f)
                curveTo(19.8f, 18.5f, 18f, 19f, 17f, 18f)
                lineTo(15f, 16f)
                horizontalLineTo(9f)
                lineTo(7f, 18f)
                curveTo(6f, 19f, 4.2f, 18.5f, 3.8f, 17f)
                lineTo(3f, 13f)
                curveTo(2.5f, 10f, 4f, 8f, 6f, 8f)
                close()
                moveTo(7.5f, 11f)
                verticalLineTo(14f)
                moveTo(6f, 12.5f)
                horizontalLineTo(9f)
            }
        }.build()
    }
}
