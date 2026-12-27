package com.northfield.vectorquote.domain

import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.tan

object DxfParser {
    private const val MAX_LINES = 200_000
    private const val CIRCLE_SEGMENTS = 36

    fun parse(
        content: String,
        sourceName: String = "part.dxf",
    ): ParsedVectorJob {
        val lines = content.lineSequence().take(MAX_LINES + 1).toList()
        val warnings = mutableListOf<String>()
        if (lines.size > MAX_LINES) {
            warnings.add("DXF truncated at $MAX_LINES lines for bounded safety")
        }

        val pairs = buildPairs(lines)
        val unit = detectUnit(pairs)
        val scale = unit.mmPerUnit
        val segments = parseEntities(pairs, scale)

        return ContourAnalyzer.analyze(
            sourceName = sourceName,
            format = VectorFormat.DXF,
            detectedUnit = unit,
            rawSegments = segments,
            preWarnings = warnings,
        )
    }

    private fun buildPairs(lines: List<String>): List<Pair<Int, String>> {
        val result = ArrayList<Pair<Int, String>>(lines.size / 2)
        var i = 0
        while (i + 1 < lines.size) {
            val code = lines[i].trim().toIntOrNull()
            if (code != null) {
                result.add(code to lines[i + 1].trim())
                i += 2
            } else {
                i += 1
            }
        }
        return result
    }

    private fun detectUnit(pairs: List<Pair<Int, String>>): LengthUnit {
        for (i in 0 until pairs.size - 1) {
            if (pairs[i].first == 9 && pairs[i].second.equals("\$INSUNITS", ignoreCase = true)) {
                val next = pairs[i + 1]
                if (next.first == 70) {
                    return when (next.second.toIntOrNull()) {
                        1 -> LengthUnit.INCH
                        else -> LengthUnit.MM
                    }
                }
            }
        }
        return LengthUnit.MM
    }

    private fun parseEntities(pairs: List<Pair<Int, String>>, scale: Double): List<VectorSegment> {
        val segments = mutableListOf<VectorSegment>()
        var inEntities = false
        var idx = 0
        var nextId = 1

        while (idx < pairs.size) {
            val (code, value) = pairs[idx]
            if (code == 2 && value.equals("ENTITIES", ignoreCase = true)) {
                inEntities = true
                idx++
                continue
            }
            if (inEntities && code == 0 && value.equals("ENDSEC", ignoreCase = true)) {
                break
            }
            if (!inEntities || code != 0) {
                idx++
                continue
            }

            val entityType = value.uppercase()
            val entityPairs = mutableListOf<Pair<Int, String>>()
            idx++
            while (idx < pairs.size && pairs[idx].first != 0) {
                entityPairs.add(pairs[idx])
                idx++
            }

            when (entityType) {
                "LINE" -> nextId = appendLine(entityPairs, scale, nextId, segments)
                "CIRCLE" -> nextId = appendCircle(entityPairs, scale, nextId, segments)
                "ARC" -> nextId = appendArc(entityPairs, scale, nextId, segments)
                "LWPOLYLINE" -> nextId = appendLwPolyline(entityPairs, scale, nextId, segments)
                "SPLINE" -> nextId = appendSpline(entityPairs, scale, nextId, segments)
                "POLYLINE" -> {
                    val result = readClassicPolyline(pairs, idx, entityPairs, scale, nextId, segments)
                    idx = result.first
                    nextId = result.second
                }
            }
        }
        return segments
    }

    private fun appendLine(
        props: List<Pair<Int, String>>,
        scale: Double,
        startId: Int,
        out: MutableList<VectorSegment>,
    ): Int {
        val layer = layerOf(props)
        val x1 = firstDouble(props, 10) * scale
        val y1 = firstDouble(props, 20) * scale
        val x2 = firstDouble(props, 11) * scale
        val y2 = firstDouble(props, 21) * scale
        val p1 = Point2D(x1, y1)
        val p2 = Point2D(x2, y2)
        val len = p1.distanceTo(p2)
        if (len > 1e-4) {
            out.add(
                VectorSegment(
                    id = startId,
                    start = p1,
                    end = p2,
                    lengthMm = len,
                    layer = layer,
                    layerType = ContourAnalyzer.classifyLayerType(layer),
                    entityType = "LINE",
                ),
            )
            return startId + 1
        }
        return startId
    }

