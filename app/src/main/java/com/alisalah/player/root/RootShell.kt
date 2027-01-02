package com.alisalah.player.root

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.util.concurrent.TimeUnit

/**
 * غلاف بسيط لتنفيذ أوامر الروت عبر `su` مع سقوط آمن إلى الوضع العادي عند الفشل.
 */
object RootShell {
    data class ExecResult(val exitCode: Int, val stdout: String, val stderr: String)

    /** يطلب صلاحية الروت ويتحقق منها فعلياً؛ لا يُستدعى إلا عند تفعيل وضع الروت من الإعدادات. */
    suspend fun requestRoot(): Boolean = withContext(Dispatchers.IO) {
        val result = run("id", 8_000L)
        result.exitCode == 0 && result.stdout.contains("uid=0")
    }

    fun shellQuote(value: String): String = "'" + value.replace("'", "'\\''") + "'"

    fun run(command: String, timeoutMs: Long = 20_000L): ExecResult {
        return try {
            val process = ProcessBuilder("su", "-c", command).start()
            runCatching { process.outputStream.close() }
            val out = StringBuilder()
            val err = StringBuilder()
            val outThread = Thread { drain(process.inputStream, out) }
            val errThread = Thread { drain(process.errorStream, err) }
            outThread.start()
            errThread.start()
            val finished = process.waitFor(timeoutMs, TimeUnit.MILLISECONDS)
            if (!finished) runCatching { process.destroy() }
            outThread.join(1_500L)
            errThread.join(1_500L)
            val exit = if (finished) runCatching { process.exitValue() }.getOrDefault(-1) else -1
            ExecResult(
                exitCode = exit,
                stdout = synchronized(out) { out.toString() },
                stderr = synchronized(err) { err.toString() }
            )
        } catch (t: Throwable) {
            ExecResult(-1, "", t.message ?: "su unavailable")
        }
    }

    private fun drain(stream: InputStream, into: StringBuilder) {
        runCatching {
            stream.bufferedReader().use { reader ->
                val buffer = CharArray(8192)
                while (true) {
                    val count = reader.read(buffer)
                    if (count < 0) break
                    synchronized(into) { into.append(buffer, 0, count) }
                }
            }
        }
    }

    /** حذف مباشر للملف عبر الروت مع التحقق من اختفائه. */
    suspend fun deleteFile(path: String): Boolean = withContext(Dispatchers.IO) {
        val quoted = shellQuote(path)
        run("rm -f -- $quoted && [ ! -e $quoted ]", 15_000L).exitCode == 0
    }

    /** إعادة تسمية ملف أو مجلد عبر الروت بدون استبدال هدف موجود. */
    suspend fun renamePath(oldPath: String, newPath: String): Boolean = withContext(Dispatchers.IO) {
        if (oldPath == newPath || oldPath.isBlank() || newPath.isBlank()) return@withContext false
        val qOld = shellQuote(oldPath)
        val qNew = shellQuote(newPath)
        run("mv -n -- $qOld $qNew && [ -e $qNew ] && [ ! -e $qOld ]", 15_000L).exitCode == 0
    }

    /** التحقق من وجود ملف أو مجلد عبر الروت. */
    suspend fun exists(path: String): Boolean = withContext(Dispatchers.IO) {
        if (path.isBlank()) return@withContext false
        run("[ -e ${shellQuote(path)} ]", 8_000L).exitCode == 0
    }

    /** إنشاء مجلد (مع المجلدات الأب) عبر الروت. */
    suspend fun mkdirs(path: String): Boolean = withContext(Dispatchers.IO) {
        if (path.isBlank()) return@withContext false
        val q = shellQuote(path)
        run("mkdir -p -- $q && [ -d $q ]", 10_000L).exitCode == 0
    }

    /** نسخ ملف أو مجلد عبر الروت بدون استبدال الهدف. */
    suspend fun copyPath(sourcePath: String, destPath: String): Boolean = withContext(Dispatchers.IO) {
        if (sourcePath.isBlank() || destPath.isBlank() || sourcePath == destPath) return@withContext false
        val qSrc = shellQuote(sourcePath)
        val qDst = shellQuote(destPath)
        run("cp -r -p -- $qSrc $qDst && [ -e $qDst ]", 15 * 60_000L).exitCode == 0
    }

    /** نقل (قص) ملف أو مجلد عبر الروت بدون استبدال الهدف. */
    suspend fun movePath(sourcePath: String, destPath: String): Boolean = withContext(Dispatchers.IO) {
        if (sourcePath.isBlank() || destPath.isBlank() || sourcePath == destPath) return@withContext false
        val qSrc = shellQuote(sourcePath)
        val qDst = shellQuote(destPath)
        run("mv -n -- $qSrc $qDst && [ -e $qDst ] && [ ! -e $qSrc ]", 15 * 60_000L).exitCode == 0
    }

    /** نسخ ملف لا يستطيع التطبيق قراءته إلى ملف محلي (كاش) عبر الروت مع إبلاغ التقدّم. */
    suspend fun copyFileTo(
        sourcePath: String,
        destination: File,
        expectedSize: Long = 0L,
        onProgress: ((copiedBytes: Long, totalBytes: Long) -> Unit)? = null
    ): Boolean = withContext(Dispatchers.IO) {
        val parent = destination.parentFile ?: return@withContext false
        if (!parent.exists()) parent.mkdirs()
        val temp = File(parent, destination.name + ".part")
        var proc: Process? = null
        try {
            temp.delete()
            val process = ProcessBuilder("su", "-c", "cat -- " + shellQuote(sourcePath)).start()
            proc = process
            runCatching { process.outputStream.close() }
            val copyThread = Thread {
                runCatching {
                    val buf = ByteArray(64 * 1024)
                    var copied = 0L
                    var lastEmit = 0L
                    process.inputStream.use { input ->
                        temp.outputStream().use { output ->
                            while (true) {
                                val read = input.read(buf)
                                if (read < 0) break
                                output.write(buf, 0, read)
                                copied += read
                                val now = System.currentTimeMillis()
                                if (onProgress != null && now - lastEmit >= 120L) {
                                    lastEmit = now
                                    onProgress(copied, expectedSize)
                                }
                            }
                            if (onProgress != null) onProgress(copied, expectedSize.coerceAtLeast(copied))
                        }
                    }
                }
            }
            val errThread = Thread {
                runCatching { process.errorStream.use { it.readBytes() } }
            }
            copyThread.start()
            errThread.start()
            val finished = process.waitFor(15, TimeUnit.MINUTES)
            if (!finished) runCatching { process.destroy() }
            copyThread.join(5_000L)
            errThread.join(1_000L)
            val exit = if (finished) runCatching { process.exitValue() }.getOrDefault(-1) else -1
            if (exit != 0 || !temp.exists() || temp.length() <= 0L) {
                temp.delete()
                return@withContext false
            }
            if (destination.exists()) destination.delete()
            if (!temp.renameTo(destination)) {
                runCatching { temp.copyTo(destination, overwrite = true) }
                temp.delete()
            }
            destination.exists() && destination.length() > 0L
        } catch (t: Throwable) {
            runCatching { temp.delete() }
            runCatching { proc?.destroy() }
            false
        }
    }
}
