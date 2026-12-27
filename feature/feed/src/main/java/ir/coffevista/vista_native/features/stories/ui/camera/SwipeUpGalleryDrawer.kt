package ir.coffevista.vista_native.features.stories.ui.camera

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.coffevista.vista_native.core.common.toPersianDigits
import ir.coffevista.vista_native.core.designsystem.component.VistaLocalMediaThumbnailImage
import ir.coffevista.vista_native.core.designsystem.glass.VistaGlassPillButton
import ir.coffevista.vista_native.core.designsystem.tokens.VistaBrandColors
import ir.coffevista.vista_native.features.stories.ui.editor.StoryGalleryMediaItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Glassmorphic swipe-up 3-column gallery drawer with `VistaGlassPillButton` album filters
 * (zero raw Material3 `Button` or `FilterChip`).
 */
@Composable
internal fun SwipeUpGalleryDrawer(
    items: List<StoryGalleryMediaItem>,
    selectedAlbumFilter: Int,
    hasMediaPermission: Boolean,
    isLoading: Boolean,
    onSelectAlbumFilter: (Int) -> Unit,
    onMediaSelected: (Uri, Boolean) -> Unit,
    onRequestMediaPermission: () -> Unit,
    onPickSystemVisualMedia: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .clip(sheetShape)
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFC11131B), Color(0xFF090B10)),
                ),
                sheetShape,
            )
            .border(
                width = 0.9.dp,
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.24f), Color.White.copy(alpha = 0.05f)),
                ),
                shape = sheetShape,
            )
            .navigationBarsPadding(),
    ) {
        Spacer(Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .size(width = 40.dp, height = 4.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.28f)),
        )
        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "گالری",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CameraGlassIconButton(
                    icon = Icons.Default.FolderOpen,
                    contentDescription = "انتخابگر سیستم",
                    onClick = onPickSystemVisualMedia,
                    sizeDp = 38,
                )
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f)),
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "بستن گالری",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            VistaGlassPillButton(
                text = "همه",
                selected = selectedAlbumFilter == 0,
                accentColor = VistaBrandColors.ViuBlue,
                onClick = { onSelectAlbumFilter(0) },
            )
            VistaGlassPillButton(
                text = "عکس‌ها",
                selected = selectedAlbumFilter == 1,
                accentColor = VistaBrandColors.ViuBlue,
                onClick = { onSelectAlbumFilter(1) },
            )
            VistaGlassPillButton(
                text = "ویدیوها",
                selected = selectedAlbumFilter == 2,
                accentColor = VistaBrandColors.ViuBlue,
                onClick = { onSelectAlbumFilter(2) },
            )
        }

        Spacer(Modifier.height(12.dp))

        when {
            !hasMediaPermission -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 28.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        imageVector = Icons.Default.PhotoLibrary,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.55f),
                        modifier = Modifier.size(44.dp),
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "برای نمایش عکس‌ها و ویدیوهای گالری، دسترسی رسانه را مجاز کنید.",
                        color = Color.White.copy(alpha = 0.82f),
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(16.dp))
                    VistaGlassPillButton(
                        text = "اجازه دسترسی",
                        selected = true,
                        accentColor = VistaBrandColors.ViuBlue,
                        onClick = onRequestMediaPermission,
                    )
                    Spacer(Modifier.height(10.dp))
                    VistaGlassPillButton(
                        text = "انتخاب از فایل‌ها",
                        onClick = onPickSystemVisualMedia,
                    )
                }
            }
            items.isEmpty() && !isLoading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "موردی در گالری یافت نشد",
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 13.sp,
                    )
                }
            }
            else -> {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    items(items, key = { "${it.isVideo}-${it.id}" }) { media ->
                        Box(
                            modifier = Modifier
                                .aspectRatio(9f / 16f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF1A1D26))
                                .clickable { onMediaSelected(media.uri, media.isVideo) },
                        ) {
                            VistaLocalMediaThumbnailImage(
                                uri = media.uri,
                                isVideo = media.isVideo,
                                modifier = Modifier.fillMaxSize(),
                            )
                            if (media.isVideo) {
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(6.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xB8090B10))
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(12.dp),
                                    )
                                    val sec = (media.durationMs / 1000L).coerceAtLeast(0L)
                                    val txt = "%d:%02d".format(sec / 60L, sec % 60L).toPersianDigits()
                                    Text(
                                        text = txt,
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

internal fun resolveStoryMediaTimestampSec(dateAdded: Long, dateModified: Long): Long {
    val normAdded = if (dateAdded > 10_000_000_000L) dateAdded / 1000L else dateAdded.coerceAtLeast(0L)
    val normModified = if (dateModified > 10_000_000_000L) dateModified / 1000L else dateModified.coerceAtLeast(0L)
    return maxOf(normAdded, normModified)
}

internal suspend fun queryMergedGalleryMedia(
    context: Context,
    albumFilter: Int,
): List<StoryGalleryMediaItem> = withContext(Dispatchers.IO) {
    val items = ArrayList<StoryGalleryMediaItem>(200)
    val resolver = context.contentResolver

    if (albumFilter == 0 || albumFilter == 1) {
        runCatching {
            val imageContentUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
            } else {
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            }
            val projection = arrayOf(
                MediaStore.Images.Media._ID,
                MediaStore.Images.Media.DATE_ADDED,
                MediaStore.Images.Media.DATE_MODIFIED,
            )
            resolver.query(
                imageContentUri,
                projection,
                null,
                null,
                "${MediaStore.Images.Media.DATE_ADDED} DESC",
            )?.use { cursor ->
                val idCol = cursor.getColumnIndex(MediaStore.Images.Media._ID)
                if (idCol >= 0) {
                    val dateCol = cursor.getColumnIndex(MediaStore.Images.Media.DATE_ADDED)
                    val modCol = cursor.getColumnIndex(MediaStore.Images.Media.DATE_MODIFIED)
                    var count = 0
                    while (cursor.moveToNext() && count < 120) {
                        val id = cursor.getLong(idCol)
                        val dateSec = if (dateCol >= 0) cursor.getLong(dateCol) else 0L
                        val modSec = if (modCol >= 0) cursor.getLong(modCol) else 0L
                        val uri = ContentUris.withAppendedId(imageContentUri, id)
                        items += StoryGalleryMediaItem(
                            id = id,
                            uri = uri,
                            isVideo = false,
                            dateAddedSec = resolveStoryMediaTimestampSec(dateSec, modSec),
                        )
                        count++
                    }
                }
            }
        }
    }

    if (albumFilter == 0 || albumFilter == 2) {
        runCatching {
            val videoContentUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
            } else {
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            }
            val projection = arrayOf(
                MediaStore.Video.Media._ID,
                MediaStore.Video.Media.DURATION,
                MediaStore.Video.Media.DATE_ADDED,
                MediaStore.Video.Media.DATE_MODIFIED,
            )
            resolver.query(
                videoContentUri,
                projection,
                null,
                null,
                "${MediaStore.Video.Media.DATE_ADDED} DESC",
            )?.use { cursor ->
                val idCol = cursor.getColumnIndex(MediaStore.Video.Media._ID)
                if (idCol >= 0) {
                    val durCol = cursor.getColumnIndex(MediaStore.Video.Media.DURATION)
                    val dateCol = cursor.getColumnIndex(MediaStore.Video.Media.DATE_ADDED)
                    val modCol = cursor.getColumnIndex(MediaStore.Video.Media.DATE_MODIFIED)
                    var count = 0
                    while (cursor.moveToNext() && count < 180) {
                        val id = cursor.getLong(idCol)
                        val dur = if (durCol >= 0) runCatching { cursor.getLong(durCol) }.getOrDefault(0L) else 0L
                        val dateSec = if (dateCol >= 0) runCatching { cursor.getLong(dateCol) }.getOrDefault(0L) else 0L
                        val modSec = if (modCol >= 0) runCatching { cursor.getLong(modCol) }.getOrDefault(0L) else 0L
                        val uri = ContentUris.withAppendedId(videoContentUri, id)
                        items += StoryGalleryMediaItem(
                            id = id,
                            uri = uri,
                            isVideo = true,
                            durationMs = dur.coerceAtLeast(0L),
                            dateAddedSec = resolveStoryMediaTimestampSec(dateSec, modSec),
                        )
                        count++
                    }
                }
            }
        }
    }

    items.sortedByDescending { it.dateAddedSec }.take(200)
}
