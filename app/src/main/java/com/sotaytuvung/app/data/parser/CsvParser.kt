package com.sotaytuvung.app.data.parser

import java.nio.charset.StandardCharsets

/**
 * Lightweight UTF-8 / UTF-8 BOM CSV parser supporting quoted fields, escaped quotes,
 * embedded newlines, and auto-detected delimiter (comma, semicolon, or tab).
 */
object CsvParser {

    fun parse(bytes: ByteArray, sheetName: String = "vocab"): ParsedSheet {
        var text = String(bytes, StandardCharsets.UTF_8)
        if (text.startsWith("\uFEFF")) {
            text = text.substring(1)
        }
        if (text.isBlank()) {
            return ParsedSheet(name = sheetName, rowsByNumber = LinkedHashMap())
        }

        val delimiter = detectDelimiter(text)
        val allRows = parseRows(text, delimiter)
        val rowsMap = LinkedHashMap<Int, List<String>>()
        allRows.forEachIndexed { idx, row ->
            if (row.any { it.isNotBlank() }) {
                rowsMap[idx + 1] = row.map { it.trim() }
            }
        }

        val headerEntry = rowsMap.entries.firstOrNull()
        val headerRowNo = headerEntry?.key ?: 1
        val headers = headerEntry?.value ?: emptyList()

        return ParsedSheet(
            name = sheetName,
            rowsByNumber = rowsMap,
            embeddedImages = emptyList(),
            headerRowNumber = headerRowNo,
            headers = headers
        )
    }

    private fun detectDelimiter(text: String): Char {
        val firstLine = text.lineSequence().firstOrNull { it.isNotBlank() } ?: return ','
        var inQuotes = false
        var commas = 0
        var semis = 0
        var tabs = 0
        for (ch in firstLine) {
            when {
                ch == '"' -> inQuotes = !inQuotes
                !inQuotes && ch == ',' -> commas++
                !inQuotes && ch == ';' -> semis++
                !inQuotes && ch == '\t' -> tabs++
            }
        }
        return when {
            tabs >= commas && tabs >= semis && tabs > 0 -> '\t'
            semis > commas -> ';'
            else -> ','
        }
    }

    private fun parseRows(text: String, delimiter: Char): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        var currentRow = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var i = 0
        val len = text.length

        while (i < len) {
            val ch = text[i]
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < len && text[i + 1] == '"') {
                        field.append('"')
                        i++
                    } else {
                        inQuotes = false
                    }
                } else {
                    field.append(ch)
                }
            } else {
                when (ch) {
                    '"' -> inQuotes = true
                    delimiter -> {
                        currentRow.add(field.toString())
                        field.clear()
                    }
                    '\r' -> {
                        currentRow.add(field.toString())
                        field.clear()
                        rows.add(currentRow)
                        currentRow = mutableListOf()
                        if (i + 1 < len && text[i + 1] == '\n') i++
                    }
                    '\n' -> {
                        currentRow.add(field.toString())
                        field.clear()
                        rows.add(currentRow)
                        currentRow = mutableListOf()
                    }
                    else -> field.append(ch)
                }
            }
            i++
        }

        if (field.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(field.toString())
            rows.add(currentRow)
        }
        return rows
    }
}