    private fun appendCircle(
        props: List<Pair<Int, String>>,
        scale: Double,
        startId: Int,
        out: MutableList<VectorSegment>,
    ): Int {
        val layer = layerOf(props)
        val cx = firstDouble(props, 10) * scale
        val cy = firstDouble(props, 20) * scale
        val r = firstDouble(props, 40) * scale
        if (r <= 1e-4) return startId
        var id = startId
        val exactSegLen = (2.0 * PI * r) / CIRCLE_SEGMENTS
        val layerType = ContourAnalyzer.classifyLayerType(layer)
        for (s in 0 until CIRCLE_SEGMENTS) {
            val a1 = 2.0 * PI * s / CIRCLE_SEGMENTS
            val a2 = 2.0 * PI * (s + 1) / CIRCLE_SEGMENTS
            out.add(
                VectorSegment(
                    id = id++,
                    start = Point2D(cx + r * cos(a1), cy + r * sin(a1)),
                    end = Point2D(cx + r * cos(a2), cy + r * sin(a2)),
                    lengthMm = exactSegLen,
                    layer = layer,
                    layerType = layerType,
                    entityType = "CIRCLE",
                ),
            )
        }
        return id
    }

    private fun appendArc(
        props: List<Pair<Int, String>>,
        scale: Double,
        startId: Int,
        out: MutableList<VectorSegment>,
    ): Int {
        val layer = layerOf(props)
        val cx = firstDouble(props, 10) * scale
        val cy = firstDouble(props, 20) * scale
        val r = firstDouble(props, 40) * scale
        if (r <= 1e-4) return startId
        val startDeg = firstDouble(props, 50)
        var endDeg = firstDouble(props, 51)
        if (endDeg <= startDeg) endDeg += 360.0
        val sweepDeg = endDeg - startDeg
        val steps = max(8, (sweepDeg / 10.0).toInt())
        val sweepRad = Math.toRadians(sweepDeg)
        val segArcLen = (r * sweepRad) / steps
        val layerType = ContourAnalyzer.classifyLayerType(layer)
        var id = startId
        for (s in 0 until steps) {
            val a1 = Math.toRadians(startDeg + sweepDeg * s / steps)
            val a2 = Math.toRadians(startDeg + sweepDeg * (s + 1) / steps)
            out.add(
                VectorSegment(
                    id = id++,
                    start = Point2D(cx + r * cos(a1), cy + r * sin(a1)),
                    end = Point2D(cx + r * cos(a2), cy + r * sin(a2)),
                    lengthMm = segArcLen,
                    layer = layer,
                    layerType = layerType,
                    entityType = "ARC",
                ),
            )
        }
        return id
    }

    private data class VertexWithBulge(val point: Point2D, val bulge: Double = 0.0)

    private fun appendLwPolyline(
        props: List<Pair<Int, String>>,
        scale: Double,
        startId: Int,
        out: MutableList<VectorSegment>,
    ): Int {
        val layer = layerOf(props)
        val flags = firstDouble(props, 70).toInt()
        val isClosed = (flags and 1) != 0
        val vertices = mutableListOf<VertexWithBulge>()
        var currentX: Double? = null
        var currentY: Double? = null
        var currentBulge = 0.0

        for ((code, rawVal) in props) {
            val num = rawVal.toDoubleOrNull()
            when (code) {
                10 -> {
                    if (currentX != null && currentY != null) {
                        vertices.add(VertexWithBulge(Point2D(currentX * scale, currentY * scale), currentBulge))
                        currentBulge = 0.0
                    }
                    currentX = num ?: 0.0
                    currentY = null
                }
                20 -> currentY = num ?: 0.0
                42 -> currentBulge = num ?: 0.0
            }
        }
        if (currentX != null && currentY != null) {
            vertices.add(VertexWithBulge(Point2D(currentX * scale, currentY * scale), currentBulge))
        }
        return emitPolyVertices(vertices, isClosed, layer, "LWPOLYLINE", startId, out)
    }

    private fun emitPolyVertices(
        vertices: List<VertexWithBulge>,
        isClosed: Boolean,
        layer: String,
        entityType: String,
        startId: Int,
        out: MutableList<VectorSegment>,
    ): Int {
        if (vertices.size < 2) return startId
        val layerType = ContourAnalyzer.classifyLayerType(layer)
        var id = startId
        val count = if (isClosed) vertices.size else vertices.size - 1
        for (i in 0 until count) {
            val v1 = vertices[i]
            val v2 = vertices[(i + 1) % vertices.size]
            if (kotlin.math.abs(v1.bulge) > 1e-4) {
                id = emitBulgeArc(v1.point, v2.point, v1.bulge, layer, layerType, entityType, id, out)
            } else {
                val len = v1.point.distanceTo(v2.point)
                if (len > 1e-4) {
                    out.add(
                        VectorSegment(
                            id = id++,
                            start = v1.point,
                            end = v2.point,
                            lengthMm = len,
                            layer = layer,
                            layerType = layerType,
                            entityType = entityType,
                        ),
                    )
                }
            }
        }
        return id
    }

