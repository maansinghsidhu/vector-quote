package com.northfield.vectorquote.domain

import kotlin.math.abs

object ContourAnalyzer {
    private const val ENDPOINT_TOLERANCE_MM = 0.12
    private const val DUPLICATE_TOLERANCE_MM = 0.05

    fun classifyLayerType(layerName: String): VectorLayerType {
        val upper = layerName.uppercase()
        return when {
            upper.contains("DEFPOINTS") || upper.contains("CONSTRUCT") || upper.contains("GUIDE") ->
                VectorLayerType.CONSTRUCTION
            upper.contains("ENGRAVE") || upper.contains("ETCH") || upper.contains("MARK") ||
                upper.contains("SCORE") -> VectorLayerType.ENGRAVE
            upper.contains("DRILL") || upper.contains("HOLE") || upper.contains("PUNCH") ||
                upper.contains("BORE_PT") -> VectorLayerType.DRILL
            else -> VectorLayerType.CUT
        }
    }

    fun analyze(
        sourceName: String,
        format: VectorFormat,
        detectedUnit: LengthUnit,
        rawSegments: List<VectorSegment>,
        preWarnings: List<String> = emptyList(),
    ): ParsedVectorJob {
        val warnings = preWarnings.toMutableList()
        if (rawSegments.isEmpty()) {
            return ParsedVectorJob(
                sourceName = sourceName,
                format = format,
                detectedUnit = detectedUnit,
                segments = emptyList(),
                contours = emptyList(),
                layerSummaries = emptyList(),
                openLoopCount = 0,
                duplicateSegmentCount = 0,
                pierceCount = 0,
                drillHoleCount = 0,
                totalCutLengthMm = 0.0,
                totalEngraveLengthMm = 0.0,
                boundsMinX = 0.0,
                boundsMinY = 0.0,
                boundsMaxX = 0.0,
                boundsMaxY = 0.0,
                warnings = warnings + "No cuttable vector entities found",
            )
        }

        val (dedupedSegments, duplicateCount) = deduplicateSegments(rawSegments)
        if (duplicateCount > 0) {
            warnings.add("Detected $duplicateCount duplicate overlapping segment(s)")
        }

        val contours = buildContours(dedupedSegments)
        val openLoopCount = contours.count { !it.isClosed && it.layerType == VectorLayerType.CUT }
        if (openLoopCount > 0) {
            warnings.add("Found $openLoopCount open cut contour(s)")
        }

        val activeSegments = dedupedSegments.filter { it.layerType != VectorLayerType.CONSTRUCTION }
        val minX = activeSegments.minOfOrNull { minOf(it.start.x, it.end.x) } ?: 0.0
        val minY = activeSegments.minOfOrNull { minOf(it.start.y, it.end.y) } ?: 0.0
        val maxX = activeSegments.maxOfOrNull { maxOf(it.start.x, it.end.x) } ?: 0.0
        val maxY = activeSegments.maxOfOrNull { maxOf(it.start.y, it.end.y) } ?: 0.0

        val totalCutLength = activeSegments
            .filter { it.layerType == VectorLayerType.CUT }
            .sumOf { it.lengthMm }
        val totalEngraveLength = activeSegments
            .filter { it.layerType == VectorLayerType.ENGRAVE }
            .sumOf { it.lengthMm }
        val drillContours = contours.filter { it.layerType == VectorLayerType.DRILL }
        val pierceCount = contours.count { it.layerType != VectorLayerType.CONSTRUCTION }

        val layerSummaries = activeSegments
            .groupBy { it.layer }
            .map { (layerName, segs) ->
                val layerContours = contours.filter { it.layer == layerName }
                LayerSummary(
                    layerName = layerName,
                    layerType = segs.first().layerType,
                    entityCount = segs.size,
                    totalLengthMm = segs.sumOf { it.lengthMm },
                    pierceCount = layerContours.size,
                    openLoopCount = layerContours.count { !it.isClosed && it.layerType == VectorLayerType.CUT },
                )
            }
            .sortedBy { it.layerType.ordinal }

        return ParsedVectorJob(
            sourceName = sourceName,
            format = format,
            detectedUnit = detectedUnit,
            segments = dedupedSegments,
            contours = contours,
            layerSummaries = layerSummaries,
            openLoopCount = openLoopCount,
            duplicateSegmentCount = duplicateCount,
            pierceCount = pierceCount,
            drillHoleCount = drillContours.size,
            totalCutLengthMm = totalCutLength,
            totalEngraveLengthMm = totalEngraveLength,
            boundsMinX = minX,
            boundsMinY = minY,
            boundsMaxX = maxX,
            boundsMaxY = maxY,
            warnings = warnings,
        )
    }

    private fun deduplicateSegments(segments: List<VectorSegment>): Pair<List<VectorSegment>, Int> {
        val kept = mutableListOf<VectorSegment>()
        var duplicates = 0
        for (candidate in segments) {
            if (candidate.lengthMm <= 1e-4) continue
            val isDup = kept.any { existing ->
                existing.layer == candidate.layer && isSameSegment(existing, candidate)
            }
            if (isDup) {
                duplicates++
            } else {
                kept.add(candidate)
            }
        }
        return kept to duplicates
    }

