package com.example.data.storage

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.data.model.ExportQuality
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

class PhotoStorageManager(private val context: Context) {

    private val originalsDir: File
        get() = File(context.filesDir, "photos").apply { if (!exists()) mkdirs() }

    private val editedDir: File
        get() = File(context.filesDir, "edited").apply { if (!exists()) mkdirs() }

    fun createOriginalCaptureFile(): File {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date())
        return File(originalsDir, "FC_$stamp.jpg")
    }

    fun createEditedOutputFile(sourcePhotoId: Long): File {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date())
        return File(editedDir, "FC_EDIT_${sourcePhotoId}_$stamp.jpg")
    }

    suspend fun importFromUri(uri: Uri): Pair<File, Pair<Int, Int>>? = withContext(Dispatchers.IO) {
        runCatching {
            val dest = createOriginalCaptureFile()
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dest).use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext null
            val dims = readOrientedDimensions(dest.absolutePath)
            dest to dims
        }.getOrNull()
    }

    suspend fun saveBitmapAsJpeg(
        bitmap: Bitmap,
        targetFile: File,
        quality: ExportQuality
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            targetFile.parentFile?.let { if (!it.exists()) it.mkdirs() }
            val outputBitmap = if (quality.maxEdgePx > 0) {
                scaleDownIfNeeded(bitmap, quality.maxEdgePx)
            } else {
                bitmap
            }
            FileOutputStream(targetFile).use { out ->
                outputBitmap.compress(Bitmap.CompressFormat.JPEG, quality.jpegQuality, out)
            }
            if (outputBitmap !== bitmap) {
                outputBitmap.recycle()
            }
            true
        }.getOrDefault(false)
    }

    suspend fun exportCopyToPublicGallery(
        sourceFile: File,
        displayName: String = sourceFile.name
    ): Boolean = withContext(Dispatchers.IO) {
        if (!sourceFile.exists()) return@withContext false
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                    put(
                        MediaStore.Images.Media.RELATIVE_PATH,
                        "${Environment.DIRECTORY_DCIM}/FRAMEORA"
                    )
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return@withContext false
                resolver.openOutputStream(uri)?.use { out ->
                    sourceFile.inputStream().use { input -> input.copyTo(out) }
                }
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                true
            } else {
                @Suppress("DEPRECATION")
                val dcim = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM)
                val folder = File(dcim, "FRAMEORA").apply { if (!exists()) mkdirs() }
                val dest = File(folder, displayName)
                sourceFile.copyTo(dest, overwrite = true)
                MediaScannerConnection.scanFile(
                    context,
                    arrayOf(dest.absolutePath),
                    arrayOf("image/jpeg"),
                    null
                )
                true
            }
        }.getOrDefault(false)
    }

    fun readOrientedDimensions(filePath: String): Pair<Int, Int> {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(filePath, opts)
        val rawW = opts.outWidth.coerceAtLeast(0)
        val rawH = opts.outHeight.coerceAtLeast(0)
        val rotation = readExifRotationDegrees(filePath)
        return if (rotation == 90 || rotation == 270) rawH to rawW else rawW to rawH
    }

    suspend fun decodeSampledOrientedBitmap(
        filePath: String,
        maxEdgePx: Int
    ): Bitmap? = withContext(Dispatchers.IO) {
        val file = File(filePath)
        if (!file.exists()) return@withContext null
        runCatching {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(filePath, boundsOpts)
            val srcW = boundsOpts.outWidth
            val srcH = boundsOpts.outHeight
            if (srcW <= 0 || srcH <= 0) return@withContext null

            val sampleSize = computeInSampleSize(srcW, srcH, maxEdgePx)
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = BitmapFactory.decodeFile(filePath, decodeOpts) ?: return@withContext null
            val rotation = readExifRotationDegrees(filePath)
            val oriented = if (rotation != 0) {
                val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
                val rotated = Bitmap.createBitmap(
                    decoded, 0, 0, decoded.width, decoded.height, matrix, true
                )
                if (rotated !== decoded) decoded.recycle()
                rotated
            } else {
                decoded
            }
            if (maxEdgePx > 0) {
                val scaled = scaleDownIfNeeded(oriented, maxEdgePx)
                if (scaled !== oriented) oriented.recycle()
                scaled
            } else {
                oriented
            }
        }.getOrNull()
    }

    fun getShareUri(filePath: String): Uri? {
        val file = File(filePath)
        if (!file.exists()) return null
        return runCatching {
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
        }.getOrNull()
    }

    fun deleteFileQuietly(filePath: String?) {
        if (filePath.isNullOrBlank()) return
        runCatching {
            val f = File(filePath)
            if (f.exists()) f.delete()
        }
    }

    fun computeStorageUsedBytes(): Long {
        val orig = originalsDir.listFiles()?.sumOf { it.length() } ?: 0L
        val edited = editedDir.listFiles()?.sumOf { it.length() } ?: 0L
        return orig + edited
    }

    private fun readExifRotationDegrees(filePath: String): Int {
        return runCatching {
            val exif = ExifInterface(filePath)
            when (
                exif.getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            ) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90
                ExifInterface.ORIENTATION_ROTATE_180 -> 180
                ExifInterface.ORIENTATION_ROTATE_270 -> 270
                else -> 0
            }
        }.getOrDefault(0)
    }

    private fun computeInSampleSize(width: Int, height: Int, maxEdgePx: Int): Int {
        if (maxEdgePx <= 0) return 1
        var inSampleSize = 1
        val largest = max(width, height)
        while (largest / inSampleSize > maxEdgePx * 2) {
            inSampleSize *= 2
        }
        return inSampleSize
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxEdgePx: Int): Bitmap {
        val largest = max(bitmap.width, bitmap.height)
        if (largest <= maxEdgePx) return bitmap
        val scale = maxEdgePx.toFloat() / largest.toFloat()
        val newW = (bitmap.width * scale).roundToInt().coerceAtLeast(1)
        val newH = (bitmap.height * scale).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }
}
