package com.ashrafanaam.app.pdf

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ReportLineItem(
    val title: String,
    val detail: String,
    val amount: String
)

object PdfReportExporter {

    fun generateAndShareReport(
        context: Context,
        companyName: String,
        reportTitle: String,
        shopName: String? = null,
        items: List<ReportLineItem>,
        summaryText: String,
        remainingHighlightText: String
    ) {
        val pageWidth = 595
        val pageHeight = 842
        val margin = 28f

        val pdfDocument = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
        val page = pdfDocument.startPage(pageInfo)
        val canvas = page.canvas

        val borderPaint = Paint().apply {
            color = Color.parseColor("#0F766E")
            style = Paint.Style.STROKE
            strokeWidth = 2f
            isAntiAlias = true
        }

        val headerFillPaint = Paint().apply {
            color = Color.parseColor("#EFE5D8")
            style = Paint.Style.FILL
        }

        val shopBannerPaint = Paint().apply {
            color = Color.parseColor("#E9C46A")
            style = Paint.Style.FILL
        }

        val titlePaint = Paint().apply {
            color = Color.parseColor("#0F766E")
            textSize = 16f
            isFakeBoldText = true
            textAlign = Paint.Align.RIGHT
            isAntiAlias = true
        }

        val metaPaint = Paint().apply {
            color = Color.parseColor("#2B2B2B")
            textSize = 11f
            textAlign = Paint.Align.RIGHT
            isAntiAlias = true
        }

        val shopPaint = Paint().apply {
            color = Color.parseColor("#2B2B2B")
            textSize = 15f
            isFakeBoldText = true
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }

        val dateFormatter = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        val currentDate = dateFormatter.format(Date())

        canvas.drawRect(margin, margin, pageWidth - margin, pageHeight - margin, borderPaint)
        canvas.drawRect(margin + 2f, margin + 2f, pageWidth - margin - 2f, margin + 68f, headerFillPaint)
        canvas.drawText(companyName, pageWidth - margin - 14f, margin + 26f, titlePaint)
        canvas.drawText("$reportTitle  |  التاريخ: $currentDate", pageWidth - margin - 14f, margin + 50f, metaPaint)

        var yCursor = margin + 88f

        if (!shopName.isNullOrBlank()) {
            canvas.drawRect(margin + 14f, yCursor, pageWidth - margin - 14f, yCursor + 36f, shopBannerPaint)
            canvas.drawText("المحل: $shopName", pageWidth / 2f, yCursor + 23f, shopPaint)
            yCursor += 52f
        }

        canvas.drawText("البند / البيان", pageWidth - margin - 18f, yCursor, metaPaint)
        canvas.drawText("القيمة", margin + 65f, yCursor, metaPaint)
        yCursor += 10f
        canvas.drawLine(margin + 14f, yCursor, pageWidth - margin - 14f, yCursor, borderPaint)
        yCursor += 20f

        for (item in items) {
            if (yCursor > pageHeight - 135f) break
            val lineLabel = if (item.detail.isBlank()) item.title else "${item.title} (${item.detail})"
            canvas.drawText(lineLabel, pageWidth - margin - 18f, yCursor, metaPaint)
            canvas.drawText(item.amount, margin + 65f, yCursor, metaPaint)
            yCursor += 24f
        }

        val summaryTop = pageHeight - 115f
        canvas.drawLine(margin + 14f, summaryTop, pageWidth - margin - 14f, summaryTop, borderPaint)
        canvas.drawText(summaryText, pageWidth - margin - 18f, summaryTop + 24f, metaPaint)

        canvas.drawRect(margin + 14f, summaryTop + 36f, pageWidth - margin - 14f, summaryTop + 66f, shopBannerPaint)
        canvas.drawText(remainingHighlightText, pageWidth / 2f, summaryTop + 56f, shopPaint)

        pdfDocument.finishPage(page)

        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val fileName = "report_${System.currentTimeMillis()}.pdf"
        val outFile = File(reportsDir, fileName)

        FileOutputStream(outFile).use { stream ->
            pdfDocument.writeTo(stream)
        }
        pdfDocument.close()

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            outFile
        )

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        context.startActivity(Intent.createChooser(shareIntent, "مشاركة تقرير PDF"))
    }
}
