package com.alisalah.player.media

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.alisalah.player.root.RootMediaCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * استخراج إطار معاينة من الفيديو عند زمن محدد، يُعرض داخل فقاعة السحب (نمط XPlayer).
 */
object VideoFramePreview {
    private const val PREVIEW_WIDTH = 320

    suspend fun frame(context: Context, uriString: String, timeMs: Long): ImageBitmap? =
        withContext(Dispatchers.IO) {
            val bitmap = runCatching {
                val retriever = MediaMetadataRetriever()
                try {
                    val uri = Uri.parse(uriString)
                    if (uriString.startsWith(MediaItemModel.ROOT_URI_PREFIX)) {
                        val path = uriString.removePrefix(MediaItemModel.ROOT_URI_PREFIX)
                        val cached = RootMediaCache.existingFile(context, path) ?: return@withContext null
                        retriever.setDataSource(cached.absolutePath)
                    } else if (uriString.startsWith("http://") || uriString.startsWith("https://")) {
                        return@withContext null
                    } else if (uri.scheme.isNullOrEmpty() || uri.scheme == "file") {
                        retriever.setDataSource(uri.path ?: uriString)
                    } else {
                        retriever.setDataSource(context, uri)
                    }
                    retriever.getFrameAtTime(
                        timeMs.coerceAtLeast(0L) * 1000L,
                        MediaMetadataRetriever.OPTION_CLOSEST_SYNC
                    )
                } finally {
                    runCatching { retriever.release() }
                }
            }.getOrNull() ?: return@withContext null

            val targetHeight = (PREVIEW_WIDTH.toFloat() * bitmap.height / bitmap.width.coerceAtLeast(1))
                .toInt()
                .coerceIn(1, 320)
            val scaled = runCatching {
                Bitmap.createScaledBitmap(bitmap, PREVIEW_WIDTH, targetHeight, true)
            }.getOrNull() ?: bitmap
            if (scaled !== bitmap) {
                runCatching { bitmap.recycle() }
            }
            scaled.asImageBitmap()
        }
}
