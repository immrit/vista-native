package ir.coffevista.vista_native.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import ir.coffevista.vista_native.R
import ir.coffevista.vista_native.core.designsystem.R as DesignSystemR

enum class VistaBrandAsset {
    MARK,
    SPLASH,
}

@Composable
fun VistaBrandMark(
    modifier: Modifier = Modifier,
    asset: VistaBrandAsset = VistaBrandAsset.MARK,
) {
    @DrawableRes val drawable = when (asset) {
        VistaBrandAsset.MARK -> DesignSystemR.drawable.vista_logo_mark
        VistaBrandAsset.SPLASH -> R.drawable.vista_logo_splash
    }
    Image(
        painter = painterResource(drawable),
        contentDescription = "نشان ویستا",
        modifier = modifier.size(if (asset == VistaBrandAsset.SPLASH) 200.dp else 104.dp),
        contentScale = ContentScale.Fit,
    )
}
