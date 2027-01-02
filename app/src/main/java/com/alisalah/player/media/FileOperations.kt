package com.alisalah.player.media

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.alisalah.player.root.RootShell
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

enum class TransferMode(val labelAr: String, val verbProgressAr: String) {
    COPY("نسخ", "جارٍ النسخ..."),
    CUT("قص", "جارٍ النقل...")
}

data class FileClipboard(
    val mode: TransferMode,
    val items: List<MediaItemModel> = emptyList(),
    val folders: List<FolderGroup> = emptyList()
) {
    val summaryAr: String
        get() = when {
            folders.size == 1 -> "${mode.labelAr} مجلد: ${folders.first().folderName}"
            folders.size > 1 -> "${mode.labelAr} ${folders.size} مجلدات"
            items.size == 1 -> "${mode.labelAr}: ${items.first().titleWithoutExt.ifBlank { items.first().displayName }}"
            else -> "${mode.labelAr} ${items.size} ملفات"
        }

    val isEmpty: Boolean get() = folders.isEmpty() && items.isEmpty()
}

data class TransferProgress(
    val mode: TransferMode,
    val currentName: String,
    val doneCount: Int,
    val totalCount: Int
)

data class TransferResult(
    val succeeded: Int,
    val skipped: Int,
    val failed: Int,
    val movedRootPairs: List<Pair<String, String>> = emptyList(),
    val errorMessage: String? = null
)

object FileOperations {
    suspend fun executeTransfer(
        context: Context,
        clipboard: FileClipboard,
        destDirRaw: String,
        rootEnabled: Boolean,
        onProgress: (TransferProgress) -> Unit
    ): TransferResult = withContext(Dispatchers.IO) {
        val destDir = destDirRaw.trim().trimEnd('/')
        if (destDir.isBlank() || !destDir.startsWith("/")) {
            return@withContext TransferResult(0, 0, 1, errorMessage = "مسار المجلد الوجهة غير صالح")
        }

        if (clipboard.folders.isNotEmpty()) {
            var ok = 0
            var skipped = 0
            var failed = 0
            val movedPairs = mutableListOf<Pair<String, String>>()
            var lastErr: String? = null
            val total = clipboard.folders.size
            clipboard.folders.forEachIndexed { idx, folder ->
                onProgress(TransferProgress(clipboard.mode, folder.folderName, idx, total))
                val res = transferFolder(context, folder, destDir, clipboard.mode, rootEnabled) { }
                ok += res.succeeded
                skipped += res.skipped
                failed += res.failed
                movedPairs.addAll(res.movedRootPairs)
                if (res.errorMessage != null) lastErr = res.errorMessage
            }
            onProgress(TransferProgress(clipboard.mode, "", total, total))
            return@withContext TransferResult(ok, skipped, failed, movedPairs, lastErr)
        }

        val items = clipboard.items
        if (items.isEmpty()) return@withContext TransferResult(0, 0, 0)

        var ok = 0
        var skipped = 0
        var failed = 0
        val movedPairs = mutableListOf<Pair<String, String>>()
        val scanPaths = mutableListOf<String>()

        if (rootEnabled) {
            if (!RootShell.mkdirs(destDir)) {
                return@withContext TransferResult(0, 0, items.size, errorMessage = "تعذر إنشاء المجلد الوجهة")
            }
        }

        items.forEachIndexed { idx, item ->
            onProgress(TransferProgress(clipboard.mode, item.displayName, idx, items.size))
            val srcPath = item.localPath

            if (rootEnabled && !srcPath.isNullOrBlank()) {
                if (clipboard.mode == TransferMode.CUT && FileTransferMath.isSameParent(srcPath, destDir)) {
                    skipped++
                    return@forEachIndexed
                }
                val destName = computeUniqueRootName(destDir, item.displayName)
                val destPath = "$destDir/$destName"
                val done = if (clipboard.mode == TransferMode.COPY) {
                    RootShell.copyPath(srcPath, destPath)
                } else {
                    RootShell.movePath(srcPath, destPath)
                }
                if (done) {
                    ok++
                    scanPaths.add(destPath)
                    if (clipboard.mode == TransferMode.CUT) {
                        scanPaths.add(srcPath)
                        if (item.isRootFile) {
                            movedPairs.add(item.uri to (MediaItemModel.ROOT_URI_PREFIX + destPath))
                        }
                    }
                } else {
                    failed++
                }
            } else {
                // الوضع العادي بدون روت
                if (item.isRootFile) {
                    failed++
                    return@forEachIndexed
                }
                if (clipboard.mode == TransferMode.CUT && !srcPath.isNullOrBlank() &&
                    FileTransferMath.isSameParent(srcPath, destDir)
                ) {
                    skipped++
                    return@forEachIndexed
                }
                val copiedPath = copyItemWithoutRoot(context, item, destDir)
                if (copiedPath != null) {
                    scanPaths.add(copiedPath)
                    if (clipboard.mode == TransferMode.CUT) {
                        val deleted = runCatching {
                            context.contentResolver.delete(Uri.parse(item.uri), null, null) > 0
                        }.getOrDefault(false)
                        if (deleted) {
                            ok++
                            srcPath?.let { scanPaths.add(it) }
                        } else {
                            // تم النسخ لكن أندرويد منع حذف الأصل بدون روت
                            failed++
                        }
                    } else {
                        ok++
                    }
                } else {
                    failed++
                }
            }
        }

        if (scanPaths.isNotEmpty()) {
            runCatching {
                MediaScannerConnection.scanFile(
                    context.applicationContext,
                    scanPaths.distinct().toTypedArray(),
                    null,
                    null
                )
            }
        }

        val errMsg = when {
            failed > 0 && !rootEnabled && clipboard.mode == TransferMode.CUT ->
                "قد يمنع أندرويد النقل الكامل بدون وضع الروت"
            failed > 0 && items.any { it.isRootFile } && !rootEnabled ->
                "ملفات الروت تتطلب تفعيل وضع الروت"
            else -> null
        }
        onProgress(TransferProgress(clipboard.mode, "", items.size, items.size))
        TransferResult(ok, skipped, failed, movedPairs, errMsg)
    }

