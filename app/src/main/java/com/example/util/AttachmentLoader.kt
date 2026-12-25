package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.PendingAttachment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max

/**
 * Reads user-selected photos and documents safely off the main thread while
 * keeping payloads below the Gemini inline media limit.
 */
object AttachmentLoader {

    private const val MAX_EDGE_PX = 1280
    private const val MAX_DOCUMENT_BYTES = 16 * 1024 * 1024
    private const val MAX_PLAIN_TEXT_CHARS = 24_000

    private val TEXT_EXTENSIONS = setOf(
        ".txt", ".md", ".csv", ".json", ".xml", ".kt", ".py", ".js", ".html"
    )

    suspend fun loadImage(
        context: Context,
        uri: Uri
    ): Result<PendingAttachment.ImageAttachment> = withContext(Dispatchers.IO) {
        runCatching {
            val fileName = queryFileName(context, uri) ?: "image.jpg"
            val bounds = readImageBounds(context, uri)
            val sample = computeInSampleSize(bounds.outWidth, bounds.outHeight, MAX_EDGE_PX)
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }

                val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                } ?: error("चुनी गई फ़ोटो खुल नहीं पाई।")

                val resized = resizeToMaxEdge(raw, MAX_EDGE_PX)
                PendingAttachment.ImageAttachment(
                    displayName = fileName,
                    uri = uri,
                    bitmap = resized
                )
            }
        }

    suspend fun loadDocument(
        context: Context,
        uri: Uri
    ): Result<PendingAttachment.DocumentAttachment> = withContext(Dispatchers.IO) {
        runCatching {
            val cr = context.contentResolver
            val mime = cr.getType(uri).orEmpty()
            val fileName = queryFileName(context, uri) ?: "document"
            val data = readLimitedBytes(cr.openInputStream(uri), MAX_DOCUMENT_BYTES)

            val pdfDocument = mime == "application/pdf" ||
                fileName.endsWith(".pdf", ignoreCase = true)
            val textDocument = mime.startsWith("text/") ||
                mime == "application/json" ||
                mime == "application/xml" ||
                TEXT_EXTENSIONS.any { ext -> fileName.endsWith(ext, ignoreCase = true) }

            when {
                pdfDocument -> PendingAttachment.DocumentAttachment(
                    displayName = fileName,
                    mimeType = "application/pdf",
                    bytes = data
                )
                textDocument -> PendingAttachment.DocumentAttachment(
                    displayName = fileName,
                    mimeType = mime.ifBlank { "text/plain" },
                    textContent = data.decodeToString().take(MAX_PLAIN_TEXT_CHARS)
                )
                else -> throw IllegalArgumentException(
                    "कृपया PDF, TXT, MD, CSV, JSON, XML या कोड फ़ाइल चुनें।"
                )
            }
        }
    }

    private fun readImageBounds(context: Context, uri: Uri): BitmapFactory.Options {
        return BitmapFactory.Options().apply {
            inJustDecodeBounds = true
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, this)
            }
        }
    }

    private fun computeInSampleSize(width: Int, height: Int, targetEdge: Int): Int {
        val largest = max(width, height)
        var factor = 1
        while (largest / factor > targetEdge * 2) {
            factor *= 2
        }
        return factor
    }

    private fun resizeToMaxEdge(source: Bitmap, maxEdge: Int): Bitmap {
        val edge = max(source.width, source.height)
        if (edge <= maxEdge) return source
        val scale = maxEdge.toFloat() / edge.toFloat()
        val targetW = (source.width * scale).toInt().coerceAtLeast(1)
        val targetH = (source.height * scale).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, targetW, targetH, true)
    }

    private fun readLimitedBytes(input: java.io.InputStream?, maxBytes: Int): ByteArray {
        val stream = input ?: error("चुनी गई फ़ाइल पढ़ी नहीं जा सकी।")
        return stream.use { source ->
            val out = ByteArrayOutputStream()
            val buf = ByteArray(4096)
            var count = 0
            while (true) {
                val n = source.read(buf)
                if (n < 0) break
                count += n
                if (count > maxBytes) {
                    throw IllegalArgumentException("फ़ाइल 16 MB की सीमा से बड़ी है। कृपया छोटी फ़ाइल चुनें।")
                }
                out.write(buf, 0, n)
            }
            out.toByteArray()
        }
    }

    private fun queryFileName(context: Context, uri: Uri): String? = runCatching {
        context.contentResolver
            .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (!cursor.moveToFirst()) return@use null
                val col = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (col >= 0) cursor.getString(col) else null
            }
    }.getOrNull()
}
