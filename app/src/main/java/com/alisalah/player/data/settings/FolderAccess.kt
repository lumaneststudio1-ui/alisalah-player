package com.alisalah.player.data.settings

/**
 * قواعد الوصول للمجلدات: المخفي لا يظهر أبداً، والمحمي لا تظهر محتوياته
 * إلا بعد التحقق من هوية الجهاز خلال الجلسة الحالية.
 */
object FolderAccess {
    fun isContentAccessible(
        folderPath: String,
        hiddenFolders: Set<String>,
        lockedFolders: Set<String>,
        unlockedForSession: Set<String>
    ): Boolean {
        if (folderPath in hiddenFolders) return false
        if (folderPath !in lockedFolders) return true
        return folderPath in unlockedForSession
    }

    /** هل يظهر المجلد نفسه في تبويب المجلدات؟ (المجلد المخفي لا يظهر). */
    fun isFolderListed(folderPath: String, hiddenFolders: Set<String>): Boolean {
        return folderPath !in hiddenFolders
    }
}
