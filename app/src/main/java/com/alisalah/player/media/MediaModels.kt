package com.alisalah.player.media

import com.alisalah.player.data.db.PlaybackHistoryEntity

data class MediaItemModel(
    val id: Long,
    val uri: String,
    val displayName: String,
    val titleWithoutExt: String,
    val extension: String,
    val folderPath: String,
    val folderName: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val dateModifiedSec: Long,
    val width: Int,
    val height: Int,
    val isAudio: Boolean,
    val mimeType: String,
    val parsedSeriesName: String? = null,
    val seasonNumber: Int? = null,
    val episodeNumber: Int? = null,
    val history: PlaybackHistoryEntity? = null,
    val filePath: String? = null
) {
    /** ملف تم العثور عليه عبر الروت ولا يستطيع التطبيق الوصول إليه مباشرة. */
    val isRootFile: Boolean get() = uri.startsWith(ROOT_URI_PREFIX)

    /** المسار الفعلي على الجهاز (لملفات MediaStore أو ملفات وضع الروت). */
    val localPath: String? get() = if (isRootFile) uri.removePrefix(ROOT_URI_PREFIX) else filePath

    val progressFraction: Float
        get() {
            val h = history ?: return 0f
            if (h.watched) return 1f
            if (durationMs <= 0L) return 0f
            return (h.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        }

    val isWatched: Boolean get() = history?.watched == true

    val episodeLabel: String?
        get() {
            val ep = episodeNumber ?: return null
            val s = seasonNumber
            return if (s != null) "م$s • ح$ep" else "حلقة $ep"
        }

    val resolutionLabel: String?
        get() {
            if (isAudio) return null
            val maxDim = maxOf(width, height)
            return when {
                maxDim >= 3800 -> "4K"
                maxDim >= 2500 -> "2K"
                maxDim >= 1900 -> "1080p"
                maxDim >= 1200 -> "720p"
                maxDim >= 800 -> "480p"
                maxDim > 0 -> "SD"
                else -> null
            }
        }

    companion object {
        const val ROOT_URI_PREFIX = "rootfile://"
    }
}

data class FolderGroup(
    val folderPath: String,
    val folderName: String,
    val items: List<MediaItemModel>,
    val totalDurationMs: Long,
    val watchedCount: Int,
    val previewUri: String
)

data class SeriesGroup(
    val key: String,
    val title: String,
    val folderPath: String,
    val episodes: List<MediaItemModel>,
    val watchedCount: Int,
    val nextEpisode: MediaItemModel,
    val previewUri: String,
    val lastPlayedAt: Long
)

data class TrackOption(
    val groupIndex: Int,
    val trackIndex: Int,
    val label: String,
    val language: String?,
    val mimeType: String?,
    val isSelected: Boolean
)