    private fun isSameSegment(a: VectorSegment, b: VectorSegment): Boolean {
        val sameDir = a.start.distanceTo(b.start) <= DUPLICATE_TOLERANCE_MM &&
            a.end.distanceTo(b.end) <= DUPLICATE_TOLERANCE_MM
        val revDir = a.start.distanceTo(b.end) <= DUPLICATE_TOLERANCE_MM &&
            a.end.distanceTo(b.start) <= DUPLICATE_TOLERANCE_MM
        return (sameDir || revDir) && abs(a.lengthMm - b.lengthMm) <= DUPLICATE_TOLERANCE_MM
    }

    private fun buildContours(segments: List<VectorSegment>): List<ContourLoop> {
        val remaining = segments.toMutableList()
        val rawLoops = mutableListOf<ContourLoop>()
        var nextId = 1

        while (remaining.isNotEmpty()) {
            val seed = remaining.removeAt(0)
            val chain = mutableListOf(seed)
            var currentStart = seed.start
            var currentEnd = seed.end
            var extended = true

            while (extended && currentStart.distanceTo(currentEnd) > ENDPOINT_TOLERANCE_MM) {
                extended = false
                val forwardIdx = remaining.indexOfFirst {
                    it.layer == seed.layer && (
                        it.start.distanceTo(currentEnd) <= ENDPOINT_TOLERANCE_MM ||
                            it.end.distanceTo(currentEnd) <= ENDPOINT_TOLERANCE_MM
                        )
                }
                if (forwardIdx >= 0) {
                    val next = remaining.removeAt(forwardIdx)
                    val oriented = if (next.start.distanceTo(currentEnd) <= ENDPOINT_TOLERANCE_MM) {
                        next
                    } else {
                        next.copy(start = next.end, end = next.start)
                    }
                    chain.add(oriented)
                    currentEnd = oriented.end
                    extended = true
                    continue
                }

                val backwardIdx = remaining.indexOfFirst {
                    it.layer == seed.layer && (
                        it.end.distanceTo(currentStart) <= ENDPOINT_TOLERANCE_MM ||
                            it.start.distanceTo(currentStart) <= ENDPOINT_TOLERANCE_MM
                        )
                }
                if (backwardIdx >= 0) {
                    val prev = remaining.removeAt(backwardIdx)
                    val oriented = if (prev.end.distanceTo(currentStart) <= ENDPOINT_TOLERANCE_MM) {
                        prev
                    } else {
                        prev.copy(start = prev.end, end = prev.start)
                    }
                    chain.add(0, oriented)
                    currentStart = oriented.start
                    extended = true
                }
            }

            val gap = currentStart.distanceTo(currentEnd)
            val closed = gap <= ENDPOINT_TOLERANCE_MM && chain.size >= 1
            rawLoops.add(
                ContourLoop(
                    id = nextId++,
                    segments = chain,
                    isClosed = closed,
                    gapMm = if (closed) 0.0 else gap,
                    perimeterMm = chain.sumOf { it.lengthMm },
                    startPoint = currentStart,
                    endPoint = currentEnd,
                    layer = seed.layer,
                    layerType = seed.layerType,
                    pierceOrder = 0,
                ),
            )
        }

        // Order contours by nearest-neighbor travel starting from origin (0, 0)
        val ordered = mutableListOf<ContourLoop>()
        val pool = rawLoops.toMutableList()
        var cursor = Point2D(0.0, 0.0)
        var pierceSeq = 1
        while (pool.isNotEmpty()) {
            val bestIdx = pool.indices.minByOrNull { idx -> cursor.distanceTo(pool[idx].startPoint) } ?: 0
            val chosen = pool.removeAt(bestIdx)
            ordered.add(chosen.copy(pierceOrder = pierceSeq++))
            cursor = chosen.endPoint
        }
        return ordered
    }

    fun exportCleanedDxf(job: ParsedVectorJob): String {
        val sb = StringBuilder()
        sb.appendLine("0\nSECTION\n2\nHEADER\n9\n\$INSUNITS\n70\n4\n0\nENDSEC")
        sb.appendLine("0\nSECTION\n2\nENTITIES")
        for (seg in job.segments) {
            sb.appendLine("0\nLINE")
            sb.appendLine("8\n${seg.layer}")
            sb.appendLine("10\n${"%.4f".format(java.util.Locale.US, seg.start.x)}")
            sb.appendLine("20\n${"%.4f".format(java.util.Locale.US, seg.start.y)}")
            sb.appendLine("11\n${"%.4f".format(java.util.Locale.US, seg.end.x)}")
            sb.appendLine("21\n${"%.4f".format(java.util.Locale.US, seg.end.y)}")
        }
        sb.appendLine("0\nENDSEC\n0\nEOF")
        return sb.toString()
    }
}
