package com.example.data

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.core.content.FileProvider
import java.io.ByteArrayOutputStream
import java.io.File

data class PreparedAttachment(
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val chunksBase64: List<String>,
    val previewBase64: String?
)

object FileShareHelper {
    private const val CHUNK_RAW_BYTES = 450_000 // ~600 KB base64 (safely under 750 KB rule / 1 MB doc limit)
    private const val MAX_TOTAL_BYTES = 3_200_000L // ~3.2 MB (max 8 chunks)

    fun prepareAttachment(
        context: Context,
        uri: Uri,
        fileName: String,
        mimeType: String
    ): Result<PreparedAttachment> {
        return try {
            val resolver = context.contentResolver
            val rawBytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return Result.failure(IllegalStateException("Could not read selected file."))

            var finalBytes = rawBytes
            var previewB64: String? = null
            var finalMime = mimeType.ifBlank { "application/octet-stream" }

            if (finalMime.startsWith("image/")) {
                val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
                if (decoded != null) {
                    // Generate compact inline thumbnail preview (~10-40 KB base64)
                    val thumb = scaleDownBitmap(decoded, 320)
                    val thumbOut = ByteArrayOutputStream()
                    thumb.compress(Bitmap.CompressFormat.JPEG, 60, thumbOut)
                    val thumbB64 = Base64.encodeToString(thumbOut.toByteArray(), Base64.NO_WRAP)
                    if (thumbB64.length <= 75_000) previewB64 = thumbB64

                    // Compress full photo if larger than 650 KB so sharing is fast and reliable
                    if (rawBytes.size > 650_000) {
                        val full = scaleDownBitmap(decoded, 1280)
                        val out = ByteArrayOutputStream()
                        full.compress(Bitmap.CompressFormat.JPEG, 76, out)
                        finalBytes = out.toByteArray()
                        finalMime = "image/jpeg"
                    }
                    if (thumb !== decoded) thumb.recycle()
                }
            }

            if (finalBytes.isEmpty()) {
                return Result.failure(IllegalStateException("Selected file is empty."))
            }
            if (finalBytes.size > MAX_TOTAL_BYTES) {
                return Result.failure(
                    IllegalStateException("File is too large for live relay (max ~3 MB). Please choose a smaller file or compressed photo.")
                )
            }

            val chunks = mutableListOf<String>()
            var offset = 0
            while (offset < finalBytes.size) {
                val end = minOf(offset + CHUNK_RAW_BYTES, finalBytes.size)
                val slice = finalBytes.copyOfRange(offset, end)
                chunks.add(Base64.encodeToString(slice, Base64.NO_WRAP))
                offset = end
            }

            Result.success(
                PreparedAttachment(
                    fileName = fileName.ifBlank { "shared_file" },
                    mimeType = finalMime,
                    sizeBytes = finalBytes.size.toLong(),
                    chunksBase64 = chunks,
                    previewBase64 = previewB64
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun scaleDownBitmap(src: Bitmap, maxDim: Int): Bitmap {
        val w = src.width
        val h = src.height
        if (w <= maxDim && h <= maxDim) return src
        val ratio = minOf(maxDim.toFloat() / w, maxDim.toFloat() / h)
        return Bitmap.createScaledBitmap(
            src,
            (w * ratio).toInt().coerceAtLeast(1),
            (h * ratio).toInt().coerceAtLeast(1),
            true
        )
    }

    fun decodePreviewBitmap(base64: String?): Bitmap? {
        if (base64.isNullOrBlank()) return null
        return try {
            val bytes = Base64.decode(base64, Base64.NO_WRAP)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }

    fun writeChunksToCacheFile(
        context: Context,
        attachmentId: String,
        fileName: String,
        chunks: List<AttachmentChunk>
    ): File {
        val dir = File(context.cacheDir, "shared_files").apply { mkdirs() }
        val safeName = fileName.replace(Regex("[^a-zA-Z0-9._\\- ]"), "_").take(80).ifBlank { "file" }
        val outFile = File(dir, "${attachmentId}_$safeName")
        outFile.outputStream().use { out ->
            chunks.sortedBy { it.chunkIndex }.forEach { chunk ->
                val bytes = Base64.decode(chunk.dataBase64, Base64.NO_WRAP)
                out.write(bytes)
            }
        }
        return outFile
    }

    fun getCachedAttachmentFile(context: Context, attachmentId: String, fileName: String): File? {
        val dir = File(context.cacheDir, "shared_files")
        if (!dir.exists()) return null
        val safeName = fileName.replace(Regex("[^a-zA-Z0-9._\\- ]"), "_").take(80).ifBlank { "file" }
        val file = File(dir, "${attachmentId}_$safeName")
        return if (file.exists() && file.length() > 0L) file else null
    }

    fun openFileWithSystemViewer(context: Context, file: File, mimeType: String): Result<Unit> {
        return try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mimeType.ifBlank { "*/*" })
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val chooser = Intent.createChooser(intent, "Open with").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
