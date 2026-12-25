package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

class PhotoStorage(context: Context) {
    private val appContext = context.applicationContext
    private val photosDir: File by lazy {
        File(appContext.filesDir, "photos").apply {
            if (!exists()) mkdirs()
        }
    }

    fun getPhotoFile(fileName: String): File = File(photosDir, safeName(fileName))

    suspend fun importPhoto(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val contentResolver = appContext.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            } ?: error("Не удалось открыть выбранное фото")

            val maxDim = 1280
            val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }

            val rawBitmap = contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            } ?: error("Не удалось прочитать изображение")

            val scaledBitmap = scaleDown(rawBitmap, maxDim)
            val fileName = "photo_${UUID.randomUUID().toString().replace("-", "").take(12)}.jpg"
            val targetFile = getPhotoFile(fileName)

            FileOutputStream(targetFile).use { out ->
                scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 86, out)
            }
            if (scaledBitmap !== rawBitmap) {
                rawBitmap.recycle()
            }
            scaledBitmap.recycle()
            fileName
        }
    }

    fun deletePhoto(fileName: String) {
        val file = getPhotoFile(fileName)
        if (file.exists()) {
            file.delete()
        }
    }

    fun loadBitmapForPdf(fileName: String, maxDimension: Int = 900): Bitmap? {
        val file = getPhotoFile(fileName)
        if (!file.exists()) return null
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            val opts = BitmapFactory.Options().apply {
                inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDimension)
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val bitmap = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return null
            val scaled = scaleDown(bitmap, maxDimension)
            if (scaled !== bitmap) bitmap.recycle()
            scaled
        } catch (_: Exception) {
            null
        }
    }

    private fun safeName(name: String): String =
        name.replace(Regex("[^a-zA-Z0-9._-]"), "_")

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var inSampleSize = 1
        val largest = max(width, height)
        if (largest > maxDim) {
            val half = largest / 2
            while (half / inSampleSize >= maxDim) {
                inSampleSize *= 2
            }
        }
        return max(1, inSampleSize)
    }

    private fun scaleDown(bitmap: Bitmap, maxDim: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        val largest = max(width, height)
        if (largest <= maxDim || largest == 0) return bitmap
        val ratio = maxDim.toFloat() / largest.toFloat()
        val newW = max(1, (width * ratio).roundToInt())
        val newH = max(1, (height * ratio).roundToInt())
        val matrix = Matrix().apply { postScale(newW.toFloat() / width, newH.toFloat() / height) }
        return Bitmap.createBitmap(bitmap, 0, 0, width, height, matrix, true)
    }
}
