package com.alisalah.player

import com.alisalah.player.media.FileTransferMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FileTransferMathTest {
    @Test
    fun blocksCopyingFolderIntoItselfOrSubfolder() {
        assertTrue(FileTransferMath.isInvalidFolderDestination("/sdcard/Movies", "/sdcard/Movies"))
        assertTrue(FileTransferMath.isInvalidFolderDestination("/sdcard/Movies", "/sdcard/Movies/"))
        assertTrue(FileTransferMath.isInvalidFolderDestination("/sdcard/Movies", "/sdcard/Movies/Sub"))
        assertFalse(FileTransferMath.isInvalidFolderDestination("/sdcard/Movies", "/sdcard/Movies2"))
        assertFalse(FileTransferMath.isInvalidFolderDestination("/sdcard/Movies", "/sdcard/Download"))
    }

    @Test
    fun detectsSameParentDirectory() {
        assertTrue(FileTransferMath.isSameParent("/sdcard/Movies/a.mp4", "/sdcard/Movies"))
        assertTrue(FileTransferMath.isSameParent("/sdcard/Movies/a.mp4", "/sdcard/Movies/"))
        assertFalse(FileTransferMath.isSameParent("/sdcard/Movies/a.mp4", "/sdcard/Download"))
    }

    @Test
    fun generatesUniqueNonOverwritingNames() {
        val existing = setOf("ep1.mkv", "ep1 (1).mkv", "Folder")
        assertEquals("ep1 (2).mkv", FileTransferMath.uniqueFileName("ep1.mkv") { it in existing })
        assertEquals("Folder (1)", FileTransferMath.uniqueFileName("Folder") { it in existing })
        assertEquals("fresh.mp4", FileTransferMath.uniqueFileName("fresh.mp4") { it in existing })
    }

    @Test
    fun convertsPathToMediaStoreRelativePath() {
        assertEquals(
            "Movies/Series/",
            FileTransferMath.toRelativePath("/storage/emulated/0/Movies/Series")
        )
        assertNull(FileTransferMath.toRelativePath("/data/local/tmp"))
    }
}
