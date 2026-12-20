package com.vm.utilities.core.export

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

object CsvExporter {
    fun escapeCell(value: String): String {
        val needsQuote = value.contains(',') || value.contains('"') || value.contains('\n')
        return if (needsQuote) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }

    fun writeCsvToCache(context: Context, fileName: String, headers: List<String>, rows: List<List<String>>): Uri {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, fileName)
        val content = buildString {
            appendLine(headers.joinToString(",") { escapeCell(it) })
            rows.forEach { row ->
                appendLine(row.joinToString(",") { escapeCell(it) })
            }
        }
        file.writeText(content, Charsets.UTF_8)
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    fun writeCsvToUri(context: Context, uri: Uri, headers: List<String>, rows: List<List<String>>): Boolean {
        return runCatching {
            val content = buildString {
                appendLine(headers.joinToString(",") { escapeCell(it) })
                rows.forEach { row ->
                    appendLine(row.joinToString(",") { escapeCell(it) })
                }
            }
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(content.toByteArray(Charsets.UTF_8))
            } ?: return false
            true
        }.getOrDefault(false)
    }
}
