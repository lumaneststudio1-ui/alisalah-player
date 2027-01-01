package com.alisalah.player.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.util.LruCache
import android.util.Size
import com.alisalah.player.root.RootMediaCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object ThumbnailCache {
    private val cache = object : LruCache<String, Bitmap>(64) {
        override fun sizeOf(key: String, value: Bitmap): Int = 1
    }

    fun get(uri: String): Bitmap? = cache.get(uri)

    suspend fun load(context: Context, uriString: String, isAudio: Boolean): Bitmap? {
        cache.get(uriString)?.let { return it }
        if (isAudio) return null
        return withContext(Dispatchers.IO) {
            val bmp = if (uriString.startsWith(MediaItemModel.ROOT_URI_PREFIX)) {
                loadRootThumbnail(context, uriString.removePrefix(MediaItemModel.ROOT_URI_PREFIX))
            } else if (uriString.startsWith("http://") || uriString.startsWith("https://")) {
                null
            } else {
                runCatching {
                    val uri = Uri.parse(uriString)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        context.contentResolver.loadThumbnail(uri, Size(320, 180), null)
                    } else {
                        val retriever = MediaMetadataRetriever()
                        try {
                            retriever.setDataSource(context, uri)
                            retriever.getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                        } finally {
                            retriever.release()
                        }
                    }
                }.getOrNull()
            }
            if (bmp != null) {
                cache.put(uriString, bmp)
            }
            bmp
        }
    }

    private fun loadRootThumbnail(context: Context, path: String): Bitmap? {
        val thumbFile = RootMediaCache.thumbFileForPath(context, path)
        if (thumbFile.exists() && thumbFile.length() > 0L) {
            runCatching { BitmapFactory.decodeFile(thumbFile.absolutePath) }.getOrNull()?.let { return it }
        }
        val cachedVideo = RootMediaCache.existingFile(context, path) ?: return null
        return generateAndStoreRootThumb(context, path, cachedVideo)
    }

    fun generateAndStoreRootThumb(context: Context, path: String, videoFile: File): Bitmap? {
        val thumbFile = RootMediaCache.thumbFileForPath(context, path)
        val raw = runCatching {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(videoFile.absolutePath)
                retriever.getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    ?: retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            } finally {
                runCatching { retriever.release() }
            }
        }.getOrNull() ?: return null
        val targetW = 320
        val targetH = (targetW.toFloat() * raw.height / raw.width.coerceAtLeast(1)).toInt().coerceIn(1, 240)
        val scaled = runCatching { Bitmap.createScaledBitmap(raw, targetW, targetH, true) }.getOrNull() ?: raw
        if (scaled !== raw) runCatching { raw.recycle() }
        runCatching {
            thumbFile.parentFile?.mkdirs()
            thumbFile.outputStream().use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 80, out)
            }
        }
        cache.put(MediaItemModel.ROOT_URI_PREFIX + path, scaled)
        return scaled
    }

    fun clear() {
        cache.evictAll()
    }
}