    private fun emitBulgeArc(
        p1: Point2D,
        p2: Point2D,
        bulge: Double,
        layer: String,
        layerType: VectorLayerType,
        entityType: String,
        startId: Int,
        out: MutableList<VectorSegment>,
    ): Int {
        val chord = p1.distanceTo(p2)
        if (chord <= 1e-4) return startId
        val theta = 4.0 * atan(bulge)
        val radius = chord / (2.0 * sin(kotlin.math.abs(theta) / 2.0))
        val steps = max(6, (kotlin.math.abs(theta) / 0.25).toInt())
        val midX = (p1.x + p2.x) / 2.0
        val midY = (p1.y + p2.y) / 2.0
        val dx = p2.x - p1.x
        val dy = p2.y - p1.y
        val sagittaFactor = (1.0 / bulge - bulge) / 4.0
        val cx = midX - dy * sagittaFactor
        val cy = midY + dx * sagittaFactor
        val aStart = kotlin.math.atan2(p1.y - cy, p1.x - cx)
        val segLen = (radius * kotlin.math.abs(theta)) / steps
        var id = startId
        for (s in 0 until steps) {
            val a1 = aStart + theta * s / steps
            val a2 = aStart + theta * (s + 1) / steps
            out.add(
                VectorSegment(
                    id = id++,
                    start = Point2D(cx + radius * cos(a1), cy + radius * sin(a1)),
                    end = Point2D(cx + radius * cos(a2), cy + radius * sin(a2)),
                    lengthMm = segLen,
                    layer = layer,
                    layerType = layerType,
                    entityType = entityType,
                ),
            )
        }
        return id
    }

    private fun appendSpline(
        props: List<Pair<Int, String>>,
        scale: Double,
        startId: Int,
        out: MutableList<VectorSegment>,
    ): Int {
        val layer = layerOf(props)
        val flags = firstDouble(props, 70).toInt()
        val isClosed = (flags and 1) != 0
        val fitPoints = collectPoints(props, 11, 21, scale)
        val ctrlPoints = collectPoints(props, 10, 20, scale)
        val pts = if (fitPoints.size >= 2) fitPoints else ctrlPoints
        if (pts.size < 2) return startId
        val vertices = pts.map { VertexWithBulge(it, 0.0) }
        return emitPolyVertices(vertices, isClosed, layer, "SPLINE", startId, out)
    }

    private fun collectPoints(
        props: List<Pair<Int, String>>,
        xCode: Int,
        yCode: Int,
        scale: Double,
    ): List<Point2D> {
        val pts = mutableListOf<Point2D>()
        var cx: Double? = null
        for ((code, value) in props) {
            when (code) {
                xCode -> cx = (value.toDoubleOrNull() ?: 0.0) * scale
                yCode -> if (cx != null) {
                    pts.add(Point2D(cx, (value.toDoubleOrNull() ?: 0.0) * scale))
                    cx = null
                }
            }
        }
        return pts
    }

    private fun readClassicPolyline(
        pairs: List<Pair<Int, String>>,
        startIdx: Int,
        headerProps: List<Pair<Int, String>>,
        scale: Double,
        startId: Int,
        out: MutableList<VectorSegment>,
    ): Pair<Int, Int> {
        val layer = layerOf(headerProps)
        val flags = firstDouble(headerProps, 70).toInt()
        val isClosed = (flags and 1) != 0
        val vertices = mutableListOf<VertexWithBulge>()
        var idx = startIdx
        while (idx < pairs.size) {
            val (code, value) = pairs[idx]
            if (code == 0 && value.equals("SEQEND", ignoreCase = true)) {
                idx++
                break
            }
            if (code == 0 && value.equals("VERTEX", ignoreCase = true)) {
                idx++
                val vProps = mutableListOf<Pair<Int, String>>()
                while (idx < pairs.size && pairs[idx].first != 0) {
                    vProps.add(pairs[idx])
                    idx++
                }
                val x = firstDouble(vProps, 10) * scale
                val y = firstDouble(vProps, 20) * scale
                val bulge = firstDouble(vProps, 42)
                vertices.add(VertexWithBulge(Point2D(x, y), bulge))
                continue
            }
            idx++
        }
        val nextId = emitPolyVertices(vertices, isClosed, layer, "POLYLINE", startId, out)
        return idx to nextId
    }

    private fun layerOf(props: List<Pair<Int, String>>): String =
        props.firstOrNull { it.first == 8 }?.second?.ifBlank { "CUT" } ?: "CUT"

    private fun firstDouble(props: List<Pair<Int, String>>, code: Int): Double =
        props.firstOrNull { it.first == code }?.second?.toDoubleOrNull() ?: 0.0
}
