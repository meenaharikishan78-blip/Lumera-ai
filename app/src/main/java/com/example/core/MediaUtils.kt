package com.example.core

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object MediaUtils {
    private const val TAG = "MediaUtils"
    private const val MAX_IMAGE_DIM = 1280
    private const val MAX_TEXT_CHARS = 30_000

    fun getDisplayName(context: Context, uri: Uri): String {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                } ?: uri.lastPathSegment ?: "attachment"
        } catch (e: Exception) {
            uri.lastPathSegment ?: "attachment"
        }
    }

    suspend fun loadScaledBitmap(context: Context, uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            val origW = boundsOpts.outWidth
            val origH = boundsOpts.outHeight
            if (origW <= 0 || origH <= 0) return@withContext null

            var sampleSize = 1
            while (origW / sampleSize > MAX_IMAGE_DIM * 2 || origH / sampleSize > MAX_IMAGE_DIM * 2) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@withContext null

            val maxSide = maxOf(decoded.width, decoded.height)
            if (maxSide <= MAX_IMAGE_DIM) {
                decoded
            } else {
                val scale = MAX_IMAGE_DIM.toFloat() / maxSide.toFloat()
                val newW = (decoded.width * scale).toInt().coerceAtLeast(1)
                val newH = (decoded.height * scale).toInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(decoded, newW, newH, true)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to decode bitmap from URI", e)
            null
        }
    }

    suspend fun readTextFile(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { reader ->
                val text = reader.readText()
                if (text.length > MAX_TEXT_CHARS) {
                    text.take(MAX_TEXT_CHARS) + "\n\n[Truncated for analysis]"
                } else {
                    text
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to read text attachment", e)
            null
        }
    }

    suspend fun saveBitmapToAppStorage(context: Context, bitmap: Bitmap, prefix: String = "lumera"): String =
        withContext(Dispatchers.IO) {
            val dir = File(context.filesDir, "lumera_media").apply { mkdirs() }
            val file = File(dir, "${prefix}_${UUID.randomUUID()}.jpg")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
            }
            file.absolutePath
        }

    suspend fun saveBitmapToGallery(context: Context, filePath: String, title: String): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                val srcFile = File(filePath)
                if (!srcFile.exists()) return@withContext Result.failure(Exception("Image file not found."))
                val bitmap = BitmapFactory.decodeFile(srcFile.absolutePath)
                    ?: return@withContext Result.failure(Exception("Could not decode image."))

                val safeName = "Lumera_${title.take(24).replace(Regex("[^a-zA-Z0-9_-]"), "_")}_${System.currentTimeMillis()}.png"
                val contentValues = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, safeName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/LumeraAI")
                        put(MediaStore.Images.Media.IS_PENDING, 1)
                    }
                }

                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
                    ?: return@withContext Result.failure(Exception("Unable to create gallery entry."))

                resolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val finalize = ContentValues().apply {
                        put(MediaStore.Images.Media.IS_PENDING, 0)
                    }
                    resolver.update(uri, finalize, null, null)
                }
                Result.success(safeName)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to save image to gallery", e)
                Result.failure(e)
            }
        }

    fun compressBitmapSizeMb(bitmap: Bitmap): Float {
        val baos = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 85, baos)
        return baos.size().toFloat() / (1024f * 1024f)
    }
}
