package com.northfield.vectorquote.data.export

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.northfield.vectorquote.domain.ContourAnalyzer
import com.northfield.vectorquote.domain.CsvSanitizer
import com.northfield.vectorquote.domain.MachinePreset
import com.northfield.vectorquote.domain.MaterialPreset
import com.northfield.vectorquote.domain.ParsedVectorJob
import com.northfield.vectorquote.domain.QuoteBreakdown
import com.northfield.vectorquote.domain.QuoteParameters
import com.northfield.vectorquote.domain.VectorLayerType
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

data class PdfQuoteInput(
    val shopName: String,
    val job: ParsedVectorJob,
    val machine: MachinePreset,
    val material: MaterialPreset,
    val params: QuoteParameters,
    val breakdown: QuoteBreakdown,
)

class QuoteDocumentExporter(private val context: Context) {

    fun sharePlainText(
        job: ParsedVectorJob,
        machine: MachinePreset,
        material: MaterialPreset,
        params: QuoteParameters,
        breakdown: QuoteBreakdown,
    ) {
        val text = CsvSanitizer.buildPlainTextSummary(job, machine, material, params, breakdown)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "VectorQuote: ${job.sourceName}")
            putExtra(Intent.EXTRA_TEXT, text)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(intent, "Share Quote Summary")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    fun exportAndShareCsv(
        job: ParsedVectorJob,
        machine: MachinePreset,
        material: MaterialPreset,
        params: QuoteParameters,
        breakdown: QuoteBreakdown,
    ): File {
        val csv = CsvSanitizer.buildQuoteCsv(job, machine, material, params, breakdown)
        val outFile = exportFile("quote_${sanitizeFilename(job.sourceName)}.csv")
        outFile.writeText(csv)
        shareFile(outFile, "text/csv", "Share Quote CSV")
        return outFile
    }

    fun exportAndShareCleanedDxf(job: ParsedVectorJob): File {
        val dxf = ContourAnalyzer.exportCleanedDxf(job)
        val outFile = exportFile("cleaned_${sanitizeFilename(job.sourceName)}.dxf")
        outFile.writeText(dxf)
        shareFile(outFile, "application/dxf", "Share Cleaned DXF")
        return outFile
    }

    fun generatePdfQuote(input: PdfQuoteInput): File {
        val pdf = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = pdf.startPage(pageInfo)
        drawQuotePdfPage(page.canvas, input)
        pdf.finishPage(page)

        val outFile = exportFile("quote_${sanitizeFilename(input.job.sourceName)}.pdf")
        FileOutputStream(outFile).use { stream ->
            pdf.writeTo(stream)
        }
        pdf.close()
        return outFile
    }

    fun sharePdfFile(file: File) {
        shareFile(file, "application/pdf", "Share Branded PDF Quote")
    }

    private fun drawQuotePdfPage(canvas: Canvas, input: PdfQuoteInput) {
        val job = input.job
        val machine = input.machine
        val material = input.material
        val params = input.params
        val breakdown = input.breakdown

        val bgPaint = Paint().apply { color = Color.parseColor("#F3F6F9") }
        canvas.drawRect(0f, 0f, 595f, 842f, bgPaint)

        val headerPaint = Paint().apply { color = Color.parseColor("#005BB5") }
        canvas.drawRect(0f, 0f, 595f, 88f, headerPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 22f
            isFakeBoldText = true
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#DCEBFF")
            textSize = 12f
        }
        canvas.drawText(input.shopName.ifBlank { "VectorQuote Fabrication" }, 36f, 40f, titlePaint)
        canvas.drawText("FABRICATION QUOTE  |  PART: ${job.sourceName}", 36f, 64f, subtitlePaint)

        val previewRect = RectF(36f, 108f, 276f, 268f)
        val boxFill = Paint().apply { color = Color.WHITE }
        val boxStroke = Paint().apply {
            color = Color.parseColor("#B8C7D9")
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
        }
        canvas.drawRect(previewRect, boxFill)
        canvas.drawRect(previewRect, boxStroke)
        val insetRect = RectF(50f, 122f, 262f, 254f)
        drawVectorThumbnail(canvas, job, insetRect)

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#435263")
            textSize = 11f
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#101923")
            textSize = 13f
            isFakeBoldText = true
        }
        var y = 128f
        fun metaLine(label: String, value: String) {
            canvas.drawText(label, 298f, y, labelPaint)
            canvas.drawText(value, 298f, y + 16f, valuePaint)
            y += 38f
        }
        metaLine("FOOTPRINT", "${fmt2(job.widthMm)} x ${fmt2(job.heightMm)} mm")
        metaLine("MACHINE PROCESS", machine.name)
        metaLine("MATERIAL SPEC", material.name)
        metaLine("CYCLE TIME / PART", "${fmt2(breakdown.totalMachineMinutes)} min (${job.pierceCount} pierces)")

