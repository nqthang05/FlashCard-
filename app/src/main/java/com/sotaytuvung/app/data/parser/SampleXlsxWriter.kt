package com.sotaytuvung.app.data.parser

import java.io.OutputStream
import java.nio.charset.StandardCharsets
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Writes a standards-compliant 2-sheet OOXML (.xlsx) template containing `vocab` and `exercises`
 * using zero external libraries (pure ZipOutputStream + inlineStr cells).
 */
object SampleXlsxWriter {

    fun writeSampleTemplate(outputStream: OutputStream) {
        val vocabRows = listOf(
            listOf("lesson", "word", "meaning", "pos", "ipa", "example", "example_meaning", "image_file", "image_url", "image_prompt", "level_tag"),
            listOf(
                "Day 01",
                "schedule",
                "Lịch trình, thời gian biểu",
                "Danh từ",
                "/ˈʃedjuːl/",
                "We need to keep the project on schedule.",
                "Chúng ta cần giữ dự án đúng lịch trình.",
                "",
                "",
                "minimalist calendar and clock",
                "TOEIC 500"
            ),
            listOf(
                "Day 01",
                "be in charge of",
                "Phụ trách, đảm nhiệm",
                "Cụm từ",
                "/bi ɪn tʃɑːrdʒ əv/",
                "Lan is in charge of the design review.",
                "Lan phụ trách buổi duyệt thiết kế.",
                "",
                "",
                "person leading a meeting whiteboard",
                "TOEIC 550"
            ),
            listOf(
                "Day 02",
                "improve",
                "Cải thiện, nâng cao",
                "Động từ",
                "/ɪmˈpruːv/",
                "Daily practice will improve your memory.",
                "Luyện tập mỗi ngày sẽ cải thiện trí nhớ.",
                "",
                "",
                "upward growth arrow with leaves",
                "TOEIC 500"
            )
        )

        val exerciseRows = listOf(
            listOf("lesson", "order_no", "type", "question", "base_word", "answer", "distractors", "form_hint"),
            listOf(
                "Day 01",
                "1",
                "both",
                "Please send me the updated ___ before noon.",
                "schedule",
                "schedule",
                "deadline|contract|report",
                "N số ít"
            ),
            listOf(
                "Day 01",
                "2",
                "both",
                "Ms. Lan is currently ___ the new marketing plan.",
                "be in charge of",
                "in charge of/be in charge of",
                "interested in|made of|famous for",
                "cụm giới từ"
            ),
            listOf(
                "Day 02",
                "1",
                "fill_blank",
                "She has ___ her pronunciation a lot this month.",
                "improve",
                "improved",
                "",
                "V3/ed"
            )
        )

        ZipOutputStream(outputStream).use { zos ->
            putXml(zos, "[Content_Types].xml", contentTypesXml())
            putXml(zos, "_rels/.rels", rootRelsXml())
            putXml(zos, "xl/workbook.xml", workbookXml())
            putXml(zos, "xl/_rels/workbook.xml.rels", workbookRelsXml())
            putXml(zos, "xl/styles.xml", stylesXml())
            putXml(zos, "xl/worksheets/sheet1.xml", worksheetXml(vocabRows))
            putXml(zos, "xl/worksheets/sheet2.xml", worksheetXml(exerciseRows))
        }
    }

    private fun putXml(zos: ZipOutputStream, entryName: String, content: String) {
        val entry = ZipEntry(entryName)
        zos.putNextEntry(entry)
        zos.write(content.toByteArray(StandardCharsets.UTF_8))
        zos.closeEntry()
    }

    private fun contentTypesXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/worksheets/sheet2.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
</Types>"""

    private fun rootRelsXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

    private fun workbookXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"
          xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="vocab" sheetId="1" r:id="rId1"/>
    <sheet name="exercises" sheetId="2" r:id="rId2"/>
  </sheets>
</workbook>"""

    private fun workbookRelsXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet2.xml"/>
  <Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""

    private fun stylesXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <fonts count="2">
    <font><sz val="11"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><color rgb="FFFAF8F2"/><name val="Calibri"/></font>
  </fonts>
  <fills count="3">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF36423E"/></patternFill></fill>
  </fills>
  <borders count="1">
    <border><left/><right/><top/><bottom/><diagonal/></border>
  </borders>
  <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
  <cellXfs count="2">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0" applyAlignment="1"><alignment wrapText="1" vertical="center"/></xf>
    <xf numFmtId="0" fontId="1" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
  </cellXfs>
</styleSheet>"""

    private fun worksheetXml(rows: List<List<String>>): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""")
        rows.forEachIndexed { rIdx, row ->
            val rowNo = rIdx + 1
            val styleAttr = if (rIdx == 0) """ s="1"""" else """ s="0""""
            val heightAttr = if (rIdx == 0) """ ht="24" customHeight="1"""" else """ ht="28" customHeight="1""""
            sb.append("""<row r="$rowNo"$heightAttr>""")
            row.forEachIndexed { cIdx, cellValue ->
                val ref = "${columnLetter(cIdx)}$rowNo"
                sb.append("""<c r="$ref" t="inlineStr"$styleAttr><is><t xml:space="preserve">""")
                sb.append(escapeXml(cellValue))
                sb.append("</t></is></c>")
            }
            sb.append("</row>")
        }
        sb.append("</sheetData></worksheet>")
        return sb.toString()
    }

    private fun columnLetter(index0Based: Int): String {
        var n = index0Based
        val sb = StringBuilder()
        do {
            val rem = n % 26
            sb.append(('A'.code + rem).toChar())
            n = (n / 26) - 1
        } while (n >= 0)
        return sb.reverse().toString()
    }

    private fun escapeXml(text: String): String {
        return text
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
    }
}
