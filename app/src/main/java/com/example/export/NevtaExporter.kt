package com.example.export

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.model.NevtaEntry
import com.example.data.model.SyncStatus
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.stringsFor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.OutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object NevtaExporter {

    private val indianLocale = Locale("hi", "IN")

    suspend fun exportCsvToCacheUri(
        context: Context,
        entries: List<NevtaEntry>,
        diaryTitle: String,
        language: AppLanguage = AppLanguage.HINDI
    ): Uri = withContext(Dispatchers.IO) {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())
        val safeTitle = diaryTitle.trim()
            .replace(Regex("[^a-zA-Z0-9_-]+"), "_")
            .trim('_')
            .ifEmpty { "NevtaDiary" }
        val file = File(exportDir, "${safeTitle}_$stamp.csv")
        file.outputStream().use { stream ->
            exportToCsv(stream, entries, language)
        }
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    suspend fun exportToCsv(
        outputStream: OutputStream,
        entries: List<NevtaEntry>,
        language: AppLanguage = AppLanguage.HINDI
    ) = withContext(Dispatchers.IO) {
        val strings = stringsFor(language)
        outputStream.use { stream ->
            // UTF-8 BOM ensures Excel opens Hindi Devanagari text cleanly without corruption
            stream.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
            val sb = StringBuilder()
            sb.appendLine(strings.csvHeader)
            var total = 0L
            val dateFmt = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
            entries.forEachIndexed { index, entry ->
                total += entry.amount
                val statusText = when (entry.syncStatus) {
                    SyncStatus.SYNCED -> strings.csvStatusSynced
                    SyncStatus.PENDING -> strings.csvStatusPending
                }
                val serial = if (entry.serialNumber > 0) entry.serialNumber else index + 1
                val addedBy = entry.addedByName.ifBlank { entry.addedByEmail }
                sb.appendLine(
                    listOf(
                        serial.toString(),
                        csvEscape(entry.guestName),
                        csvEscape(entry.villageOrAddress),
                        entry.amount.toString(),
                        csvEscape(entry.giftItem),
                        csvEscape(entry.eventName),
                        csvEscape(addedBy),
                        csvEscape(dateFmt.format(Date(entry.timestamp))),
                        csvEscape(statusText)
                    ).joinToString(",")
                )
            }
            sb.appendLine(strings.csvTotalLine(entries.size, total))
            stream.write(sb.toString().toByteArray(Charsets.UTF_8))
            stream.flush()
        }
    }

    private fun csvEscape(value: String): String {
        val clean = value.replace("\"", "\"\"").replace("\n", " ")
        return "\"$clean\""
    }

    suspend fun exportToPdf(
        context: Context,
        outputStream: OutputStream,
        entries: List<NevtaEntry>,
        familyTitle: String = "",
        language: AppLanguage = AppLanguage.HINDI
    ) = withContext(Dispatchers.IO) {
        val strings = stringsFor(language)
        val pageWidth = 595
        val pageHeight = 842
        val margin = 36f

        val notoTypeface = ResourcesCompat.getFont(context, R.font.noto_sans_devanagari) ?: Typeface.DEFAULT
        val tiroTypeface = ResourcesCompat.getFont(context, R.font.tiro_devanagari_hindi) ?: notoTypeface

        val headerBgPaint = Paint().apply { color = Color.parseColor("#620C15") }
        val goldLinePaint = Paint().apply {
            color = Color.parseColor("#D49B2A")
            strokeWidth = 2.5f
        }
        val summaryBgPaint = Paint().apply { color = Color.parseColor("#FFF4E2") }
        val rowAltPaint = Paint().apply { color = Color.parseColor("#FDF8F0") }
        val tableHeaderPaint = Paint().apply { color = Color.parseColor("#8A1C28") }
        val dividerPaint = Paint().apply {
            color = Color.parseColor("#E0CBB8")
            strokeWidth = 1f
        }

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 22f
            typeface = Typeface.create(tiroTypeface, Typeface.BOLD)
        }
        val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFE0B2")
            textSize = 11f
            typeface = notoTypeface
        }
        val summaryPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4A1219")
            textSize = 12f
            typeface = Typeface.create(notoTypeface, Typeface.BOLD)
        }
        val tableHeaderTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 10.5f
            typeface = Typeface.create(notoTypeface, Typeface.BOLD)
        }
        val cellPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2B1214")
            textSize = 10.5f
            typeface = notoTypeface
        }
        val amountCellPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#620C15")
            textSize = 10.5f
            typeface = Typeface.create(notoTypeface, Typeface.BOLD)
        }
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#7A5A5C")
            textSize = 9.5f
            typeface = notoTypeface
        }

        val document = PdfDocument()
        val numberFormat = NumberFormat.getNumberInstance(indianLocale)
        val totalAmount = entries.sumOf { it.amount.toLong() }
        val dateStr = SimpleDateFormat("dd/MM/yyyy hh:mm a", Locale.getDefault()).format(Date())

        val colWidths = floatArrayOf(
            38f,   // serial
            155f,  // name + gift
            145f,  // place + event
            82f,   // amount
            103f   // addedBy
        )

        var pageNumber = 1
        var page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas = page.canvas

        fun drawBanner(c: Canvas, isFirstPage: Boolean): Float {
            if (isFirstPage) {
                c.drawRect(0f, 0f, pageWidth.toFloat(), 84f, headerBgPaint)
                c.drawLine(0f, 84f, pageWidth.toFloat(), 84f, goldLinePaint)
                c.drawText(strings.pdfTitle(familyTitle), margin, 38f, titlePaint)
                c.drawText(strings.pdfExportDateLine(dateStr), margin, 62f, subtitlePaint)

                c.drawRect(margin, 98f, pageWidth - margin, 132f, summaryBgPaint)
                c.drawText(
                    strings.pdfSummaryLine(entries.size, "₹${numberFormat.format(totalAmount)}"),
                    margin + 12f,
                    119f,
                    summaryPaint
                )
                return 146f
            } else {
                c.drawRect(0f, 0f, pageWidth.toFloat(), 44f, headerBgPaint)
                c.drawText(strings.pdfContinuationHeader(pageNumber), margin, 28f, subtitlePaint)
                return 58f
            }
        }

        fun drawTableHeader(c: Canvas, yTop: Float): Float {
            val rowHeight = 26f
            c.drawRect(margin, yTop, pageWidth - margin, yTop + rowHeight, tableHeaderPaint)
            val headers = strings.pdfTableHeaders
            var x = margin + 6f
            headers.forEachIndexed { idx, title ->
                c.drawText(title, x, yTop + 17f, tableHeaderTextPaint)
                x += colWidths[idx]
            }
            return yTop + rowHeight
        }

        var y = drawBanner(canvas, isFirstPage = true)
        y = drawTableHeader(canvas, y)

        entries.forEachIndexed { index, entry ->
            val nameDisplay = if (entry.giftItem.isNotBlank()) {
                "${entry.guestName}\n(${entry.giftItem})"
            } else {
                entry.guestName
            }
            val placeDisplay = if (entry.eventName.isNotBlank()) {
                "${entry.villageOrAddress.ifBlank { "-" }}\n[${entry.eventName}]"
            } else {
                entry.villageOrAddress.ifBlank { "-" }
            }
            val addedByDisplay = entry.addedByName.ifBlank { entry.addedByEmail }.ifBlank { "-" }

            val nameLayout = buildStaticLayout(nameDisplay, cellPaint, (colWidths[1] - 10).toInt())
            val placeLayout = buildStaticLayout(placeDisplay, cellPaint, (colWidths[2] - 10).toInt())
            val addedByLayout = buildStaticLayout(addedByDisplay, cellPaint, (colWidths[4] - 10).toInt())
            val maxLinesHeight = maxOf(nameLayout.height, placeLayout.height, addedByLayout.height, 16)
            val rowHeight = maxLinesHeight + 12f

            if (y + rowHeight > pageHeight - 48f) {
                canvas.drawText(strings.pdfPageFooter(pageNumber), pageWidth - margin - 45f, pageHeight - 20f, footerPaint)
                document.finishPage(page)
                pageNumber++
                page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                canvas = page.canvas
                y = drawBanner(canvas, isFirstPage = false)
                y = drawTableHeader(canvas, y)
            }

            if (index % 2 == 1) {
                canvas.drawRect(margin, y, pageWidth - margin, y + rowHeight, rowAltPaint)
            }

            var x = margin + 6f
            val serial = if (entry.serialNumber > 0) entry.serialNumber else index + 1
            canvas.drawText("$serial", x, y + 17f, cellPaint)
            x += colWidths[0]

            canvas.save()
            canvas.translate(x, y + 6f)
            nameLayout.draw(canvas)
            canvas.restore()
            x += colWidths[1]

            canvas.save()
            canvas.translate(x, y + 6f)
            placeLayout.draw(canvas)
            canvas.restore()
            x += colWidths[2]

            canvas.drawText("₹${numberFormat.format(entry.amount)}", x, y + 17f, amountCellPaint)
            x += colWidths[3]

            canvas.save()
            canvas.translate(x, y + 6f)
            addedByLayout.draw(canvas)
            canvas.restore()

            y += rowHeight
            canvas.drawLine(margin, y, pageWidth - margin, y, dividerPaint)
        }

        canvas.drawText(strings.pdfPageFooter(pageNumber), pageWidth - margin - 45f, pageHeight - 20f, footerPaint)
        document.finishPage(page)

        outputStream.use { stream ->
            document.writeTo(stream)
            stream.flush()
        }
        document.close()
    }

    private fun buildStaticLayout(text: String, paint: TextPaint, width: Int): StaticLayout {
        val safeWidth = width.coerceAtLeast(24)
        return StaticLayout.Builder.obtain(text, 0, text.length, paint, safeWidth)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(0f, 1.1f)
            .setIncludePad(false)
            .build()
    }
}
