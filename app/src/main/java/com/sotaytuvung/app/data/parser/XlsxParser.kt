package com.sotaytuvung.app.data.parser

import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.Locale
import java.util.zip.ZipInputStream

/**
 * Zero-dependency OOXML (.xlsx) parser using Android's ZipInputStream + XmlPullParser.
 * Supports:
 * - Multiple sheets (mapped via xl/workbook.xml + xl/_rels/workbook.xml.rels)
 * - Shared strings with rich-text <r><t> concatenation
 * - Cell coordinate mapping (t="s", t="inlineStr", t="str", t="b", numeric, sparse empty cells)
 * - Floating anchored images via xl/worksheets/_rels/ -> xl/drawings/ -> xl/media/
 *   (twoCellAnchor uses vertical midpoint row (fromRow + toRow) / 2; oneCellAnchor uses fromRow)
 * - Best-effort Excel 365 "Place in Cell" images via vm attribute -> xl/metadata.xml ->
 *   xl/richData/rdrichvalue.xml -> xl/richData/richValueRel.xml -> _rels -> xl/media/
 */
object XlsxParser {

    private data class WorkbookSheetRef(
        val name: String,
        val rId: String,
        val sheetPath: String
    )

    private data class Relationship(
        val id: String,
        val type: String,
        val target: String
    )

    private data class SheetParseData(
        val rows: LinkedHashMap<Int, List<String>>,
        val vmRowMap: Map<Int, Int> // 1-based row -> 1-based vm index
    )

    fun parse(xlsxBytes: ByteArray, fileName: String): ParsedImportBundle {
        val entries = readZipEntries(xlsxBytes)
        val warnings = mutableListOf<String>()

        val sharedStrings = entries["xl/sharedstrings.xml"]?.let { parseSharedStrings(it) }
            ?: emptyList()

        val workbookXml = entries["xl/workbook.xml"]
            ?: return ParsedImportBundle(
                fileName = fileName,
                defaultDeckTitle = fileName.substringBeforeLast('.').ifBlank { "Bài học mới" },
                sheets = emptyList(),
                warnings = listOf("File .xlsx không hợp lệ (thiếu xl/workbook.xml).")
            )

        val wbRels = entries["xl/_rels/workbook.xml.rels"]?.let { parseRelationships(it) }
            ?: emptyMap()

        val sheetRefs = parseWorkbookSheets(workbookXml).mapNotNull { (name, rId) ->
            val rel = wbRels[rId] ?: return@mapNotNull null
            val path = resolveZipPath("xl/workbook.xml", rel.target)
            WorkbookSheetRef(name = name, rId = rId, sheetPath = path)
        }

        // Pre-parse Excel 365 Place-in-Cell metadata (best-effort)
        val vmToMediaPath: Map<Int, String> = runCatching {
            parseRichDataVmToMedia(entries)
        }.getOrDefault(emptyMap())

        val parsedSheets = mutableListOf<ParsedSheet>()
        var imageCounter = 0

        for (ref in sheetRefs) {
            val sheetBytes = entries[ref.sheetPath.lowercase(Locale.ROOT)] ?: continue
            val sheetData = parseWorksheet(sheetBytes, sharedStrings)

            val headerEntry = sheetData.rows.entries.firstOrNull { (_, cells) ->
                cells.any { it.isNotBlank() }
            }
            val headerRowNo = headerEntry?.key ?: 1
            val headers = headerEntry?.value ?: emptyList()

            val embeddedImages = mutableListOf<ParsedEmbeddedImage>()
            val usedVmRows = mutableSetOf<Int>()

            // 1. Floating anchored images (xl/worksheets/_rels/sheetN.xml.rels -> xl/drawings/...)
            val sheetRelsPath = relsPathFor(ref.sheetPath)
            val sheetRels = entries[sheetRelsPath.lowercase(Locale.ROOT)]?.let { parseRelationships(it) }
                ?: emptyMap()

            val drawingRels = sheetRels.values.filter {
                it.type.lowercase(Locale.ROOT).contains("drawing")
            }

            val referencedMediaPaths = mutableSetOf<String>()
            for (dRel in drawingRels) {
                val drawingPath = resolveZipPath(ref.sheetPath, dRel.target)
                val drawingBytes = entries[drawingPath.lowercase(Locale.ROOT)] ?: continue
                val dRelsPath = relsPathFor(drawingPath)
                val dRels = entries[dRelsPath.lowercase(Locale.ROOT)]?.let { parseRelationships(it) }
                    ?: emptyMap()

                val anchors = parseDrawingAnchors(drawingBytes)
                for ((embedId, row0Based) in anchors) {
                    val mediaRel = dRels[embedId] ?: continue
                    val mediaPath = resolveZipPath(drawingPath, mediaRel.target)
                    val mediaBytes = entries[mediaPath.lowercase(Locale.ROOT)] ?: continue
                    referencedMediaPaths.add(mediaPath.lowercase(Locale.ROOT))
                    imageCounter++
                    val row1Based = row0Based + 1
                    embeddedImages.add(
                        ParsedEmbeddedImage(
                            id = "img_${imageCounter}_${ref.name}",
                            sourceName = mediaPath.substringAfterLast('/'),
                            bytes = mediaBytes,
                            rowNumber1Based = if (row1Based > headerRowNo) row1Based else null
                        )
                    )
                }
            }

            // 2. Best-effort Excel 365 "Place in Cell" images via vm attribute
            if (vmToMediaPath.isNotEmpty() && sheetData.vmRowMap.isNotEmpty()) {
                for ((row1Based, vmIndex) in sheetData.vmRowMap) {
                    val mediaPath = vmToMediaPath[vmIndex] ?: continue
                    val lowerPath = mediaPath.lowercase(Locale.ROOT)
                    if (lowerPath in referencedMediaPaths) continue
                    val mediaBytes = entries[lowerPath] ?: continue
                    if (!usedVmRows.add(row1Based)) continue
                    referencedMediaPaths.add(lowerPath)
                    imageCounter++
                    embeddedImages.add(
                        ParsedEmbeddedImage(
                            id = "rich_${imageCounter}_${ref.name}",
                            sourceName = mediaPath.substringAfterLast('/'),
                            bytes = mediaBytes,
                            rowNumber1Based = if (row1Based > headerRowNo) row1Based else null
                        )
                    )
                }
            }

            parsedSheets.add(
                ParsedSheet(
                    name = ref.name,
                    rowsByNumber = sheetData.rows,
                    embeddedImages = embeddedImages,
                    headerRowNumber = headerRowNo,
                    headers = headers
                )
            )
        }

        val unmappedCount = parsedSheets.sumOf { s -> s.embeddedImages.count { it.rowNumber1Based == null } }
        if (unmappedCount > 0) {
            warnings.add("Có $unmappedCount ảnh nhúng chưa khớp tự động được dòng — bạn có thể gắn lại thủ công bên dưới.")
        }

        return ParsedImportBundle(
            fileName = fileName,
            defaultDeckTitle = fileName.substringBeforeLast('.').ifBlank { "Bài học mới" },
            sheets = parsedSheets,
            warnings = warnings
        )
    }

