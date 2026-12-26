package ir.coffevista.vista_native.features.stories.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Star
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import ir.coffevista.vista_native.core.designsystem.glass.VistaGlassPillButton
import ir.coffevista.vista_native.core.designsystem.tokens.VistaBrandColors
import ir.coffevista.vista_native.features.stories.domain.StoryDurationType
import ir.coffevista.vista_native.features.stories.domain.StoryPrivacyType

/**
 * Bottom publish action bar for the layered story editor.
 *
 * Calls [onFlushTransient] synchronously before Publish or Save-to-Gallery.
 */
@Composable
internal fun EditorBottomPublishBar(
    privacyType: StoryPrivacyType,
    durationType: StoryDurationType,
    canPublish: Boolean,
    isBusy: Boolean,
    onFlushTransient: () -> Unit,
    onOpenPublishConfig: () -> Unit,
    onSaveToGallery: () -> Unit,
    onPublish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val isCloseFriends = privacyType == StoryPrivacyType.CloseFriends
        VistaGlassPillButton(
            text = if (isCloseFriends) "دوستان نزدیک" else "همه",
            selected = isCloseFriends,
            accentColor = Color(0xFF22C55E),
            icon = if (isCloseFriends) Icons.Default.Star else Icons.Default.People,
            onClick = {
                onFlushTransient()
                onOpenPublishConfig()
            },
        )

        VistaGlassPillButton(
            text = if (durationType == StoryDurationType.Hours48) "۴۸س" else "۲۴س",
            selected = durationType == StoryDurationType.Hours48,
            accentColor = VistaBrandColors.ViuBlue,
            icon = Icons.Default.AccessTime,
            onClick = {
                onFlushTransient()
                onOpenPublishConfig()
            },
        )

        EditorGlassCircleButton(
            icon = Icons.Default.Download,
            contentDescription = "ذخیره در گالری",
            onClick = {
                if (!isBusy) {
                    onFlushTransient()
                    onSaveToGallery()
                }
            },
            sizeDp = 40,
        )

        VistaGlassPillButton(
            text = if (isBusy) "در حال ارسال…" else "انتشار",
            selected = canPublish,
            enabled = canPublish && !isBusy,
            accentColor = VistaBrandColors.ViuBlueDeep,
            icon = Icons.AutoMirrored.Filled.Send,
            onClick = {
                onFlushTransient()
                onPublish()
            },
            modifier = Modifier.weight(1f),
        )
    }
}
