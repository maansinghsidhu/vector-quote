package com.northfield.vectorquote.domain

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

object DxfParser {
    private const val MAX_LINES = 200_000
    private const val CIRCLE_SEGMENTS = 36

    private data class VertexWithBulge(val point: Point2D, val bulge: Double = 0.0)

    private data class ParseContext(
        val pairs: List<Pair<Int, String>>,
        val scale: Double,
        val out: MutableList<VectorSegment>,
    )

    private data class PolyEmitSpec(
        val vertices: List<VertexWithBulge>,
        val isClosed: Boolean,
        val layer: String,
        val entityType: String,
    )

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
        val segments = parseEntities(pairs, unit.mmPerUnit)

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
            val isInsUnits = pairs[i].first == 9 && pairs[i].second.equals("\$INSUNITS", ignoreCase = true)
            if (isInsUnits && pairs[i + 1].first == 70 && pairs[i + 1].second.toIntOrNull() == 1) {
                return LengthUnit.INCH
            }
        }
        return LengthUnit.MM
    }

    private fun parseEntities(pairs: List<Pair<Int, String>>, scale: Double): List<VectorSegment> {
        val segments = mutableListOf<VectorSegment>()
        val ctx = ParseContext(pairs, scale, segments)
        var inEntities = false
        var idx = 0
        var nextId = 1

        while (idx < pairs.size) {
            val (code, value) = pairs[idx]
            if (code == 2 && value.equals("ENTITIES", ignoreCase = true)) {
                inEntities = true
                idx++
            } else if (inEntities && code == 0 && value.equals("ENDSEC", ignoreCase = true)) {
                idx = pairs.size
            } else if (inEntities && code == 0) {
                val entityType = value.uppercase()
                val entityPairs = mutableListOf<Pair<Int, String>>()
                idx++
                while (idx < pairs.size && pairs[idx].first != 0) {
                    entityPairs.add(pairs[idx])
                    idx++
                }
                val (newIdx, newId) = dispatchEntity(ctx, entityType, entityPairs, idx, nextId)
                idx = newIdx
                nextId = newId
            } else {
                idx++
            }
        }
        return segments
    }

    private fun dispatchEntity(
        ctx: ParseContext,
        entityType: String,
        entityPairs: List<Pair<Int, String>>,
        currentIdx: Int,
        nextId: Int,
    ): Pair<Int, Int> {
        return when (entityType) {
            "LINE" -> currentIdx to appendLine(entityPairs, ctx.scale, nextId, ctx.out)
            "CIRCLE" -> currentIdx to appendCircle(entityPairs, ctx.scale, nextId, ctx.out)
            "ARC" -> currentIdx to appendArc(entityPairs, ctx.scale, nextId, ctx.out)
            "LWPOLYLINE" -> currentIdx to appendLwPolyline(entityPairs, ctx.scale, nextId, ctx.out)
            "SPLINE" -> currentIdx to appendSpline(entityPairs, ctx.scale, nextId, ctx.out)
            "POLYLINE" -> readClassicPolyline(ctx, currentIdx, entityPairs, nextId)
            else -> currentIdx to nextId
        }
    }

    private fun appendLine(
        props: List<Pair<Int, String>>,
        scale: Double,
        startId: Int,
        out: MutableList<VectorSegment>,
    ): Int {
        val layer = layerOf(props)
        val p1 = Point2D(firstDouble(props, 10) * scale, firstDouble(props, 20) * scale)
        val p2 = Point2D(firstDouble(props, 11) * scale, firstDouble(props, 21) * scale)
        val len = p1.distanceTo(p2)
        if (len <= 1e-4) return startId
        out.add(
            VectorSegment(startId, p1, p2, len, layer, ContourAnalyzer.classifyLayerType(layer), "LINE"),
        )
        return startId + 1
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
        val segArcLen = (r * Math.toRadians(sweepDeg)) / steps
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

    private fun appendLwPolyline(
        props: List<Pair<Int, String>>,
        scale: Double,
        startId: Int,
        out: MutableList<VectorSegment>,
    ): Int {
        val layer = layerOf(props)
        val isClosed = (firstDouble(props, 70).toInt() and 1) != 0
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
        return emitPolyVertices(PolyEmitSpec(vertices, isClosed, layer, "LWPOLYLINE"), startId, out)
    }

    private fun emitPolyVertices(
        spec: PolyEmitSpec,
        startId: Int,
        out: MutableList<VectorSegment>,
    ): Int {
        if (spec.vertices.size < 2) return startId
        val layerType = ContourAnalyzer.classifyLayerType(spec.layer)
        var id = startId
        val count = if (spec.isClosed) spec.vertices.size else spec.vertices.size - 1
        for (i in 0 until count) {
            val v1 = spec.vertices[i]
            val v2 = spec.vertices[(i + 1) % spec.vertices.size]
            if (abs(v1.bulge) > 1e-4) {
                id = emitBulgeArc(v1, v2.point, spec, id, out)
            } else {
                val len = v1.point.distanceTo(v2.point)
                if (len > 1e-4) {
                    out.add(VectorSegment(id++, v1.point, v2.point, len, spec.layer, layerType, spec.entityType))
                }
            }
        }
        return id
    }

    private fun emitBulgeArc(
        v1: VertexWithBulge,
        p2: Point2D,
        spec: PolyEmitSpec,
        startId: Int,
        out: MutableList<VectorSegment>,
    ): Int {
        val layerType = ContourAnalyzer.classifyLayerType(spec.layer)
        val p1 = v1.point
        val bulge = v1.bulge
        val chord = p1.distanceTo(p2)
        if (chord <= 1e-4) return startId
        val theta = 4.0 * atan(bulge)
        val radius = chord / (2.0 * sin(abs(theta) / 2.0))
        val steps = max(6, (abs(theta) / 0.25).toInt())
        val sagittaFactor = (1.0 / bulge - bulge) / 4.0
        val cx = (p1.x + p2.x) / 2.0 - (p2.y - p1.y) * sagittaFactor
        val cy = (p1.y + p2.y) / 2.0 + (p2.x - p1.x) * sagittaFactor
        val aStart = atan2(p1.y - cy, p1.x - cx)
        val segLen = (radius * abs(theta)) / steps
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
                    layer = spec.layer,
                    layerType = layerType,
                    entityType = spec.entityType,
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
        val isClosed = (firstDouble(props, 70).toInt() and 1) != 0
        val fitPoints = collectPoints(props, 11, 21, scale)
        val ctrlPoints = collectPoints(props, 10, 20, scale)
        val pts = if (fitPoints.size >= 2) fitPoints else ctrlPoints
        if (pts.size < 2) return startId
        val vertices = pts.map { VertexWithBulge(it, 0.0) }
        return emitPolyVertices(PolyEmitSpec(vertices, isClosed, layer, "SPLINE"), startId, out)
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
        ctx: ParseContext,
        startIdx: Int,
        headerProps: List<Pair<Int, String>>,
        startId: Int,
    ): Pair<Int, Int> {
        val pairs = ctx.pairs
        val scale = ctx.scale
        val layer = layerOf(headerProps)
        val isClosed = (firstDouble(headerProps, 70).toInt() and 1) != 0
        val vertices = mutableListOf<VertexWithBulge>()
        var idx = startIdx
        var finished = false
        while (idx < pairs.size && !finished) {
            val (code, value) = pairs[idx]
            if (code == 0 && value.equals("SEQEND", ignoreCase = true)) {
                idx++
                finished = true
            } else if (code == 0 && value.equals("VERTEX", ignoreCase = true)) {
                idx++
                val vProps = mutableListOf<Pair<Int, String>>()
                while (idx < pairs.size && pairs[idx].first != 0) {
                    vProps.add(pairs[idx])
                    idx++
                }
                vertices.add(
                    VertexWithBulge(
                        Point2D(firstDouble(vProps, 10) * scale, firstDouble(vProps, 20) * scale),
                        firstDouble(vProps, 42),
                    ),
                )
            } else {
                idx++
            }
        }
        val nextId = emitPolyVertices(PolyEmitSpec(vertices, isClosed, layer, "POLYLINE"), startId, ctx.out)
        return idx to nextId
    }

    private fun layerOf(props: List<Pair<Int, String>>): String =
        props.firstOrNull { it.first == 8 }?.second?.ifBlank { "CUT" } ?: "CUT"

    private fun firstDouble(props: List<Pair<Int, String>>, code: Int): Double =
        props.firstOrNull { it.first == code }?.second?.toDoubleOrNull() ?: 0.0
}