    private fun readZipEntries(zipBytes: ByteArray): Map<String, ByteArray> {
        val result = LinkedHashMap<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
            var entry = zis.nextEntry
            val buffer = ByteArray(8192)
            while (entry != null) {
                if (!entry.isDirectory) {
                    val normalized = entry.name.replace('\\', '/').trimStart('/').lowercase(Locale.ROOT)
                    val out = ByteArrayOutputStream()
                    var total = 0
                    var read: Int
                    while (zis.read(buffer).also { read = it } != -1) {
                        total += read
                        // Safety cap per entry: 20 MB
                        if (total > 20 * 1024 * 1024) break
                        out.write(buffer, 0, read)
                    }
                    result[normalized] = out.toByteArray()
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        return result
    }

    private fun newParser(bytes: ByteArray): XmlPullParser {
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(ByteArrayInputStream(bytes), "UTF-8")
        return parser
    }

    private fun localName(tag: String?): String = tag?.substringAfter(':').orEmpty()

    private fun attrValue(parser: XmlPullParser, localAttr: String): String? {
        for (i in 0 until parser.attributeCount) {
            if (localName(parser.getAttributeName(i)) == localAttr) {
                return parser.getAttributeValue(i)
            }
        }
        return null
    }

    private fun parseRelationships(xmlBytes: ByteArray): Map<String, Relationship> {
        val rels = LinkedHashMap<String, Relationship>()
        val parser = newParser(xmlBytes)
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG && localName(parser.name) == "Relationship") {
                val id = attrValue(parser, "Id")
                val type = attrValue(parser, "Type").orEmpty()
                val target = attrValue(parser, "Target")
                if (!id.isNullOrBlank() && !target.isNullOrBlank()) {
                    rels[id] = Relationship(id, type, target)
                }
            }
            event = parser.next()
        }
        return rels
    }

