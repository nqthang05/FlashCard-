package com.sotaytuvung.app.data.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Lightweight local WebP image storage (max 640px longest side, quality 80%)
 * with a small in-memory LRU cache to avoid pulling heavy image-loading libraries.
 */
class ImageStorageManager(private val context: Context) {

    val imagesDir: File
        get() = File(context.filesDir, "images").apply {
            if (!exists()) mkdirs()
        }

    private val memoryCache: LruCache<String, Bitmap> = object : LruCache<String, Bitmap>(
        // Cap at ~12 MB
        12 * 1024 * 1024
    ) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    suspend fun saveFromUri(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@withContext null
            saveCompressedWebp(bytes)
        }.getOrNull()
    }

    suspend fun saveCompressedWebp(rawBytes: ByteArray): String? = withContext(Dispatchers.IO) {
        runCatching {
            val decoded = decodeSampledBitmap(rawBytes, MAX_DIMENSION_PX) ?: return@withContext null
            val scaled = scaleDownIfNeeded(decoded, MAX_DIMENSION_PX)

            val fileName = "${UUID.randomUUID()}.webp"
            val targetFile = File(imagesDir, fileName)

            val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Bitmap.CompressFormat.WEBP_LOSSY
            } else {
                @Suppress("DEPRECATION")
                Bitmap.CompressFormat.WEBP
            }

            FileOutputStream(targetFile).use { out ->
                scaled.compress(format, WEBP_QUALITY, out)
                out.flush()
            }

            val path = targetFile.absolutePath
            memoryCache.put(path, scaled)
            if (scaled !== decoded) decoded.recycle()
            path
        }.getOrNull()
    }

    suspend fun loadBitmap(path: String?): Bitmap? {
        if (path.isNullOrBlank()) return null
        memoryCache.get(path)?.let { if (!it.isRecycled) return it }

        return withContext(Dispatchers.IO) {
            val file = File(path)
            if (!file.exists()) return@withContext null
            val bmp = runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
            if (bmp != null) {
                memoryCache.put(path, bmp)
            }
            bmp
        }
    }

    fun deleteImage(path: String?) {
        if (path.isNullOrBlank()) return
        memoryCache.remove(path)
        runCatching {
            val file = File(path)
            if (file.exists() && file.parentFile?.absolutePath == imagesDir.absolutePath) {
                file.delete()
            }
        }
    }

    private fun decodeSampledBitmap(bytes: ByteArray, reqMaxSide: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        val width = bounds.outWidth
        val height = bounds.outHeight
        if (width <= 0 || height <= 0) return null

        var inSampleSize = 1
        while (max(width, height) / inSampleSize > reqMaxSide * 2) {
            inSampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            this.inSampleSize = inSampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
    }

    private fun scaleDownIfNeeded(source: Bitmap, maxSide: Int): Bitmap {
        val width = source.width
        val height = source.height
        val longest = max(width, height)
        if (longest <= maxSide) return source

        val ratio = maxSide.toFloat() / longest.toFloat()
        val targetW = max(1, (width * ratio).roundToInt())
        val targetH = max(1, (height * ratio).roundToInt())
        return Bitmap.createScaledBitmap(source, targetW, targetH, true)
    }

    companion object {
        const val MAX_DIMENSION_PX = 640
        const val WEBP_QUALITY = 80
    }
}
