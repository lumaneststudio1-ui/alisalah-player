package com.alisalah.player.media

import java.util.Locale

data class ParsedEpisode(
    val seriesName: String,
    val seasonNumber: Int?,
    val episodeNumber: Int?
)

object SeriesParser {
    private val sxeRegex = Regex(
        """^(.+?)[\s._\-–—\[(]*[sS](\d{1,2})[\s._\-]*[eE](\d{1,4})\b"""
    )
    private val xRegex = Regex(
        """^(.+?)[\s._\-–—\[(]+(\d{1,2})[xX](\d{1,4})\b"""
    )
    private val epWordRegex = Regex(
        """^(.+?)[\s._\-–—\[(]+(?:ep|episode|e|حلقة|الحلقة|ح)[\s._\-]*(\d{1,4})\b""",
        RegexOption.IGNORE_CASE
    )
    private val arPrefixRegex = Regex(
        """^(?:حلقة|الحلقة)[\s._\-]*(\d{1,4})[\s._\-–—:]+(.+)$"""
    )
    private val dashNumberRegex = Regex(
        """^(.+?)[\s]*[-–—][\s]*(\d{1,4})(?:[\s._\-–—(\[]|$)"""
    )
    private val trailingNumberRegex = Regex(
        """^(.+?)[\s._]+(\d{1,3})$"""
    )
    private val bracketNoiseRegex = Regex("""\[[^\]]*\]|\([^)]*\)""")
    private val qualityNoiseRegex = Regex(
        """\b(2160p|1080p|720p|480p|360p|4k|uhd|hdr|x264|x265|hevc|h264|h265|av1|aac|ac3|eac3|dts|web-?dl|webrip|bluray|bdrip|remux|10bit|8bit|sub|dub|ar|eng|multi)\b.*$""",
        RegexOption.IGNORE_CASE
    )

    private val genericFolderNames = setOf(
        "download", "downloads", "dcim", "camera", "movies", "video", "videos",
        "whatsapp video", "telegram", "telegram video", "screenrecorder", "screenshots",
        "bluetooth", "received", "media", "storage", "0", ""
    )

    fun parse(titleWithoutExt: String, folderName: String): ParsedEpisode? {
        val cleanedInput = titleWithoutExt.replace('_', ' ').trim()
        if (cleanedInput.isBlank()) return null

        sxeRegex.find(cleanedInput)?.let { match ->
            val rawName = cleanSeriesName(match.groupValues[1])
            val season = match.groupValues[2].toIntOrNull()
            val ep = match.groupValues[3].toIntOrNull()
            val name = rawName.ifBlank { fallbackFolderName(folderName) }
            if (name.isNotBlank() && ep != null) {
                return ParsedEpisode(name, season, ep)
            }
        }

        xRegex.find(cleanedInput)?.let { match ->
            val rawName = cleanSeriesName(match.groupValues[1])
            val season = match.groupValues[2].toIntOrNull()
            val ep = match.groupValues[3].toIntOrNull()
            val name = rawName.ifBlank { fallbackFolderName(folderName) }
            if (name.isNotBlank() && ep != null) {
                return ParsedEpisode(name, season, ep)
            }
        }

        arPrefixRegex.find(cleanedInput)?.let { match ->
            val ep = match.groupValues[1].toIntOrNull()
            val name = cleanSeriesName(match.groupValues[2]).ifBlank { fallbackFolderName(folderName) }
            if (name.isNotBlank() && ep != null) {
                return ParsedEpisode(name, null, ep)
            }
        }

        epWordRegex.find(cleanedInput)?.let { match ->
            val rawName = cleanSeriesName(match.groupValues[1])
            val ep = match.groupValues[2].toIntOrNull()
            val name = rawName.ifBlank { fallbackFolderName(folderName) }
            if (name.isNotBlank() && ep != null) {
                return ParsedEpisode(name, null, ep)
            }
        }

        dashNumberRegex.find(cleanedInput)?.let { match ->
            val rawName = cleanSeriesName(match.groupValues[1])
            val ep = match.groupValues[2].toIntOrNull()
            if (rawName.length >= 2 && ep != null && ep !in 1950..2035) {
                return ParsedEpisode(rawName, null, ep)
            }
        }

        trailingNumberRegex.find(cleanedInput)?.let { match ->
            val rawName = cleanSeriesName(match.groupValues[1])
            val ep = match.groupValues[2].toIntOrNull()
            if (rawName.length >= 2 && ep != null && !isGenericFolder(folderName)) {
                return ParsedEpisode(rawName, null, ep)
            }
        }

        // Fallback: if just "01", "12", "الحلقة 5" inside a dedicated series folder
        val bareNumber = cleanedInput.removePrefix("0").trim().toIntOrNull()
        if (bareNumber != null && !isGenericFolder(folderName)) {
            return ParsedEpisode(folderName.trim(), null, bareNumber)
        }

        return null
    }

