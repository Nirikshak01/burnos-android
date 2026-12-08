package com.burnos.app.data.storage

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/**
 * Downscales a picked profile image to <= 512px, strips EXIF by re-encoding as WebP,
 * and stores it locally inside app-private filesDir (excluded from backup).
 */
class AvatarStorage(private val context: Context) {
    private val avatarFile: File
        get() = File(context.filesDir, AVATAR_FILE_NAME)

    private val _avatarBitmap = MutableStateFlow<Bitmap?>(null)
    val avatarBitmap: StateFlow<Bitmap?> = _avatarBitmap.asStateFlow()

    suspend fun loadInitial() {
        _avatarBitmap.value = loadAvatarBitmap()
    }

    suspend fun saveFromPickerUri(uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        val decoded = decodeDownscaled(uri) ?: return@withContext null
        val bytes = ByteArrayOutputStream().use { baos ->
            val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Bitmap.CompressFormat.WEBP_LOSSY
            } else {
                @Suppress("DEPRECATION")
                Bitmap.CompressFormat.WEBP
            }
            decoded.compress(format, 88, baos)
            baos.toByteArray()
        }
        val tmp = File(context.filesDir, "$AVATAR_FILE_NAME.tmp")
        tmp.writeBytes(bytes)
        if (!tmp.renameTo(avatarFile)) {
            avatarFile.writeBytes(bytes)
            tmp.delete()
        }
        _avatarBitmap.value = decoded
        decoded
    }

    suspend fun loadAvatarBitmap(): Bitmap? = withContext(Dispatchers.IO) {
        val file = avatarFile
        if (!file.exists()) return@withContext null
        val bytes = runCatching { file.readBytes() }.getOrNull() ?: return@withContext null
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }

    suspend fun deleteAvatar() = withContext(Dispatchers.IO) {
        avatarFile.delete()
        _avatarBitmap.value = null
    }

    private fun decodeDownscaled(uri: Uri): Bitmap? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching {
                val source = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    val (w, h) = computeScaledDimensions(info.size.width, info.size.height)
                    decoder.setTargetSize(w, h)
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                }
            }.getOrNull()
        } else {
            decodeDownscaledLegacy(uri)
        }
    }

    private fun decodeDownscaledLegacy(uri: Uri): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        } ?: return null
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sampleSize = 1
        while ((bounds.outWidth / sampleSize) > MAX_EDGE_PX * 2 ||
            (bounds.outHeight / sampleSize) > MAX_EDGE_PX * 2
        ) {
            sampleSize *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val sampled = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, opts)
        } ?: return null

        val (targetW, targetH) = computeScaledDimensions(sampled.width, sampled.height)
        if (sampled.width == targetW && sampled.height == targetH) return sampled
        val resized = Bitmap.createScaledBitmap(sampled, targetW, targetH, true)
        if (resized != sampled) sampled.recycle()
        return resized
    }

    companion object {
        const val MAX_EDGE_PX = 512
        private const val AVATAR_FILE_NAME = "profile_avatar.webp"

        fun computeScaledDimensions(width: Int, height: Int, maxEdge: Int = MAX_EDGE_PX): Pair<Int, Int> {
            if (width <= 0 || height <= 0 || maxEdge <= 0) return maxEdge to maxEdge
            val largest = max(width, height)
            if (largest <= maxEdge) return width to height
            val ratio = maxEdge.toFloat() / largest.toFloat()
            return max(1, (width * ratio).roundToInt()) to max(1, (height * ratio).roundToInt())
        }
    }
}
