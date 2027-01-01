package com.alisalah.player.root

import android.content.Context
import com.alisalah.player.media.MediaItemModel
import com.alisalah.player.media.ThumbnailCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

data class RootCopyProgress(
    val fileName: String,
    val copiedBytes: Long,
    val totalBytes: Long
) {
    val fraction: Float
        get() = if (totalBytes > 0L) (copiedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else -1f
}

/**
 * كاش محلي لملفات الوسائط التي لا تُقرأ إلا عبر الروت (Android/data وAndroid/obb والمجلدات المخفية).
 */
object RootMediaCache {
    private const val DIR_NAME = "root_media"
    private const val THUMBS_DIR_NAME = "root_thumbs"

    private val _copyProgress = MutableStateFlow<RootCopyProgress?>(null)
    val copyProgress: StateFlow<RootCopyProgress?> = _copyProgress.asStateFlow()

    fun hash(value: String): String {
        val digest = MessageDigest.getInstance("SHA-1").digest(value.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { byte -> (byte.toInt() and 0xFF).toString(16).padStart(2, '0') }
    }

    private fun cacheDir(context: Context): File =
        File(context.cacheDir, DIR_NAME).apply { if (!exists()) mkdirs() }

    fun thumbsDir(context: Context): File =
        File(context.cacheDir, THUMBS_DIR_NAME).apply { if (!exists()) mkdirs() }

    fun thumbFileForPath(context: Context, path: String): File =
        File(thumbsDir(context), "${hash(path)}.jpg")

    private fun fileName(path: String): String {
        val ext = path.substringAfterLast('.', "").lowercase()
            .filter { it.isLetterOrDigit() }
            .take(8)
        val base = hash(path)
        return if (ext.isEmpty()) base else "$base.$ext"
    }

    fun existingFile(context: Context, path: String): File? {
        val file = File(cacheDir(context), fileName(path))
        return if (file.exists() && file.length() > 0L) file else null
    }

    fun cacheSizeBytes(context: Context): Long {
        val media = cacheDir(context).walkTopDown().filter { it.isFile }.sumOf { it.length() }
        val thumbs = thumbsDir(context).walkTopDown().filter { it.isFile }.sumOf { it.length() }
        return media + thumbs
    }

    suspend fun clearCache(context: Context): Long = withContext(Dispatchers.IO) {
        val freed = cacheSizeBytes(context)
        cacheDir(context).listFiles()?.forEach { runCatching { it.deleteRecursively() } }
        thumbsDir(context).listFiles()?.forEach { runCatching { it.deleteRecursively() } }
        ThumbnailCache.clear()
        freed
    }

    suspend fun preparePath(
        context: Context,
        path: String,
        expectedSize: Long = 0L,
        displayName: String? = null
    ): File? = withContext(Dispatchers.IO) {
        val dir = cacheDir(context)
        val dest = File(dir, fileName(path))
        if (dest.exists() && dest.length() > 0L &&
            (expectedSize <= 0L || dest.length() == expectedSize)
        ) {
            return@withContext dest
        }
        val label = displayName ?: path.substringAfterLast('/')
        _copyProgress.value = RootCopyProgress(label, 0L, expectedSize)
        try {
            val ok = RootShell.copyFileTo(
                sourcePath = path,
                destination = dest,
                expectedSize = expectedSize
            ) { copied, total ->
                _copyProgress.value = RootCopyProgress(label, copied, total)
            }
            if (!ok) return@withContext null
            trim(dir, keep = dest)
            // استخراج صورة مصغّرة محفوظة بشكل خفيف لعرضها لاحقاً في المكتبة
            ThumbnailCache.generateAndStoreRootThumb(context, path, dest)
            dest
        } finally {
            _copyProgress.value = null
        }
    }

    suspend fun prepare(context: Context, item: MediaItemModel): File? {
        if (!item.isRootFile) return null
        val path = item.localPath ?: return null
        return preparePath(context, path, item.sizeBytes, item.displayName)
    }

    private fun trim(dir: File, keep: File, maxFiles: Int = 6) {
        val files = dir.listFiles()
            ?.filter { it.isFile && it != keep }
            ?.sortedByDescending { it.lastModified() }
            ?: return
        val allowed = (maxFiles - 1).coerceAtLeast(0)
        files.drop(allowed).forEach { runCatching { it.delete() } }
    }
}
