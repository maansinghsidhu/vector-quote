package com.northfield.vectorquote.domain

import java.util.Locale

object CsvSanitizer {
    private val DANGEROUS_PREFIXES = setOf('=', '+', '-', '@', '\t', '\r')

    fun sanitizeCell(raw: String): String {
        val trimmedLeading = raw.trimStart()
        val startsRawDangerous = raw.firstOrNull() in DANGEROUS_PREFIXES
        val startsTrimmedDangerous = trimmedLeading.firstOrNull() in DANGEROUS_PREFIXES
        val safe = if (startsRawDangerous || startsTrimmedDangerous) {
            "'$raw"
        } else {
            raw
        }
        val needsQuoting = safe.contains(',') || safe.contains('"') ||
            safe.contains('\n') || safe.contains('\r')
        return if (needsQuoting) {
            "\"${safe.replace("\"", "\"\"")}\""
        } else {
            safe
        }
    }

    fun buildQuoteCsv(
        job: ParsedVectorJob,
        machine: MachinePreset,
        material: MaterialPreset,
        params: QuoteParameters,
        breakdown: QuoteBreakdown,
    ): String {
        val sb = StringBuilder()
        sb.appendLine("Field,Value,Unit")
        fun row(field: String, value: String, unit: String = "") {
            sb.appendLine("${sanitizeCell(field)},${sanitizeCell(value)},${sanitizeCell(unit)}")
        }
        row("Part File", job.sourceName)
        row("Format", job.format.name)
        row("Machine", machine.name)
        row("Material", material.name)
        row("Quantity", params.quantity.toString(), "pcs")
        row("Bounding Width", format2(job.widthMm), "mm")
        row("Bounding Height", format2(job.heightMm), "mm")
        row("Cut Perimeter", format2(breakdown.kerfCompensatedCutLengthMm), "mm")
        row("Engrave Length", format2(breakdown.engraveLengthMm), "mm")
        row("Pierce Count", job.pierceCount.toString(), "pierces")
        row("Open Loops", job.openLoopCount.toString(), "loops")
        row("Duplicate Segments", job.duplicateSegmentCount.toString(), "segments")
        row("Total Machine Time", format2(breakdown.totalMachineMinutes), "min")
        row("Machine Cost", format2(breakdown.machineRuntimeCost), "USD")
        row("Consumables Cost", format2(breakdown.consumablesCost), "USD")
        row("Material Cost", format2(breakdown.materialCostPerPart), "USD")
        row("Unit Sell Price", format2(breakdown.unitSellPrice), "USD")
        row("Batch Total Price", format2(breakdown.batchTotalPrice), "USD")
        return sb.toString()
    }

    fun buildPlainTextSummary(
        job: ParsedVectorJob,
        machine: MachinePreset,
        material: MaterialPreset,
        params: QuoteParameters,
        breakdown: QuoteBreakdown,
    ): String = buildString {
        appendLine("VectorQuote Fabrication Estimate")
        appendLine("Part: ${job.sourceName} (${job.format.name})")
        appendLine("Footprint: ${format2(job.widthMm)} x ${format2(job.heightMm)} mm")
        appendLine("Machine: ${machine.name} | Material: ${material.name}")
        appendLine("Cut Path: ${format2(breakdown.kerfCompensatedCutLengthMm)} mm | Pierces: ${job.pierceCount}")
        appendLine("Machine Time: ${format2(breakdown.totalMachineMinutes)} min/part")
        appendLine(
            "Qty ${params.quantity}: $${format2(breakdown.unitSellPrice)}/ea -> " +
                "Total $${format2(breakdown.batchTotalPrice)}",
        )
    }

    private fun format2(v: Double): String = String.format(Locale.US, "%.2f", v)
}
