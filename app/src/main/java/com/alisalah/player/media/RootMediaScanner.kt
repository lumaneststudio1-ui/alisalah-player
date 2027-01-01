package com.alisalah.player.media

import android.os.Environment
import com.alisalah.player.root.RootShell
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class RootScanResult(
    val videos: List<MediaItemModel>,
    val audio: List<MediaItemModel>
)

/**
 * فحص ملفات الوسائط في الأماكن التي يحجبها أندرويد عن التطبيقات العادية:
 * Android/data وAndroid/obb والمجلدات المخفية (أسماؤها تبدأ بنقطة).
 */
object RootMediaScanner {
    private val videoExts = listOf(
        "mp4", "mkv", "webm", "avi", "mov", "m4v", "3gp", "3g2", "ts", "m2ts",
        "flv", "wmv", "mpg", "mpeg", "ogv", "rmvb", "divx", "f4v"
    )
    private val audioExts = listOf(
        "mp3", "m4a", "aac", "flac", "wav", "ogg", "opus", "mka", "amr", "wma", "ape"
    )
    private val videoMimes = mapOf(
        "mp4" to "video/mp4", "m4v" to "video/mp4", "mov" to "video/quicktime",
        "mkv" to "video/x-matroska", "webm" to "video/webm", "avi" to "video/x-msvideo",
        "3gp" to "video/3gpp", "3g2" to "video/3gpp2", "ts" to "video/mp2t",
        "m2ts" to "video/mp2t", "flv" to "video/x-flv", "wmv" to "video/x-ms-wmv",
        "mpg" to "video/mpeg", "mpeg" to "video/mpeg", "ogv" to "video/ogg",
        "rmvb" to "video/vnd.rn-realvideo", "divx" to "video/divx", "f4v" to "video/mp4"
    )
    private val audioMimes = mapOf(
        "mp3" to "audio/mpeg", "m4a" to "audio/mp4", "aac" to "audio/aac",
        "flac" to "audio/flac", "wav" to "audio/wav", "ogg" to "audio/ogg",
        "opus" to "audio/ogg", "mka" to "audio/x-matroska", "amr" to "audio/amr",
        "wma" to "audio/x-ms-wma", "ape" to "audio/ape"
    )

    suspend fun scan(customFolders: Set<String> = emptySet()): RootScanResult? = withContext(Dispatchers.IO) {
        val base = runCatching { Environment.getExternalStorageDirectory().absolutePath }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
            ?: "/storage/emulated/0"

        val dirs = LinkedHashSet<String>()
        dirs.add("$base/Android/data")
        dirs.add("$base/Android/obb")
        customFolders.forEach { folder ->
            val clean = folder.trim().trimEnd('/')
            if (clean.startsWith("/")) dirs.add(clean)
        }

        val hidden = RootShell.run(
            "find ${RootShell.shellQuote(base)} -mindepth 1 -maxdepth 1 -type d -name '.*' 2>/dev/null",
            15_000L
        )
        if (hidden.stdout.isNotBlank()) {
            hidden.stdout.lineSequence()
                .map { it.trim() }
                .filter { it.isNotEmpty() && it.startsWith("/") && !it.endsWith("/.") && !it.endsWith("/..") }
                .forEach { dirs.add(it) }
        }

        val patterns = (videoExts + audioExts)
            .joinToString(" -o ") { "-iname '*.${it}'" }
        val command = "find ${dirs.joinToString(" ") { RootShell.shellQuote(it) }} " +
            "-type f \\( $patterns \\) -exec stat -c '%s|%Y|%n' {} + 2>/dev/null"
        val result = RootShell.run(command, 60_000L)
        if (result.exitCode != 0 && result.stdout.isBlank()) return@withContext null

        val videos = mutableListOf<MediaItemModel>()
        val audio = mutableListOf<MediaItemModel>()
        result.stdout.lineSequence().forEach { line ->
            val parts = line.split('|', limit = 3)
            if (parts.size != 3) return@forEach
            val size = parts[0].toLongOrNull() ?: return@forEach
            val dateModified = parts[1].toLongOrNull() ?: 0L
            val path = parts[2]
            if (size <= 0L || path.isBlank()) return@forEach
            val folderPath = path.substringBeforeLast('/', "")
            val name = path.substringAfterLast('/')
            if (folderPath.isBlank() || name.isBlank()) return@forEach
            val ext = name.substringAfterLast('.', "").lowercase()
            val isAudio = ext in audioExts
            val isVideo = ext in videoExts
            if (!isAudio && !isVideo) return@forEach
            val mime = (if (isAudio) audioMimes[ext] else videoMimes[ext])
                ?: if (isAudio) "audio/*" else "video/*"
            val dotIdx = name.lastIndexOf('.')
            val title = if (dotIdx > 0) name.substring(0, dotIdx) else name
            val folderName = folderPath.substringAfterLast('/').ifBlank { "التخزين الداخلي" }
            val parsed = SeriesParser.parse(title, folderName)
            val item = MediaItemModel(
                id = -(kotlin.math.abs(("root:$path").hashCode().toLong()) + 1L),
                uri = MediaItemModel.ROOT_URI_PREFIX + path,
                displayName = name,
                titleWithoutExt = title,
                extension = ext,
                folderPath = folderPath,
                folderName = folderName,
                durationMs = 0L,
                sizeBytes = size,
                dateModifiedSec = dateModified,
                width = 0,
                height = 0,
                isAudio = isAudio,
                mimeType = mime,
                parsedSeriesName = parsed?.seriesName,
                seasonNumber = parsed?.seasonNumber,
                episodeNumber = parsed?.episodeNumber,
                filePath = path
            )
            if (isAudio) audio.add(item) else videos.add(item)
        }
        RootScanResult(videos, audio)
    }
}
