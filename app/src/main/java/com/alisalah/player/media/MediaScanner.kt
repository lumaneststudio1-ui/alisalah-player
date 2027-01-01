package com.alisalah.player.media

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MediaScanner(private val context: Context) {
    @Volatile
    private var rootCacheAt = 0L
    @Volatile
    private var rootCache: RootScanResult? = null

    @Volatile
    private var rootCacheKey: Set<String> = emptySet()

    suspend fun scanVideos(
        rootEnabled: Boolean = false,
        customRootFolders: Set<String> = emptySet()
    ): List<MediaItemModel> {
        val base = queryVideos()
        if (!rootEnabled) return base
        return mergeWithRoot(base, getRootScan(customRootFolders)?.videos.orEmpty())
    }

    suspend fun scanAudio(
        rootEnabled: Boolean = false,
        customRootFolders: Set<String> = emptySet()
    ): List<MediaItemModel> {
        val base = queryAudio()
        if (!rootEnabled) return base
        return mergeWithRoot(base, getRootScan(customRootFolders)?.audio.orEmpty())
    }

    private suspend fun getRootScan(customRootFolders: Set<String>): RootScanResult? {
        val now = System.currentTimeMillis()
        rootCache?.let { cached ->
            if (now - rootCacheAt < 3_000L && rootCacheKey == customRootFolders) return cached
        }
        val result = RootMediaScanner.scan(customRootFolders) ?: return null
        rootCache = result
        rootCacheKey = customRootFolders
        rootCacheAt = System.currentTimeMillis()
        return result
    }

    private fun mergeWithRoot(
        base: List<MediaItemModel>,
        extra: List<MediaItemModel>
    ): List<MediaItemModel> {
        if (extra.isEmpty()) return base
        val seen = HashSet<String>()
        base.forEach { item ->
            item.filePath?.let { seen.add(it) }
            seen.add(item.uri)
        }
        val merged = base.toMutableList()
        for (item in extra) {
            val fileKey = item.filePath ?: item.uri
            if (!seen.contains(fileKey) && seen.add(fileKey) && seen.add(item.uri)) {
                merged.add(item)
            }
        }
        return merged
    }

    private suspend fun queryVideos(): List<MediaItemModel> = withContext(Dispatchers.IO) {
        val result = mutableListOf<MediaItemModel>()
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        }

        val projection = buildList {
            add(MediaStore.Video.Media._ID)
            add(MediaStore.Video.Media.DISPLAY_NAME)
            add(MediaStore.Video.Media.DURATION)
            add(MediaStore.Video.Media.SIZE)
            add(MediaStore.Video.Media.DATE_MODIFIED)
            add(MediaStore.Video.Media.WIDTH)
            add(MediaStore.Video.Media.HEIGHT)
            add(MediaStore.Video.Media.MIME_TYPE)
            @Suppress("DEPRECATION")
            add(MediaStore.Video.Media.DATA)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Video.Media.RELATIVE_PATH)
            }
        }.toTypedArray()

        runCatching {
            context.contentResolver.query(
                collection,
                projection,
                null,
                null,
                "${MediaStore.Video.Media.DATE_MODIFIED} DESC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                val durCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_MODIFIED)
                val wCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.WIDTH)
                val hCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.HEIGHT)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.MIME_TYPE)
                @Suppress("DEPRECATION")
                val dataCol = cursor.getColumnIndex(MediaStore.Video.Media.DATA)
                val relCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Video.Media.RELATIVE_PATH)
                } else -1

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val displayName = cursor.getString(nameCol) ?: "فيديو $id"
                    val uri = ContentUris.withAppendedId(collection, id).toString()
                    val duration = cursor.getLong(durCol).coerceAtLeast(0L)
                    val size = cursor.getLong(sizeCol).coerceAtLeast(0L)
                    val dateMod = cursor.getLong(dateCol).coerceAtLeast(0L)
                    val width = cursor.getInt(wCol).coerceAtLeast(0)
                    val height = cursor.getInt(hCol).coerceAtLeast(0)
                    val mime = cursor.getString(mimeCol) ?: "video/*"
                    val dataPath = if (dataCol >= 0) cursor.getString(dataCol) else null
                    val relPath = if (relCol >= 0) cursor.getString(relCol) else null

                    val folderPath = extractFolderPath(dataPath, relPath)
                    val folderName = extractFolderName(folderPath)
                    val dotIdx = displayName.lastIndexOf('.')
                    val titleWithoutExt = if (dotIdx > 0) displayName.substring(0, dotIdx) else displayName
                    val ext = if (dotIdx > 0) displayName.substring(dotIdx + 1).lowercase() else ""
                    val parsed = SeriesParser.parse(titleWithoutExt, folderName)

                    result.add(
                        MediaItemModel(
                            id = id,
                            uri = uri,
                            displayName = displayName,
                            titleWithoutExt = titleWithoutExt,
                            extension = ext,
                            folderPath = folderPath,
                            folderName = folderName,
                            durationMs = duration,
                            sizeBytes = size,
                            dateModifiedSec = dateMod,
                            width = width,
                            height = height,
                            isAudio = false,
                            mimeType = mime,
                            parsedSeriesName = parsed?.seriesName,
                            seasonNumber = parsed?.seasonNumber,
                            episodeNumber = parsed?.episodeNumber,
                            filePath = dataPath
                        )
                    )
                }
            }
        }
        result
    }

    private suspend fun queryAudio(): List<MediaItemModel> = withContext(Dispatchers.IO) {
        val result = mutableListOf<MediaItemModel>()
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        val projection = buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.DISPLAY_NAME)
            add(MediaStore.Audio.Media.DURATION)
            add(MediaStore.Audio.Media.SIZE)
            add(MediaStore.Audio.Media.DATE_MODIFIED)
            add(MediaStore.Audio.Media.MIME_TYPE)
            @Suppress("DEPRECATION")
            add(MediaStore.Audio.Media.DATA)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Audio.Media.RELATIVE_PATH)
            }
        }.toTypedArray()

        runCatching {
            context.contentResolver.query(
                collection,
                projection,
                "${MediaStore.Audio.Media.DURATION} > 1000",
                null,
                "${MediaStore.Audio.Media.DATE_MODIFIED} DESC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
                val durCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_MODIFIED)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
                @Suppress("DEPRECATION")
                val dataCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
                val relCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
                } else -1

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val displayName = cursor.getString(nameCol) ?: "صوت $id"
                    val uri = ContentUris.withAppendedId(collection, id).toString()
                    val duration = cursor.getLong(durCol).coerceAtLeast(0L)
                    val size = cursor.getLong(sizeCol).coerceAtLeast(0L)
                    val dateMod = cursor.getLong(dateCol).coerceAtLeast(0L)
                    val mime = cursor.getString(mimeCol) ?: "audio/*"
                    val dataPath = if (dataCol >= 0) cursor.getString(dataCol) else null
                    val relPath = if (relCol >= 0) cursor.getString(relCol) else null

                    val folderPath = extractFolderPath(dataPath, relPath)
                    val folderName = extractFolderName(folderPath)
                    val dotIdx = displayName.lastIndexOf('.')
                    val titleWithoutExt = if (dotIdx > 0) displayName.substring(0, dotIdx) else displayName
                    val ext = if (dotIdx > 0) displayName.substring(dotIdx + 1).lowercase() else ""

                    result.add(
                        MediaItemModel(
                            id = id,
                            uri = uri,
                            displayName = displayName,
                            titleWithoutExt = titleWithoutExt,
                            extension = ext,
                            folderPath = folderPath,
                            folderName = folderName,
                            durationMs = duration,
                            sizeBytes = size,
                            dateModifiedSec = dateMod,
                            width = 0,
                            height = 0,
                            isAudio = true,
                            mimeType = mime,
                            filePath = dataPath
                        )
                    )
                }
            }
        }
        result
    }

    private fun extractFolderPath(dataPath: String?, relPath: String?): String {
        if (!dataPath.isNullOrBlank()) {
            val parent = File(dataPath).parent
            if (!parent.isNullOrBlank()) return parent
        }
        return relPath?.trimEnd('/') ?: "عام"
    }

    private fun extractFolderName(folderPath: String): String {
        val clean = folderPath.trimEnd('/')
        val name = clean.substringAfterLast('/')
        return name.ifBlank { "التخزين الداخلي" }
    }
}
