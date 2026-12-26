package com.example.gd

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.charset.StandardCharsets

data class ExportResult(
    val displayPath: String,
    val fileName: String,
    val sizeBytes: Int,
    val uri: Uri?,
)

/**
 * Exports Geometry Dash 2.2 (.gmd) files using zero-permission MediaStore.Downloads
 * on Android 10+ and SAF fallback for legacy API levels, plus FileProvider sharing.
 */
object GdFileExporter {

    private const val SUBFOLDER = "DashForgeAI"

    fun buildSafeFileName(levelName: String): String {
        val cleaned = levelName.trim()
            .replace(Regex("[^a-zA-Z0-9\\u0600-\\u06FF_-]+"), "_")
            .trim('_')
            .take(40)
            .ifBlank { "dashforge_level" }
        return "${cleaned}_gd22.gmd"
    }

    suspend fun saveToDownloads(context: Context, level: GdLevel): Result<ExportResult> =
        withContext(Dispatchers.IO) {
            runCatching {
                val xml = GdLevelCodec.encodeToGmdXml(level)
                val bytes = xml.toByteArray(StandardCharsets.UTF_8)
                val fileName = buildSafeFileName(level.name)

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val resolver = context.contentResolver
                    val values = ContentValues().apply {
                        put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                        put(MediaStore.Downloads.MIME_TYPE, "application/octet-stream")
                        put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/$SUBFOLDER")
                        put(MediaStore.Downloads.IS_PENDING, 1)
                    }
                    val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                        ?: error("تعذّر إنشاء الملف في مجلد التنزيلات.")
                    resolver.openOutputStream(uri)?.use { out ->
                        out.write(bytes)
                        out.flush()
                    } ?: error("تعذّر الكتابة إلى الملف.")
                    values.clear()
                    values.put(MediaStore.Downloads.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)

                    ExportResult(
                        displayPath = "Downloads/$SUBFOLDER/$fileName",
                        fileName = fileName,
                        sizeBytes = bytes.size,
                        uri = uri,
                    )
                } else {
                    val dir = File(context.filesDir, "levels").apply { mkdirs() }
                    val file = File(dir, fileName)
                    file.writeBytes(bytes)
                    val uri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        file,
                    )
                    ExportResult(
                        displayPath = "files/levels/$fileName",
                        fileName = fileName,
                        sizeBytes = bytes.size,
                        uri = uri,
                    )
                }
            }
        }

    suspend fun writeToUri(context: Context, uri: Uri, level: GdLevel): Result<ExportResult> =
        withContext(Dispatchers.IO) {
            runCatching {
                val xml = GdLevelCodec.encodeToGmdXml(level)
                val bytes = xml.toByteArray(StandardCharsets.UTF_8)
                val fileName = buildSafeFileName(level.name)
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(bytes)
                    out.flush()
                } ?: error("تعذّر حفظ الملف في المسار المختار.")
                ExportResult(
                    displayPath = fileName,
                    fileName = fileName,
                    sizeBytes = bytes.size,
                    uri = uri,
                )
            }
        }

    suspend fun createShareIntent(context: Context, level: GdLevel): Result<Intent> =
        withContext(Dispatchers.IO) {
            runCatching {
                val xml = GdLevelCodec.encodeToGmdXml(level)
                val fileName = buildSafeFileName(level.name)
                val cacheDir = File(context.cacheDir, "levels").apply { mkdirs() }
                val file = File(cacheDir, fileName)
                file.writeText(xml, StandardCharsets.UTF_8)
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file,
                )
                Intent(Intent.ACTION_SEND).apply {
                    type = "application/octet-stream"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, "${level.name} - Geometry Dash 2.2 (.gmd)")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }
        }
}