    private suspend fun transferFolder(
        context: Context,
        folder: FolderGroup,
        destParentDir: String,
        mode: TransferMode,
        rootEnabled: Boolean,
        onProgress: (TransferProgress) -> Unit
    ): TransferResult {
        val srcDir = folder.folderPath.trim().trimEnd('/')
        if (FileTransferMath.isInvalidFolderDestination(srcDir, destParentDir)) {
            return TransferResult(0, 0, 1, errorMessage = "لا يمكن نسخ أو نقل المجلد داخل نفسه")
        }
        if (mode == TransferMode.CUT && FileTransferMath.isSameParent(srcDir, destParentDir)) {
            return TransferResult(0, 1, 0, errorMessage = "المجلد موجود بالفعل في نفس المكان")
        }

        if (rootEnabled) {
            onProgress(TransferProgress(mode, folder.folderName, 0, 1))
            if (!RootShell.mkdirs(destParentDir)) {
                return TransferResult(0, 0, 1, errorMessage = "تعذر إنشاء المجلد الوجهة")
            }
            val targetName = computeUniqueRootName(destParentDir, folder.folderName)
            val targetDir = "$destParentDir/$targetName"
            val done = if (mode == TransferMode.COPY) {
                RootShell.copyPath(srcDir, targetDir)
            } else {
                RootShell.movePath(srcDir, targetDir)
            }
            if (done) {
                val pathsToScan = buildList {
                    add(targetDir)
                    folder.items.forEach { item ->
                        item.localPath?.let { p ->
                            if (p.startsWith("$srcDir/")) {
                                add("$targetDir/${p.removePrefix("$srcDir/")}")
                            }
                            if (mode == TransferMode.CUT) add(p)
                        }
                    }
                    if (mode == TransferMode.CUT) add(srcDir)
                }
                runCatching {
                    MediaScannerConnection.scanFile(
                        context.applicationContext,
                        pathsToScan.distinct().toTypedArray(),
                        null,
                        null
                    )
                }
                val movedPairs = if (mode == TransferMode.CUT) {
                    folder.items.mapNotNull { item ->
                        val p = item.localPath ?: return@mapNotNull null
                        if (item.isRootFile && p.startsWith("$srcDir/")) {
                            val newPath = "$targetDir/${p.removePrefix("$srcDir/")}"
                            item.uri to (MediaItemModel.ROOT_URI_PREFIX + newPath)
                        } else null
                    }
                } else emptyList()
                onProgress(TransferProgress(mode, folder.folderName, 1, 1))
                return TransferResult(1, 0, 0, movedPairs)
            }
            return TransferResult(0, 0, 1, errorMessage = "تعذر ${mode.labelAr} المجلد")
        }

        // بدون روت: ننسخ/ننقل عناصر المجلد واحداً تلو الآخر داخل مجلد بنفس الاسم
        val targetSubDir = "$destParentDir/${folder.folderName}"
        return executeTransfer(
            context = context,
            clipboard = FileClipboard(mode = mode, items = folder.items),
            destDirRaw = targetSubDir,
            rootEnabled = false,
            onProgress = onProgress
        )
    }

