package com.wiserebuild.app.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.wiserebuild.app.data.StorageHelper
import com.wiserebuild.app.model.ZipEntryInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The archive as a grid instead of rows: one tile per file, coloured by what it is, with real
 * thumbnails for images. The list view answers "what is in this folder"; this answers "what is
 * in this archive" in one screen, which is the question people ask before a 6 GB extraction.
 *
 * Tiles are capped so the grid stays responsive on archives with tens of thousands of entries,
 * and thumbnails load only for tiles that are composed, only for images, only under
 * [THUMBNAIL_MAX_BYTES].
 */
@Composable
fun ArchiveXRaySheet(
    archiveName: String,
    entries: List<ZipEntryInfo>,
    onEntryClick: (ZipEntryInfo) -> Unit,
    onDismiss: () -> Unit,
    loadThumbnail: suspend (ZipEntryInfo) -> ByteArray?
) {
    val files = entries.filter { !it.isDirectory }
    val visible = files.take(MAX_TILES)
    val stats = entries.groupBy { typeOf(it) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .fillMaxHeight(0.92f)
                .testTag("archive_xray_sheet"),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 8.dp, top = 16.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "X-ray",
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = archiveName,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (type in EntryType.entries) {
                        val count = stats[type]?.size ?: 0
                        if (count == 0) continue
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = tileColor(type).copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = "$count ${type.label}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                LazyVerticalGrid(
                    columns = GridCells.Adaptive(86.dp),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(visible, key = { it.path }) { entry ->
                        val type = typeOf(entry)
                        val thumb by produceState<ImageBitmap?>(initialValue = null, key1 = entry.path) {
                            if (type == EntryType.IMAGE && entry.uncompressedSize in 1..THUMBNAIL_MAX_BYTES) {
                                val bytes = withContext(Dispatchers.IO) {
                                    runCatching { loadThumbnail(entry) }.getOrNull()
                                }
                                if (bytes != null) {
                                    value = withContext(Dispatchers.Default) {
                                        runCatching {
                                            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                                        }.getOrNull()
                                    }
                                }
                            }
                        }

                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(tileColor(type).copy(alpha = 0.16f))
                                .clickable { onEntryClick(entry) }
                                .padding(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(tileColor(type).copy(alpha = 0.22f)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (thumb != null) {
                                    androidx.compose.foundation.Image(
                                        bitmap = thumb!!,
                                        contentDescription = entry.name,
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                    )
                                } else {
                                    Icon(
                                        imageVector = iconFor(type),
                                        contentDescription = null,
                                        tint = tileColor(type),
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(5.dp))
                            Text(
                                text = entry.name,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = StorageHelper.formatBytes(entry.uncompressedSize),
                                fontSize = 9.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }

                if (files.size > MAX_TILES) {
                    Text(
                        text = "Showing the first $MAX_TILES of ${files.size} files",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                    )
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

private const val MAX_TILES = 600
private const val THUMBNAIL_MAX_BYTES = 4L * 1024 * 1024

private enum class EntryType(val label: String) {
    IMAGE("image"),
    VIDEO("video"),
    AUDIO("audio"),
    ARCHIVE("archive"),
    DOCUMENT("doc"),
    OTHER("other")
}

private fun typeOf(entry: ZipEntryInfo): EntryType {
    if (entry.isDirectory) return EntryType.OTHER
    val ext = entry.name.substringAfterLast('.', "").lowercase()
    return when (ext) {
        "png", "jpg", "jpeg", "webp", "gif", "bmp", "heic", "heif", "avif" -> EntryType.IMAGE
        "mp4", "mkv", "webm", "avi", "mov", "3gp", "m4v" -> EntryType.VIDEO
        "mp3", "m4a", "flac", "wav", "ogg", "opus", "aac" -> EntryType.AUDIO
        "zip", "apk", "jar", "7z", "tar", "gz", "tgz", "rar" -> EntryType.ARCHIVE
        "txt", "md", "json", "xml", "csv", "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx",
        "html", "css", "js", "kt", "java", "py", "sh", "log" -> EntryType.DOCUMENT
        else -> EntryType.OTHER
    }
}

private fun iconFor(type: EntryType): ImageVector = when (type) {
    EntryType.IMAGE -> Icons.Default.Image
    EntryType.VIDEO -> Icons.Default.Movie
    EntryType.AUDIO -> Icons.Default.MusicNote
    EntryType.ARCHIVE -> Icons.Default.Archive
    EntryType.DOCUMENT -> Icons.Default.Description
    EntryType.OTHER -> Icons.Default.Folder
}

@Composable
private fun tileColor(type: EntryType) = when (type) {
    EntryType.IMAGE -> MaterialTheme.colorScheme.tertiary
    EntryType.VIDEO -> MaterialTheme.colorScheme.primary
    EntryType.AUDIO -> MaterialTheme.colorScheme.secondary
    EntryType.ARCHIVE -> MaterialTheme.colorScheme.error
    EntryType.DOCUMENT -> MaterialTheme.colorScheme.onSurfaceVariant
    EntryType.OTHER -> MaterialTheme.colorScheme.outline
}
