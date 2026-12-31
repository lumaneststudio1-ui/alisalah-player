package com.alisalah.player.root

import android.content.Context
import com.alisalah.player.media.MediaItemModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

/**
 * كاش محلي لملفات الوسائط التي لا تُقرأ إلا عبر الروت (Android/data وAndroid/obb والمجلدات المخفية).
 */
object RootMediaCache {
    private const val DIR_NAME = "root_media"

    private fun hash(value: String): String {
        val digest = MessageDigest.getInstance("SHA-1").digest(value.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { byte -> (byte.toInt() and 0xFF).toString(16).padStart(2, '0') }
    }

    private fun cacheDir(context: Context): File =
        File(context.cacheDir, DIR_NAME).apply { if (!exists()) mkdirs() }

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

    suspend fun preparePath(context: Context, path: String, expectedSize: Long = 0L): File? =
        withContext(Dispatchers.IO) {
            val dir = cacheDir(context)
            val dest = File(dir, fileName(path))
            if (dest.exists() && dest.length() > 0L &&
                (expectedSize <= 0L || dest.length() == expectedSize)
            ) {
                return@withContext dest
            }
            val ok = RootShell.copyFileTo(path, dest)
            if (!ok) return@withContext null
            trim(dir, keep = dest)
            dest
        }

    suspend fun prepare(context: Context, item: MediaItemModel): File? {
        if (!item.isRootFile) return null
        val path = item.localPath ?: return null
        return preparePath(context, path, item.sizeBytes)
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
