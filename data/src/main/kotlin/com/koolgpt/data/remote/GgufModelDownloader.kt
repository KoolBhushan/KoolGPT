package com.koolgpt.data.remote

import android.content.Context
import android.os.StatFs
import com.koolgpt.core.common.DispatcherProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton

sealed interface DownloadOutcome {
    data class Completed(val file: File, val actualBytes: Long) : DownloadOutcome
    data object Paused : DownloadOutcome
    data object Cancelled : DownloadOutcome
    data class Failed(val message: String) : DownloadOutcome
}

@Singleton
class GgufModelDownloader @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dispatchers: DispatcherProvider
) {
    fun modelsDir(): File = File(context.filesDir, "models").apply {
        if (!exists()) mkdirs()
    }

    fun targetFile(filename: String): File = File(modelsDir(), filename)

    fun partFile(filename: String): File = File(modelsDir(), "$filename.part")

    suspend fun download(
        repository: String,
        filename: String,
        expectedSizeBytes: Long,
        shouldPause: () -> Boolean,
        shouldCancel: () -> Boolean,
        onProgress: (Float) -> Unit
    ): DownloadOutcome = withContext(dispatchers.io) {
        val dir = modelsDir()
        val finalFile = targetFile(filename)
        val tempFile = partFile(filename)

        val existingBytes = if (tempFile.exists()) tempFile.length() else 0L
        val neededBytes = (expectedSizeBytes - existingBytes).coerceAtLeast(0L) + SAFETY_BUFFER_BYTES
        val availableBytes = availableStorageBytes(dir)
        if (availableBytes < neededBytes) {
            return@withContext DownloadOutcome.Failed(
                "Insufficient storage: need ~${neededBytes / (1024 * 1024)} MB free."
            )
        }

        val initialUrl = "https://huggingface.co/$repository/resolve/main/$filename?download=true"
        var connection: HttpURLConnection? = null

        try {
            connection = openFollowingRedirects(initialUrl, existingBytes)
            val responseCode = connection.responseCode

            val isResumed = responseCode == HttpURLConnection.HTTP_PARTIAL && existingBytes > 0L
            if (responseCode != HttpURLConnection.HTTP_OK && responseCode != HttpURLConnection.HTTP_PARTIAL) {
                return@withContext DownloadOutcome.Failed("Server returned HTTP $responseCode.")
            }

            if (!isResumed && tempFile.exists()) {
                tempFile.delete()
            }

            val contentLength = connection.contentLengthLong
            val totalBytes = when {
                isResumed && contentLength > 0L -> existingBytes + contentLength
                contentLength > 0L -> contentLength
                else -> expectedSizeBytes
            }

            var downloaded = if (isResumed) existingBytes else 0L
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)

            connection.inputStream.use { input ->
                FileOutputStream(tempFile, isResumed).use { output ->
                    while (currentCoroutineContext().isActive) {
                        if (shouldCancel()) {
                            tempFile.delete()
                            return@withContext DownloadOutcome.Cancelled
                        }
                        if (shouldPause()) {
                            return@withContext DownloadOutcome.Paused
                        }

                        val bytesRead = input.read(buffer)
                        if (bytesRead == -1) break

                        output.write(buffer, 0, bytesRead)
                        downloaded += bytesRead
                        if (totalBytes > 0L) {
                            onProgress((downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 0.99f))
                        }
                    }
                }
            }

            if (shouldCancel()) {
                tempFile.delete()
                return@withContext DownloadOutcome.Cancelled
            }
            if (shouldPause()) {
                return@withContext DownloadOutcome.Paused
            }

            if (!hasValidGgufHeader(tempFile)) {
                tempFile.delete()
                return@withContext DownloadOutcome.Failed("Downloaded file failed GGUF integrity check.")
            }

            if (finalFile.exists()) finalFile.delete()
            if (!tempFile.renameTo(finalFile)) {
                tempFile.copyTo(finalFile, overwrite = true)
                tempFile.delete()
            }

            onProgress(1f)
            DownloadOutcome.Completed(finalFile, finalFile.length())
        } catch (t: Throwable) {
            Timber.e(t, "GGUF download failed for $repository/$filename")
            DownloadOutcome.Failed(t.message ?: "Download failed due to a network error.")
        } finally {
            connection?.disconnect()
        }
    }

    private fun openFollowingRedirects(startUrl: String, rangeStartBytes: Long): HttpURLConnection {
        var currentUrl = startUrl
        repeat(MAX_REDIRECTS) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 15_000
                readTimeout = 30_000
                setRequestProperty("User-Agent", "KoolGPT-Android/1.0")
                if (rangeStartBytes > 0L) {
                    setRequestProperty("Range", "bytes=$rangeStartBytes-")
                }
            }
            val code = conn.responseCode
            if (code in 300..399) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) {
                    throw IllegalStateException("Redirect without Location header")
                }
                currentUrl = URL(URL(currentUrl), location).toString()
            } else {
                return conn
            }
        }
        throw IllegalStateException("Too many redirects while downloading model")
    }

    private fun availableStorageBytes(dir: File): Long {
        val stat = StatFs(dir.absolutePath)
        return stat.availableBytes
    }

    internal fun hasValidGgufHeader(file: File): Boolean {
        if (!file.exists() || file.length() < 1024L) return false
        return try {
            RandomAccessFile(file, "r").use { raf ->
                val magic = ByteArray(4)
                raf.read(magic) == 4 &&
                    magic[0] == 'G'.code.toByte() &&
                    magic[1] == 'G'.code.toByte() &&
                    magic[2] == 'U'.code.toByte() &&
                    magic[3] == 'F'.code.toByte()
            }
        } catch (_: Throwable) {
            false
        }
    }

    private companion object {
        const val MAX_REDIRECTS = 6
        const val SAFETY_BUFFER_BYTES = 64L * 1024L * 1024L
        const val DEFAULT_BUFFER_SIZE = 32 * 1024
    }
}
