package com.alisalah.player.player

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.view.PixelCopy
import android.view.SurfaceView
import android.view.TextureView
import android.view.View
import com.alisalah.player.media.MediaItemModel
import com.alisalah.player.root.RootMediaCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume

object ScreenshotHelper {
    suspend fun captureAndSave(
        context: Context,
        videoSurfaceView: View?,
        item: MediaItemModel?,
        positionMs: Long
    ): Result<String> {
        val bitmap = captureFromView(videoSurfaceView)
            ?: (item?.let { captureFromRetriever(context, it.uri, positionMs) })
            ?: return Result.failure(IllegalStateException("تعذّر التقاط الإطار الحالي"))

        return withContext(Dispatchers.IO) {
            runCatching {
                val safeTitle = (item?.titleWithoutExt ?: "frame")
                    .replace(Regex("""[^\w\u0600-\u06FF\- ]+"""), "")
                    .trim()
                    .take(40)
                    .ifBlank { "frame" }
                val fileName = "${safeTitle}_${System.currentTimeMillis()}.jpg"
                saveBitmap(context, bitmap, fileName)
                fileName
            }.also {
                runCatching { bitmap.recycle() }
            }
        }
    }

    private suspend fun captureFromView(view: View?): Bitmap? {
        if (view == null || view.width <= 0 || view.height <= 0) return null
        if (view is TextureView) {
            return runCatching { view.bitmap }.getOrNull()
        }
        if (view is SurfaceView && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            return suspendCancellableCoroutine { cont ->
                val bmp = runCatching {
                    Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
                }.getOrNull()
                if (bmp == null) {
                    cont.resume(null)
                    return@suspendCancellableCoroutine
                }
                val handler = Handler(Looper.getMainLooper())
                val started = runCatching {
                    PixelCopy.request(
                        view,
                        bmp,
                        { copyResult ->
                            if (cont.isActive) {
                                if (copyResult == PixelCopy.SUCCESS) {
                                    cont.resume(bmp)
                                } else {
                                    runCatching { bmp.recycle() }
                                    cont.resume(null)
                                }
                            }
                        },
                        handler
                    )
                }.isSuccess
                if (!started && cont.isActive) {
                    runCatching { bmp.recycle() }
                    cont.resume(null)
                }
            }
        }
        return null
    }

    private suspend fun captureFromRetriever(
        context: Context,
        uriString: String,
        timeMs: Long
    ): Bitmap? = withContext(Dispatchers.IO) {
        if (uriString.startsWith("http://") || uriString.startsWith("https://")) return@withContext null
        runCatching {
            val retriever = MediaMetadataRetriever()
            try {
                val uri = Uri.parse(uriString)
                if (uriString.startsWith(MediaItemModel.ROOT_URI_PREFIX)) {
                    val path = uriString.removePrefix(MediaItemModel.ROOT_URI_PREFIX)
                    val cached = RootMediaCache.existingFile(context, path) ?: return@withContext null
                    retriever.setDataSource(cached.absolutePath)
                } else if (uri.scheme.isNullOrEmpty() || uri.scheme == "file") {
                    retriever.setDataSource(uri.path ?: uriString)
                } else {
                    retriever.setDataSource(context, uri)
                }
                retriever.getFrameAtTime(
                    timeMs.coerceAtLeast(0L) * 1000L,
                    MediaMetadataRetriever.OPTION_CLOSEST
                )
            } finally {
                runCatching { retriever.release() }
            }
        }.getOrNull()
    }

    private fun saveBitmap(context: Context, bitmap: Bitmap, fileName: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/AliSalahPlayer")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("MediaStore insert failed")
            resolver.openOutputStream(uri)?.use { out ->
                if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)) {
                    throw IllegalStateException("JPEG compress failed")
                }
            }
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        } else {
            @Suppress("DEPRECATION")
            val dir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                "AliSalahPlayer"
            )
            if (!dir.exists()) dir.mkdirs()
            val file = File(dir, fileName)
            file.outputStream().use { out ->
                if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)) {
                    throw IllegalStateException("JPEG compress failed")
                }
            }
        }
    }
}