    fun buildSeriesGroups(videos: List<MediaItemModel>): List<SeriesGroup> {
        val buckets = mutableMapOf<String, MutableList<MediaItemModel>>()

        for (item in videos) {
            val seriesTitle = item.parsedSeriesName?.trim()?.takeIf { it.isNotBlank() }
                ?: if (!isGenericFolder(item.folderName)) item.folderName.trim() else continue
            val key = "${item.folderPath}|${seriesTitle.lowercase(Locale.ROOT)}"
            buckets.getOrPut(key) { mutableListOf() }.add(item)
        }

        return buckets.entries
            .filter { (_, items) ->
                items.size >= 2 || items.any { it.episodeNumber != null }
            }
            .map { (key, rawItems) ->
                val sorted = rawItems.sortedWith(
                    compareBy<MediaItemModel>(
                        { it.seasonNumber ?: 0 },
                        { it.episodeNumber ?: Int.MAX_VALUE }
                    ).thenComparator { a, b -> naturalCompare(a.displayName, b.displayName) }
                )
                val title = sorted.first().parsedSeriesName?.takeIf { it.isNotBlank() }
                    ?: sorted.first().folderName
                val watchedCount = sorted.count { it.isWatched }
                val lastPlayed = sorted.maxOfOrNull { it.history?.lastPlayedAt ?: 0L } ?: 0L
                val inProgress = sorted
                    .filter { (it.history?.positionMs ?: 0L) > 3000L && !it.isWatched }
                    .maxByOrNull { it.history?.lastPlayedAt ?: 0L }
                val nextEpisode = inProgress
                    ?: sorted.firstOrNull { !it.isWatched }
                    ?: sorted.first()

                SeriesGroup(
                    key = key,
                    title = title,
                    folderPath = sorted.first().folderPath,
                    episodes = sorted,
                    watchedCount = watchedCount,
                    nextEpisode = nextEpisode,
                    previewUri = nextEpisode.uri,
                    lastPlayedAt = lastPlayed
                )
            }
            .sortedWith(
                compareByDescending<SeriesGroup> { it.lastPlayedAt }
                    .thenComparator { a, b -> naturalCompare(a.title, b.title) }
            )
    }

    fun cleanSeriesName(raw: String): String {
        return raw
            .replace(bracketNoiseRegex, " ")
            .replace(qualityNoiseRegex, " ")
            .replace(Regex("""[._]+"""), " ")
            .replace(Regex("""[\s\-–—:]+$"""), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    private fun isGenericFolder(folderName: String): Boolean {
        return folderName.trim().lowercase(Locale.ROOT) in genericFolderNames
    }

    private fun fallbackFolderName(folderName: String): String {
        return if (isGenericFolder(folderName)) "" else folderName.trim()
    }

    fun naturalCompare(a: String, b: String): Int {
        var i = 0
        var j = 0
        val la = a.length
        val lb = b.length
        while (i < la && j < lb) {
            val ca = a[i]
            val cb = b[j]
            if (ca.isDigit() && cb.isDigit()) {
                var ia = i
                var ib = j
                while (ia < la && a[ia] == '0') ia++
                while (ib < lb && b[ib] == '0') ib++
                var ea = ia
                var eb = ib
                while (ea < la && a[ea].isDigit()) ea++
                while (eb < lb && b[eb].isDigit()) eb++
                val lenA = ea - ia
                val lenB = eb - ib
                if (lenA != lenB) return lenA - lenB
                for (k in 0 until lenA) {
                    val diff = a[ia + k] - b[ib + k]
                    if (diff != 0) return diff
                }
                i = ea
                j = eb
            } else {
                val diff = ca.lowercaseChar() - cb.lowercaseChar()
                if (diff != 0) return diff
                i++
                j++
            }
        }
        return la - lb
    }
}
