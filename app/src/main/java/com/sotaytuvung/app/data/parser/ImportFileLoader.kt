package com.sotaytuvung.app.data.parser

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.Locale
import java.util.zip.ZipInputStream

/**
 * Loads .xlsx, .csv, or .zip (spreadsheet + images/) from an Android SAF content Uri.
 */
object ImportFileLoader {

    private val imageExtensions = setOf("png", "jpg", "jpeg", "webp", "bmp", "gif")

    suspend fun load(context: Context, uri: Uri): ParsedImportBundle = withContext(Dispatchers.IO) {
        val fileName = resolveFileName(context, uri) ?: "import_file"
        val ext = fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)
        val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IllegalStateException("Không thể đọc nội dung file đã chọn.")

        when (ext) {
            "csv", "tsv" -> {
                val sheet = CsvParser.parse(rawBytes, sheetName = "vocab")
                ParsedImportBundle(
                    fileName = fileName,
                    defaultDeckTitle = fileName.substringBeforeLast('.').ifBlank { "Bài học mới" },
                    sheets = listOf(sheet)
                )
            }
            "zip" -> loadZipBundle(rawBytes, fileName)
            else -> XlsxParser.parse(rawBytes, fileName)
        }
    }

    private fun loadZipBundle(zipBytes: ByteArray, fileName: String): ParsedImportBundle {
        var spreadsheetName: String? = null
        var spreadsheetBytes: ByteArray? = null
        val imagesByName = LinkedHashMap<String, ByteArray>()

        ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
            val buf = ByteArray(8192)
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    val path = entry.name.replace('\\', '/').trimStart('/')
                    val baseName = path.substringAfterLast('/')
                    val ext = baseName.substringAfterLast('.', "").lowercase(Locale.ROOT)

                    if (!baseName.startsWith("._") && !path.startsWith("__MACOSX/")) {
                        val out = ByteArrayOutputStream()
                        var total = 0
                        var read: Int
                        while (zis.read(buf).also { read = it } != -1) {
                            total += read
                            if (total > 20 * 1024 * 1024) break
                            out.write(buf, 0, read)
                        }
                        val data = out.toByteArray()

                        when {
                            (ext == "xlsx" || ext == "csv") && spreadsheetBytes == null -> {
                                spreadsheetName = baseName
                                spreadsheetBytes = data
                            }
                            ext in imageExtensions -> {
                                imagesByName[path.lowercase(Locale.ROOT)] = data
                                imagesByName[baseName.lowercase(Locale.ROOT)] = data
                            }
                        }
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        val dataBytes = spreadsheetBytes
            ?: return ParsedImportBundle(
                fileName = fileName,
                defaultDeckTitle = fileName.substringBeforeLast('.'),
                sheets = emptyList(),
                warnings = listOf("Không tìm thấy file .xlsx hoặc .csv bên trong file .zip.")
            )
        val innerName = spreadsheetName ?: "vocab.xlsx"
        val parsed = if (innerName.lowercase(Locale.ROOT).endsWith(".csv")) {
            ParsedImportBundle(
                fileName = fileName,
                defaultDeckTitle = innerName.substringBeforeLast('.').ifBlank { "Bài học mới" },
                sheets = listOf(CsvParser.parse(dataBytes, "vocab"))
            )
        } else {
            XlsxParser.parse(dataBytes, innerName)
        }

        return parsed.copy(
            fileName = fileName,
            zipImagesByName = imagesByName
        )
    }

    private fun resolveFileName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        }.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/')
    }
}