        var rowY = 310f
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#005BB5")
            textSize = 14f
            isFakeBoldText = true
        }
        canvas.drawText("ITEMIZED COST & QUOTE BREAKDOWN", 36f, rowY, sectionPaint)
        rowY += 24f

        val linePaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 1f
        }
        fun tableRow(item: String, detail: String, amount: String) {
            canvas.drawLine(36f, rowY + 8f, 559f, rowY + 8f, linePaint)
            canvas.drawText(item, 36f, rowY, valuePaint)
            canvas.drawText(detail, 240f, rowY, labelPaint)
            canvas.drawText(amount, 480f, rowY, valuePaint)
            rowY += 32f
        }

        val cutDetail = "${fmt2(breakdown.kerfCompensatedCutLengthMm)} mm"
        tableRow("Cut Path (Kerf Adj.)", cutDetail, "${fmt2(breakdown.cutMinutes)} min")
        val engDetail = "${fmt2(breakdown.engraveLengthMm)} mm / ${job.drillHoleCount} holes"
        val engTime = "${fmt2(breakdown.engraveMinutes + breakdown.drillMinutes)} min"
        tableRow("Engrave & Drill", engDetail, engTime)
        val rateDetail = "${fmt2(machine.shopHourlyRate)}/hr shop rate"
        tableRow("Machine Runtime", rateDetail, "$${fmt2(breakdown.machineRuntimeCost)}")
        val consDetail = "${job.pierceCount} pierces + gas/wear"
        tableRow("Consumables & Power", consDetail, "$${fmt2(breakdown.consumablesCost)}")
        val matDetail = "Utilization ${fmt2(breakdown.batchNesting.sheetUtilizationPercent)}%"
        tableRow("Material Sheet Share", matDetail, "$${fmt2(breakdown.materialCostPerPart)}")
        tableRow("Setup Amortization", "Qty ${params.quantity} pcs", "$${fmt2(breakdown.setupFeePerPart)}")

        rowY += 16f
        val totalBanner = Paint().apply { color = Color.parseColor("#101923") }
        canvas.drawRect(36f, rowY, 559f, rowY + 66f, totalBanner)
        val totalLabel = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E67E22")
            textSize = 12f
            isFakeBoldText = true
        }
        val totalBig = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 20f
            isFakeBoldText = true
        }
        canvas.drawText("UNIT PRICE (QTY ${params.quantity})", 54f, rowY + 24f, totalLabel)
        canvas.drawText("$${fmt2(breakdown.unitSellPrice)}", 54f, rowY + 50f, totalBig)
        canvas.drawText("BATCH TOTAL QUOTE", 340f, rowY + 24f, totalLabel)
        canvas.drawText("$${fmt2(breakdown.batchTotalPrice)}", 340f, rowY + 50f, totalBig)
    }

    private fun drawVectorThumbnail(canvas: Canvas, job: ParsedVectorJob, bounds: RectF) {
        val partW = job.widthMm.coerceAtLeast(1.0)
        val partH = job.heightMm.coerceAtLeast(1.0)
        val w = bounds.width()
        val h = bounds.height()
        val scale = minOf(w / partW.toFloat(), h / partH.toFloat())
        val offsetX = bounds.left + (w - partW.toFloat() * scale) / 2f
        val offsetY = bounds.top + (h - partH.toFloat() * scale) / 2f

        val cutPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#005BB5")
            strokeWidth = 1.6f
        }
        val engravePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0D6E6E")
            strokeWidth = 1.2f
        }
        val openPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E67E22")
            strokeWidth = 2.0f
        }

        for (contour in job.contours) {
            val paint = when {
                !contour.isClosed && contour.layerType == VectorLayerType.CUT -> openPaint
                contour.layerType == VectorLayerType.ENGRAVE -> engravePaint
                else -> cutPaint
            }
            for (seg in contour.segments) {
                val x1 = offsetX + ((seg.start.x - job.boundsMinX).toFloat() * scale)
                val y1 = offsetY + ((job.boundsMaxY - seg.start.y).toFloat() * scale)
                val x2 = offsetX + ((seg.end.x - job.boundsMinX).toFloat() * scale)
                val y2 = offsetY + ((job.boundsMaxY - seg.end.y).toFloat() * scale)
                canvas.drawLine(x1, y1, x2, y2, paint)
            }
        }
    }

    private fun exportFile(name: String): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        return File(dir, name)
    }

    private fun shareFile(file: File, mimeType: String, title: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri(file.name, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(intent, title)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    private fun sanitizeFilename(raw: String): String =
        raw.replace(Regex("[^A-Za-z0-9._-]"), "_").take(40).ifBlank { "part" }

    private fun fmt2(v: Double): String = String.format(Locale.US, "%.2f", v)
}
