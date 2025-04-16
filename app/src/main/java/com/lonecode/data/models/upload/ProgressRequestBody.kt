package com.lonecode.data.models.upload

import android.content.ContentResolver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.OpenableColumns
import androidx.documentfile.provider.DocumentFile
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody
import okio.BufferedSink
import okio.source
import java.io.IOException

class ProgressRequestBody(
    private val contentResolver: ContentResolver,
    private val fileUri: Uri,
    private val contentType: String = "*/*", // Default, try to get specific type
    private val listener: ProgressListener,
    private val context: android.content.Context
) : RequestBody() {

    interface ProgressListener {
        fun onProgressUpdate(percentage: Int)
        fun onError(e: Exception)
    }

    private var fileSize = -1L
    private val handler = Handler(Looper.getMainLooper()) // To post progress to main thread

    init {
        // Get file size using DocumentFile for better compatibility
        val documentFile = DocumentFile.fromSingleUri(context, fileUri)
        fileSize = documentFile?.length() ?: getSizeFromStream() // Fallback if DocumentFile fails
    }

    // Fallback method to get size if DocumentFile doesn't work
    private fun getSizeFromStream(): Long {
        return try {
            contentResolver.openInputStream(fileUri)?.use { inputStream ->
                inputStream.available().toLong() // Note: available() might not be accurate for all sources
            } ?: -1L
        } catch (e: Exception) {
            -1L
        }
    }


    override fun contentType(): MediaType? {
        // Try to get specific type, fallback to provided or generic
        val specificType = contentResolver.getType(fileUri)
        return (specificType ?: contentType).toMediaTypeOrNull()
    }

    override fun contentLength(): Long {
        return fileSize
    }

    @Throws(IOException::class)
    override fun writeTo(sink: BufferedSink) {
        if (fileSize <= 0) {
            // Attempt to get size again or report error immediately
            fileSize = getSizeFromStream()
            if (fileSize <= 0) {
                throw IOException("Could not determine file size or file size is zero for URI: $fileUri")
            }
        }

        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        var uploaded: Long = 0
        var lastProgress = -1

        try {
            contentResolver.openInputStream(fileUri)?.use { inputStream ->
                var read: Int
                while (inputStream.read(buffer).also { read = it } != -1) {
                    uploaded += read.toLong()
                    sink.write(buffer, 0, read)

                    // Calculate progress (avoid division by zero)
                    val progress = if (fileSize > 0) ((uploaded * 100) / fileSize).toInt() else 0

                    // Report progress only when it changes, on the main thread
                    if (progress != lastProgress) {
                        handler.post { listener.onProgressUpdate(progress) }
                        lastProgress = progress
                    }
                }
                // Ensure 100% is reported at the end if calculation didn't quite reach it
                if (lastProgress < 100) {
                    handler.post { listener.onProgressUpdate(100) }
                }

            } ?: throw IOException("Failed to open InputStream for URI: $fileUri")
        } catch (e: Exception) {
            // Report error back via listener (on main thread)
            handler.post { listener.onError(e) }
            // Re-throw IOExceptions to signal failure to OkHttp/Retrofit
            if (e is IOException) throw e else throw IOException("Error during file upload", e)
        }
    }
}