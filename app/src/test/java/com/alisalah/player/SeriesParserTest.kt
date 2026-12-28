package com.alisalah.player

import com.alisalah.player.media.MediaItemModel
import com.alisalah.player.media.SeriesParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SeriesParserTest {
    @Test
    fun parsesSeasonAndEpisodePattern() {
        val parsed = SeriesParser.parse("Breaking.Bad.S02E07.1080p.WEB-DL.x265", "Downloads")
        assertNotNull(parsed)
        assertEquals("Breaking Bad", parsed?.seriesName)
        assertEquals(2, parsed?.seasonNumber)
        assertEquals(7, parsed?.episodeNumber)
    }

    @Test
    fun parsesAnimeDashNumberPattern() {
        val parsed = SeriesParser.parse("One Piece - 1024 [1080p]", "Anime")
        assertNotNull(parsed)
        assertEquals("One Piece", parsed?.seriesName)
        assertEquals(1024, parsed?.episodeNumber)
    }

    @Test
    fun parsesArabicEpisodePrefixPattern() {
        val parsed = SeriesParser.parse("الحلقة 05 - اسم المسلسل", "Downloads")
        assertNotNull(parsed)
        assertEquals(5, parsed?.episodeNumber)
        assertEquals("اسم المسلسل", parsed?.seriesName)
    }

    @Test
    fun naturalSortOrdersNumericEpisodesProperly() {
        val list = listOf("Ep 10.mkv", "Ep 2.mkv", "Ep 1.mkv", "Ep 20.mkv")
        val sorted = list.sortedWith { a, b -> SeriesParser.naturalCompare(a, b) }
        assertEquals(listOf("Ep 1.mkv", "Ep 2.mkv", "Ep 10.mkv", "Ep 20.mkv"), sorted)
    }

    @Test
    fun buildsSeriesGroupsAndSortsEpisodes() {
        val ep10 = dummyVideo(1, "Show.S01E10.mkv", "/storage/Shows", "Shows", "Show", 1, 10)
        val ep2 = dummyVideo(2, "Show.S01E02.mkv", "/storage/Shows", "Shows", "Show", 1, 2)
        val groups = SeriesParser.buildSeriesGroups(listOf(ep10, ep2))
        assertEquals(1, groups.size)
        assertEquals("Show", groups[0].title)
        assertEquals(listOf(2L, 1L), groups[0].episodes.map { it.id })
        assertTrue(groups[0].nextEpisode.id == 2L)
    }

    private fun dummyVideo(
        id: Long,
        displayName: String,
        folderPath: String,
        folderName: String,
        seriesName: String,
        season: Int,
        ep: Int
    ) = MediaItemModel(
        id = id,
        uri = "content://media/$id",
        displayName = displayName,
        titleWithoutExt = displayName.substringBeforeLast('.'),
        extension = "mkv",
        folderPath = folderPath,
        folderName = folderName,
        durationMs = 1_500_000L,
        sizeBytes = 500_000_000L,
        dateModifiedSec = 100L,
        width = 1920,
        height = 1080,
        isAudio = false,
        mimeType = "video/x-matroska",
        parsedSeriesName = seriesName,
        seasonNumber = season,
        episodeNumber = ep
    )
}
