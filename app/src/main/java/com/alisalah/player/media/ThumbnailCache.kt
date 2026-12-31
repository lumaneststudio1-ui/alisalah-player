package com.alisalah.player.media

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.util.LruCache
import android.util.Size
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object ThumbnailCache {
    private val cache = object : LruCache<String, Bitmap>(64) {
        override fun sizeOf(key: String, value: Bitmap): Int = 1
    }

    fun get(uri: String): Bitmap? = cache.get(uri)

    suspend fun load(context: Context, uriString: String, isAudio: Boolean): Bitmap? {
        cache.get(uriString)?.let { return it }
        if (isAudio) return null
        if (uriString.startsWith(MediaItemModel.ROOT_URI_PREFIX)) return null
        return withContext(Dispatchers.IO) {
            val bmp = runCatching {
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
            if (bmp != null) {
                cache.put(uriString, bmp)
            }
            bmp
        }
    }

    fun clear() {
        cache.evictAll()
    }
}