    private fun parseWorkbookSheets(xmlBytes: ByteArray): List<Pair<String, String>> {
        val sheets = mutableListOf<Pair<String, String>>()
        val parser = newParser(xmlBytes)
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG && localName(parser.name) == "sheet") {
                val name = attrValue(parser, "name")
                val rId = attrValue(parser, "id")
                if (!name.isNullOrBlank() && !rId.isNullOrBlank()) {
                    sheets.add(name to rId)
                }
            }
            event = parser.next()
        }
        return sheets
    }

    private fun parseSharedStrings(xmlBytes: ByteArray): List<String> {
        val list = mutableListOf<String>()
        val parser = newParser(xmlBytes)
        var event = parser.eventType
        var inSi = false
        var inPhonetic = false
        var inText = false
        val sb = StringBuilder()

        while (event != XmlPullParser.END_DOCUMENT) {
            val tag = localName(parser.name)
            when (event) {
                XmlPullParser.START_TAG -> when (tag) {
                    "si" -> {
                        inSi = true
                        sb.clear()
                    }
                    "rPh" -> if (inSi) inPhonetic = true
                    "t" -> if (inSi && !inPhonetic) inText = true
                }
                XmlPullParser.TEXT -> if (inSi && inText && !inPhonetic) {
                    sb.append(parser.text.orEmpty())
                }
                XmlPullParser.END_TAG -> when (tag) {
                    "t" -> inText = false
                    "rPh" -> inPhonetic = false
                    "si" -> {
                        list.add(sb.toString())
                        inSi = false
                    }
                }
            }
            event = parser.next()
        }
        return list
    }

    private fun parseWorksheet(xmlBytes: ByteArray, sharedStrings: List<String>): SheetParseData {
        val rows = LinkedHashMap<Int, List<String>>()
        val vmRowMap = LinkedHashMap<Int, Int>()
        val parser = newParser(xmlBytes)

        var event = parser.eventType
        var currentRowNo = 0
        val currentRowCells = mutableMapOf<Int, String>()

        var inCell = false
        var cellColIndex = 0
        var cellType = ""
        var cellVmIndex: Int? = null
        var inV = false
        var inInlineT = false
        val valueBuf = StringBuilder()

        while (event != XmlPullParser.END_DOCUMENT) {
            val tag = localName(parser.name)
            when (event) {
                XmlPullParser.START_TAG -> when (tag) {
                    "row" -> {
                        currentRowNo = attrValue(parser, "r")?.toIntOrNull() ?: (currentRowNo + 1)
                        currentRowCells.clear()
                    }
                    "c" -> {
                        inCell = true
                        val ref = attrValue(parser, "r")
                        cellColIndex = if (!ref.isNullOrBlank()) columnIndexFromRef(ref) else currentRowCells.size
                        cellType = attrValue(parser, "t").orEmpty()
                        cellVmIndex = attrValue(parser, "vm")?.toIntOrNull()
                        valueBuf.clear()
                    }
                    "v" -> if (inCell) inV = true
                    "t" -> if (inCell && cellType == "inlineStr") inInlineT = true
                }

                XmlPullParser.TEXT -> {
                    if (inCell && (inV || inInlineT)) {
                        valueBuf.append(parser.text.orEmpty())
                    }
                }

                XmlPullParser.END_TAG -> when (tag) {
                    "v" -> inV = false
                    "t" -> inInlineT = false
                    "c" -> {
                        val rawVal = valueBuf.toString()
                        val resolved = when (cellType) {
                            "s" -> rawVal.trim().toIntOrNull()?.let { sharedStrings.getOrNull(it) }.orEmpty()
                            "b" -> if (rawVal.trim() == "1") "TRUE" else "FALSE"
                            else -> rawVal
                        }.trim()
                        if (resolved.isNotEmpty()) {
                            currentRowCells[cellColIndex] = resolved
                        }
                        if (cellVmIndex != null && currentRowNo > 0) {
                            vmRowMap[currentRowNo] = cellVmIndex
                        }
                        inCell = false
                        cellVmIndex = null
                    }
                    "row" -> {
                        if (currentRowCells.isNotEmpty() || vmRowMap.containsKey(currentRowNo)) {
                            val maxCol = currentRowCells.keys.maxOrNull() ?: -1
                            val denseList = if (maxCol >= 0) {
                                List(maxCol + 1) { idx -> currentRowCells[idx].orEmpty() }
                            } else {
                                emptyList()
                            }
                            if (denseList.any { it.isNotBlank() }) {
                                rows[currentRowNo] = denseList
                            }
                        }
                    }
                }
            }
            event = parser.next()
        }

        return SheetParseData(rows = rows, vmRowMap = vmRowMap)
    }

    /**
     * Parses drawing XML and returns list of (r:embedId, targetRow0Based).
     * - twoCellAnchor: vertical center row = (fromRow + toRow) / 2
     * - oneCellAnchor: fromRow
     */
    private fun parseDrawingAnchors(xmlBytes: ByteArray): List<Pair<String, Int>> {
        val result = mutableListOf<Pair<String, Int>>()
        val parser = newParser(xmlBytes)
        var event = parser.eventType

        var anchorType: String? = null
        var inFrom = false
        var inTo = false
        var inRow = false
        var fromRow: Int? = null
        var toRow: Int? = null
        var embedId: String? = null
        val textBuf = StringBuilder()

        while (event != XmlPullParser.END_DOCUMENT) {
            val tag = localName(parser.name)
            when (event) {
                XmlPullParser.START_TAG -> when (tag) {
                    "twoCellAnchor", "oneCellAnchor" -> {
                        anchorType = tag
                        fromRow = null
                        toRow = null
                        embedId = null
                    }
                    "from" -> if (anchorType != null) inFrom = true
                    "to" -> if (anchorType != null) inTo = true
                    "row" -> if (inFrom || inTo) {
                        inRow = true
                        textBuf.clear()
                    }
                    "blip" -> if (anchorType != null) {
                        val emb = attrValue(parser, "embed")
                        if (!emb.isNullOrBlank()) embedId = emb
                    }
                }

                XmlPullParser.TEXT -> if (inRow) textBuf.append(parser.text.orEmpty())

                XmlPullParser.END_TAG -> when (tag) {
                    "row" -> {
                        if (inRow) {
                            val parsedRow = textBuf.toString().trim().toIntOrNull()
                            if (inFrom) fromRow = parsedRow
                            if (inTo) toRow = parsedRow
                            inRow = false
                        }
                    }
                    "from" -> inFrom = false
                    "to" -> inTo = false
                    "twoCellAnchor", "oneCellAnchor" -> {
                        val emb = embedId
                        val fr = fromRow
                        if (!emb.isNullOrBlank() && fr != null) {
                            val targetRow = if (tag == "twoCellAnchor" && toRow != null && toRow >= fr) {
                                (fr + toRow) / 2
                            } else {
                                fr
                            }
                            result.add(emb to targetRow)
                        }
                        anchorType = null
                    }
                }
            }
            event = parser.next()
        }
        return result
    }

    /**
     * Best-effort Excel 365 Place-in-Cell image mapping:
     * vm (1-based) -> xl/metadata.xml (<valueMetadata><bk><rc v="..."/></bk>) -> rvIndex (0-based)
     * -> xl/richData/rdrichvalue.xml (rich value rel index)
     * -> xl/richData/richValueRel.xml (<rel r:id="..."/>)
     * -> xl/richData/_rels/richValueRel.xml.rels -> xl/media/...
     */
    private fun parseRichDataVmToMedia(entries: Map<String, ByteArray>): Map<Int, String> {
        val metadataBytes = entries["xl/metadata.xml"] ?: return emptyMap()
        val richValueBytes = entries["xl/richdata/rdrichvalue.xml"] ?: return emptyMap()
        val richRelXmlBytes = entries["xl/richdata/richvaluerel.xml"] ?: return emptyMap()
        val richRelRelsBytes = entries["xl/richdata/_rels/richvaluerel.xml.rels"] ?: return emptyMap()

        val rels = parseRelationships(richRelRelsBytes)
        val orderedRelIds = mutableListOf<String>()
        run {
            val p = newParser(richRelXmlBytes)
            var e = p.eventType
            while (e != XmlPullParser.END_DOCUMENT) {
                if (e == XmlPullParser.START_TAG && localName(p.name) == "rel") {
                    attrValue(p, "id")?.let { orderedRelIds.add(it) }
                }
                e = p.next()
            }
        }
        if (orderedRelIds.isEmpty()) return emptyMap()

        // Parse rdrichvalue.xml: each <rv> has child <v> elements; first integer index maps to richValueRel
        val rvFirstIndices = mutableListOf<Int>()
        run {
            val p = newParser(richValueBytes)
            var e = p.eventType
            var inRv = false
            var inV = false
            var foundFirst = false
            val buf = StringBuilder()
            while (e != XmlPullParser.END_DOCUMENT) {
                val tag = localName(p.name)
                when (e) {
                    XmlPullParser.START_TAG -> when (tag) {
                        "rv" -> { inRv = true; foundFirst = false }
                        "v" -> if (inRv && !foundFirst) { inV = true; buf.clear() }
                    }
                    XmlPullParser.TEXT -> if (inV) buf.append(p.text.orEmpty())
                    XmlPullParser.END_TAG -> when (tag) {
                        "v" -> if (inV) {
                            val idx = buf.toString().trim().toIntOrNull()
                            if (idx != null) {
                                rvFirstIndices.add(idx)
                                foundFirst = true
                            }
                            inV = false
                        }
                        "rv" -> {
                            if (!foundFirst) rvFirstIndices.add(-1)
                            inRv = false
                        }
                    }
                }
                e = p.next()
            }
        }

        // Parse metadata.xml valueMetadata entries (1-based index -> rv index)
        val vmToRv = LinkedHashMap<Int, Int>()
        run {
            val p = newParser(metadataBytes)
            var e = p.eventType
            var inValueMetadata = false
            var bkCounter = 0
            while (e != XmlPullParser.END_DOCUMENT) {
                val tag = localName(p.name)
                when (e) {
                    XmlPullParser.START_TAG -> when (tag) {
                        "valueMetadata" -> { inValueMetadata = true; bkCounter = 0 }
                        "bk" -> if (inValueMetadata) bkCounter++
                        "rc" -> if (inValueMetadata && bkCounter > 0) {
                            val v = attrValue(p, "v")?.toIntOrNull()
                            if (v != null && !vmToRv.containsKey(bkCounter)) {
                                vmToRv[bkCounter] = v
                            }
                        }
                    }
                    XmlPullParser.END_TAG -> if (tag == "valueMetadata") inValueMetadata = false
                }
                e = p.next()
            }
        }

        val vmToMedia = LinkedHashMap<Int, String>()
        for ((vmIdx, rvIdx) in vmToRv) {
            val relPos = rvFirstIndices.getOrNull(rvIdx) ?: continue
            val rId = orderedRelIds.getOrNull(relPos) ?: continue
            val rel = rels[rId] ?: continue
            val mediaPath = resolveZipPath("xl/richData/richValueRel.xml", rel.target)
            if (entries.containsKey(mediaPath.lowercase(Locale.ROOT))) {
                vmToMedia[vmIdx] = mediaPath
            }
        }
        return vmToMedia
    }

    private fun columnIndexFromRef(cellRef: String): Int {
        var idx = 0
        for (ch in cellRef) {
            if (ch.isLetter()) {
                idx = idx * 26 + (ch.uppercaseChar() - 'A' + 1)
            } else {
                break
            }
        }
        return (idx - 1).coerceAtLeast(0)
    }

    private fun relsPathFor(partPath: String): String {
        val clean = partPath.replace('\\', '/').trimStart('/')
        val dir = clean.substringBeforeLast('/', "")
        val file = clean.substringAfterLast('/')
        return if (dir.isEmpty()) "_rels/$file.rels" else "$dir/_rels/$file.rels"
    }

    private fun resolveZipPath(baseFile: String, target: String): String {
        val cleanTarget = target.replace('\\', '/')
        if (cleanTarget.startsWith("/")) {
            return cleanTarget.trimStart('/')
        }
        val baseDir = baseFile.replace('\\', '/').substringBeforeLast('/', "")
        val combined = if (baseDir.isEmpty()) cleanTarget else "$baseDir/$cleanTarget"
        val segments = mutableListOf<String>()
        for (part in combined.split('/')) {
            when (part) {
                "", "." -> Unit
                ".." -> if (segments.isNotEmpty()) segments.removeAt(segments.lastIndex)
                else -> segments.add(part)
            }
        }
        return segments.joinToString("/")
    }
}
