package com.example.data.local

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Copies user-selected reference screenshots from the zero-permission Android Photo Picker
 * into app-private internal storage so they persist reliably across app restarts.
 */
object BackgroundImageStore {
    private const val DIR_NAME = "layout_backgrounds"

    suspend fun importScreenshot(context: Context, layoutId: String, uri: Uri): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val dir = File(context.filesDir, DIR_NAME).apply { mkdirs() }
                // Clean up previous versions for the same layoutId to save space
                dir.listFiles()?.filter { it.name.startsWith("${layoutId}_") }?.forEach { it.delete() }
                val dest = File(dir, "${layoutId}_${System.currentTimeMillis()}.img")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    dest.outputStream().use { output ->
                        input.copyTo(output)
                    }
                } ?: return@withContext null
                dest.absolutePath
            }.getOrNull()
        }

    fun deleteFileQuietly(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching {
            val file = File(path)
            if (file.exists()) file.delete()
        }
    }
}
