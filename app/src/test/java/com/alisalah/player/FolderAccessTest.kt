package com.alisalah.player

import com.alisalah.player.data.settings.FolderAccess
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FolderAccessTest {
    private val hidden = setOf("/sdcard/Private")
    private val locked = setOf("/sdcard/Series", "/sdcard/Private")

    @Test
    fun hiddenFoldersAreNeverAccessibleEvenIfUnlocked() {
        assertFalse(
            FolderAccess.isContentAccessible("/sdcard/Private", hidden, locked, setOf("/sdcard/Private"))
        )
        assertFalse(FolderAccess.isFolderListed("/sdcard/Private", hidden))
    }

    @Test
    fun normalFoldersAreAccessibleWithoutUnlock() {
        assertTrue(FolderAccess.isContentAccessible("/sdcard/Movies", hidden, locked, emptySet()))
        assertTrue(FolderAccess.isFolderListed("/sdcard/Movies", hidden))
    }

    @Test
    fun lockedFoldersRequireSessionUnlock() {
        assertFalse(FolderAccess.isContentAccessible("/sdcard/Series", hidden, locked, emptySet()))
        assertTrue(
            FolderAccess.isContentAccessible("/sdcard/Series", hidden, locked, setOf("/sdcard/Series"))
        )
    }

    @Test
    fun lockedFolderStaysListedSoUserCanUnlockIt() {
        assertTrue(FolderAccess.isFolderListed("/sdcard/Series", hidden))
    }
}
