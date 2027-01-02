package com.alisalah.player.media

/**
 * دوال نقية لحسابات النسخ والقص ومنع الكتابة فوق الملفات أو نقل مجلد داخل نفسه.
 */
object FileTransferMath {
    private fun normalize(path: String): String {
        val trimmed = path.trim()
        return if (trimmed.length > 1) trimmed.trimEnd('/') else trimmed
    }

    /** يتحقق إن كان المسار الوجهة هو نفس المجلد المصدر أو مجلداً فرعياً داخله. */
    fun isInvalidFolderDestination(sourceFolderPath: String, destParentPath: String): Boolean {
        val src = normalize(sourceFolderPath)
        val dst = normalize(destParentPath)
        if (src.isEmpty() || dst.isEmpty()) return true
        return dst == src || dst.startsWith("$src/")
    }

    /** يتحقق إن كان الملف موجوداً بالفعل داخل نفس المجلد الوجهة. */
    fun isSameParent(sourceFilePath: String, destFolderPath: String): Boolean {
        val src = normalize(sourceFilePath)
        val dst = normalize(destFolderPath)
        val parent = src.substringBeforeLast('/', "")
        return normalize(parent) == dst
    }

    /** يولّد اسماً فريداً داخل المجلد الوجهة حتى لا يُستبدل أي ملف موجود. */
    fun uniqueFileName(desiredName: String, exists: (String) -> Boolean): String {
        val clean = desiredName.trim()
        if (!exists(clean)) return clean
        val dotIdx = clean.lastIndexOf('.')
        val hasExt = dotIdx > 0
        val base = if (hasExt) clean.substring(0, dotIdx) else clean
        val ext = if (hasExt) clean.substring(dotIdx) else ""
        var counter = 1
        while (counter < 10_000) {
            val candidate = "$base ($counter)$ext"
            if (!exists(candidate)) return candidate
            counter++
        }
        return "${base}_${System.currentTimeMillis()}$ext"
    }

    /** يحوّل مسار المجلد الكامل إلى RELATIVE_PATH مناسب لـ MediaStore. */
    fun toRelativePath(
        folderPath: String,
        storageRoot: String = "/storage/emulated/0"
    ): String? {
        val root = normalize(storageRoot)
        val folder = normalize(folderPath)
        if (!folder.startsWith("$root/")) return null
        val rel = folder.removePrefix("$root/").trim('/')
        return if (rel.isEmpty()) null else "$rel/"
    }
}