    private suspend fun computeUniqueRootName(destDir: String, desiredName: String): String {
        val clean = desiredName.trim()
        if (!RootShell.exists("$destDir/$clean")) return clean
        val dotIdx = clean.lastIndexOf('.')
        val hasExt = dotIdx > 0
        val base = if (hasExt) clean.substring(0, dotIdx) else clean
        val ext = if (hasExt) clean.substring(dotIdx) else ""
        var counter = 1
        while (counter < 1_000) {
            val candidate = "$base ($counter)$ext"
            if (!RootShell.exists("$destDir/$candidate")) return candidate
            counter++
        }
        return "${base}_${System.currentTimeMillis()}$ext"
    }

    private fun copyItemWithoutRoot(
        context: Context,
        item: MediaItemModel,
        destDir: String
    ): String? {
        return runCatching {
            val resolver = context.contentResolver
            val srcUri = Uri.parse(item.uri)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val relPath = FileTransferMath.toRelativePath(destDir) ?: return null
                val collection = if (item.isAudio) {
                    MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                } else {
                    MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                }
                val destName = FileTransferMath.uniqueFileName(item.displayName) { name ->
                    File(destDir, name).exists()
                }
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, destName)
                    put(MediaStore.MediaColumns.MIME_TYPE, item.mimeType.ifBlank { if (item.isAudio) "audio/*" else "video/*" })
                    put(MediaStore.MediaColumns.RELATIVE_PATH, relPath)
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
                val destUri = resolver.insert(collection, values) ?: return null
                val ok = try {
                    resolver.openInputStream(srcUri)?.use { input ->
                        resolver.openOutputStream(destUri)?.use { output ->
                            input.copyTo(output, 64 * 1024)
                            true
                        } ?: false
                    } ?: false
                } catch (_: Throwable) {
                    false
                }
                if (!ok) {
                    runCatching { resolver.delete(destUri, null, null) }
                    return null
                }
                values.clear()
                values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                resolver.update(destUri, values, null, null)
                "$destDir/$destName"
            } else {
                val dir = File(destDir)
                if (!dir.exists() && !dir.mkdirs()) return null
                val destName = FileTransferMath.uniqueFileName(item.displayName) { name ->
                    File(dir, name).exists()
                }
                val destFile = File(dir, destName)
                resolver.openInputStream(srcUri)?.use { input ->
                    destFile.outputStream().use { output ->
                        input.copyTo(output, 64 * 1024)
                    }
                } ?: return null
                if (destFile.exists() && destFile.length() > 0L) destFile.absolutePath else null
            }
        }.getOrNull()
    }
}
