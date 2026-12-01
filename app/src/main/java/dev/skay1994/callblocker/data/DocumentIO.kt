package dev.skay1994.callblocker.data

import android.content.Context
import android.net.Uri
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

sealed interface DocumentContent {
    data class Text(val value: String) : DocumentContent
    data object TooLarge : DocumentContent
    data object Unreadable : DocumentContent
}

interface DocumentIO {
    suspend fun read(uri: Uri): DocumentContent
    suspend fun write(uri: Uri, content: String): Boolean
}

class ContentResolverDocumentIO(context: Context) : DocumentIO {

    private val contentResolver = context.applicationContext.contentResolver

    override suspend fun read(uri: Uri): DocumentContent = withContext(Dispatchers.IO) {
        val stream = runCatching { contentResolver.openInputStream(uri) }.getOrNull()
            ?: return@withContext DocumentContent.Unreadable

        runCatching {
            stream.use { input ->
                val buffer = ByteArray(BUFFER_SIZE)
                val output = ByteArrayOutputStream()
                while (true) {
                    val read = input.read(buffer)
                    if (read == END_OF_STREAM) break
                    if (output.size() + read > MAX_BYTES) return@use DocumentContent.TooLarge
                    output.write(buffer, 0, read)
                }
                DocumentContent.Text(output.toByteArray().toString(Charsets.UTF_8))
            }
        }.getOrDefault(DocumentContent.Unreadable)
    }

    override suspend fun write(uri: Uri, content: String): Boolean = withContext(Dispatchers.IO) {
        val stream = runCatching { contentResolver.openOutputStream(uri) }.getOrNull()
            ?: return@withContext false

        runCatching {
            stream.use { output -> output.write(content.toByteArray()) }
            true
        }.getOrDefault(false)
    }

    private companion object {
        const val MAX_BYTES = 2 * 1024 * 1024
        const val BUFFER_SIZE = 8 * 1024
        const val END_OF_STREAM = -1
    }
}
