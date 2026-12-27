package com.northfield.vectorquote.domain

import org.w3c.dom.Element
import org.w3c.dom.Node
import org.xml.sax.InputSource
import java.io.StringReader
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

object SvgParser {
    private const val PX_TO_MM = 25.4 / 96.0
    private const val CURVE_STEPS = 12
    private const val CIRCLE_STEPS = 36

    fun parse(
        content: String,
        sourceName: String = "part.svg",
    ): ParsedVectorJob {
        val warnings = mutableListOf<String>()
        val segments = mutableListOf<VectorSegment>()
        var detectedUnit = LengthUnit.MM
        var scaleToMm = 1.0

        try {
            val factory = DocumentBuilderFactory.newInstance().apply {
                isNamespaceAware = false
                setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
                setFeature("http://xml.org/sax/features/external-general-entities", false)
                setFeature("http://xml.org/sax/features/external-parameter-entities", false)
            }
            val doc = factory.newDocumentBuilder().parse(InputSource(StringReader(content)))
            val root = doc.documentElement
            val widthAttr = root.getAttribute("width")
            val viewBox = parseNumbers(root.getAttribute("viewBox"))

            if (widthAttr.endsWith("in", ignoreCase = true)) {
                detectedUnit = LengthUnit.INCH
                if (viewBox.size == 4 && viewBox[2] > 0.0) {
                    val widthInches = widthAttr.dropLast(2).trim().toDoubleOrNull()
                    if (widthInches != null) {
                        scaleToMm = (widthInches * 25.4) / viewBox[2]
                    }
                } else {
                    scaleToMm = 25.4
                }
            } else if (widthAttr.endsWith("mm", ignoreCase = true) && viewBox.size == 4 && viewBox[2] > 0.0) {
                val widthMm = widthAttr.dropLast(2).trim().toDoubleOrNull()
                if (widthMm != null) scaleToMm = widthMm / viewBox[2]
            } else if (viewBox.isEmpty() && widthAttr.endsWith("px", ignoreCase = true)) {
                scaleToMm = PX_TO_MM
            }

            var nextId = 1
            nextId = walkElement(root, "CUT", scaleToMm, nextId, segments)
        } catch (e: Exception) {
            warnings.add("SVG parse notice: ${e.message ?: "malformed XML"}")
        }

        return ContourAnalyzer.analyze(
            sourceName = sourceName,
            format = VectorFormat.SVG,
            detectedUnit = detectedUnit,
            rawSegments = segments,
            preWarnings = warnings,
        )
    }

    private fun walkElement(
        element: Element,
        inheritedLayer: String,
        scale: Double,
        startId: Int,
        out: MutableList<VectorSegment>,
    ): Int {
        var id = startId
        val idAttr = element.getAttribute("id")
        val layer = if (idAttr.isNotBlank()) idAttr else inheritedLayer
        val layerType = ContourAnalyzer.classifyLayerType(layer)

        when (element.tagName.lowercase()) {
            "line" -> {
                val p1 = Point2D(attrD(element, "x1") * scale, attrD(element, "y1") * scale)
                val p2 = Point2D(attrD(element, "x2") * scale, attrD(element, "y2") * scale)
                id = addSeg(p1, p2, layer, layerType, "SVG_LINE", id, out)
            }
            "rect" -> id = parseRect(element, layer, layerType, scale, id, out)
            "circle" -> {
                val cx = attrD(element, "cx") * scale
                val cy = attrD(element, "cy") * scale
                val r = attrD(element, "r") * scale
                id = emitEllipse(cx, cy, r, r, layer, layerType, "SVG_CIRCLE", id, out)
            }
            "ellipse" -> {
                val cx = attrD(element, "cx") * scale
                val cy = attrD(element, "cy") * scale
                val rx = attrD(element, "rx") * scale
                val ry = attrD(element, "ry") * scale
                id = emitEllipse(cx, cy, rx, ry, layer, layerType, "SVG_ELLIPSE", id, out)
            }
            "polygon", "polyline" -> {
                val pts = parseNumbers(element.getAttribute("points"))
                val closed = element.tagName.equals("polygon", ignoreCase = true)
                val vertices = mutableListOf<Point2D>()
                var i = 0
                while (i + 1 < pts.size) {
                    vertices.add(Point2D(pts[i] * scale, pts[i + 1] * scale))
                    i += 2
                }
                id = emitPolygonPoints(vertices, closed, layer, layerType, "SVG_POLY", id, out)
            }
            "path" -> id = parsePathD(element.getAttribute("d"), layer, layerType, scale, id, out)
        }

        val children = element.childNodes
        for (i in 0 until children.length) {
            val child = children.item(i)
            if (child.nodeType == Node.ELEMENT_NODE) {
                id = walkElement(child as Element, layer, scale, id, out)
            }
        }
        return id
    }

    private fun parseRect(
        element: Element,
        layer: String,
        layerType: VectorLayerType,
        scale: Double,
        startId: Int,
        out: MutableList<VectorSegment>,
    ): Int {
        val x = attrD(element, "x") * scale
        val y = attrD(element, "y") * scale
        val w = attrD(element, "width") * scale
        val h = attrD(element, "height") * scale
        if (w <= 1e-4 || h <= 1e-4) return startId
        val pts = listOf(
            Point2D(x, y),
            Point2D(x + w, y),
            Point2D(x + w, y + h),
            Point2D(x, y + h),
        )
        return emitPolygonPoints(pts, true, layer, layerType, "SVG_RECT", startId, out)
    }

    private fun emitEllipse(
        cx: Double,
        cy: Double,
        rx: Double,
        ry: Double,
        layer: String,
        layerType: VectorLayerType,
        entityType: String,
        startId: Int,
        out: MutableList<VectorSegment>,
    ): Int {
        if (rx <= 1e-4 || ry <= 1e-4) return startId
        var id = startId
        for (s in 0 until CIRCLE_STEPS) {
            val a1 = 2.0 * PI * s / CIRCLE_STEPS
            val a2 = 2.0 * PI * (s + 1) / CIRCLE_STEPS
            val p1 = Point2D(cx + rx * cos(a1), cy + ry * sin(a1))
            val p2 = Point2D(cx + rx * cos(a2), cy + ry * sin(a2))
            id = addSeg(p1, p2, layer, layerType, entityType, id, out)
        }
        return id
    }

    private fun emitPolygonPoints(
        pts: List<Point2D>,
        closed: Boolean,
        layer: String,
        layerType: VectorLayerType,
        entityType: String,
        startId: Int,
        out: MutableList<VectorSegment>,
    ): Int {
        if (pts.size < 2) return startId
        var id = startId
        val count = if (closed) pts.size else pts.size - 1
        for (i in 0 until count) {
            id = addSeg(pts[i], pts[(i + 1) % pts.size], layer, layerType, entityType, id, out)
        }
        return id
    }

    private fun parsePathD(
        d: String,
        layer: String,
        layerType: VectorLayerType,
        scale: Double,
        startId: Int,
        out: MutableList<VectorSegment>,
    ): Int {
        val tokens = tokenizePath(d)
        var idx = 0
        var cmd = 'M'
        var curr = Point2D(0.0, 0.0)
        var subStart = curr
        var id = startId

        while (idx < tokens.size) {
            val t = tokens[idx]
            if (t.length == 1 && t[0].isLetter()) {
                cmd = t[0]
                idx++
                if (cmd == 'Z' || cmd == 'z') {
                    id = addSeg(curr, subStart, layer, layerType, "SVG_PATH", id, out)
                    curr = subStart
                }
                continue
            }

            val isRel = cmd.isLowerCase()
            when (cmd.uppercaseChar()) {
                'M' -> {
                    val x = nextNum(tokens, idx) * scale
                    val y = nextNum(tokens, idx + 1) * scale
                    idx += 2
                    curr = if (isRel) Point2D(curr.x + x, curr.y + y) else Point2D(x, y)
                    subStart = curr
                    cmd = if (isRel) 'l' else 'L'
                }
                'L' -> {
                    val x = nextNum(tokens, idx) * scale
                    val y = nextNum(tokens, idx + 1) * scale
                    idx += 2
                    val next = if (isRel) Point2D(curr.x + x, curr.y + y) else Point2D(x, y)
                    id = addSeg(curr, next, layer, layerType, "SVG_PATH", id, out)
                    curr = next
                }
                'H' -> {
                    val x = nextNum(tokens, idx) * scale
                    idx += 1
                    val next = if (isRel) Point2D(curr.x + x, curr.y) else Point2D(x, curr.y)
                    id = addSeg(curr, next, layer, layerType, "SVG_PATH", id, out)
                    curr = next
                }
                'V' -> {
                    val y = nextNum(tokens, idx) * scale
                    idx += 1
                    val next = if (isRel) Point2D(curr.x, curr.y + y) else Point2D(curr.x, y)
                    id = addSeg(curr, next, layer, layerType, "SVG_PATH", id, out)
                    curr = next
                }
                'Q' -> {
                    val cx = nextNum(tokens, idx) * scale
                    val cy = nextNum(tokens, idx + 1) * scale
                    val ex = nextNum(tokens, idx + 2) * scale
                    val ey = nextNum(tokens, idx + 3) * scale
                    idx += 4
                    val c = if (isRel) Point2D(curr.x + cx, curr.y + cy) else Point2D(cx, cy)
                    val end = if (isRel) Point2D(curr.x + ex, curr.y + ey) else Point2D(ex, ey)
                    var prev = curr
                    for (step in 1..CURVE_STEPS) {
                        val u = step.toDouble() / CURVE_STEPS
                        val inv = 1.0 - u
                        val pt = Point2D(
                            inv * inv * curr.x + 2 * inv * u * c.x + u * u * end.x,
                            inv * inv * curr.y + 2 * inv * u * c.y + u * u * end.y,
                        )
                        id = addSeg(prev, pt, layer, layerType, "SVG_PATH", id, out)
                        prev = pt
                    }
                    curr = end
                }
                'C' -> {
                    val c1x = nextNum(tokens, idx) * scale
                    val c1y = nextNum(tokens, idx + 1) * scale
                    val c2x = nextNum(tokens, idx + 2) * scale
                    val c2y = nextNum(tokens, idx + 3) * scale
                    val ex = nextNum(tokens, idx + 4) * scale
                    val ey = nextNum(tokens, idx + 5) * scale
                    idx += 6
                    val c1 = if (isRel) Point2D(curr.x + c1x, curr.y + c1y) else Point2D(c1x, c1y)
                    val c2 = if (isRel) Point2D(curr.x + c2x, curr.y + c2y) else Point2D(c2x, c2y)
                    val end = if (isRel) Point2D(curr.x + ex, curr.y + ey) else Point2D(ex, ey)
                    var prev = curr
                    for (step in 1..CURVE_STEPS) {
                        val u = step.toDouble() / CURVE_STEPS
                        val inv = 1.0 - u
                        val pt = Point2D(
                            inv * inv * inv * curr.x + 3 * inv * inv * u * c1.x +
                                3 * inv * u * u * c2.x + u * u * u * end.x,
                            inv * inv * inv * curr.y + 3 * inv * inv * u * c1.y +
                                3 * inv * u * u * c2.y + u * u * u * end.y,
                        )
                        id = addSeg(prev, pt, layer, layerType, "SVG_PATH", id, out)
                        prev = pt
                    }
                    curr = end
                }
                'A' -> {
                    // Approximate endpoint chord across arc parameters (rx ry rot largeArc sweep x y)
                    val ex = nextNum(tokens, idx + 5) * scale
                    val ey = nextNum(tokens, idx + 6) * scale
                    idx += 7
                    val end = if (isRel) Point2D(curr.x + ex, curr.y + ey) else Point2D(ex, ey)
                    id = addSeg(curr, end, layer, layerType, "SVG_PATH", id, out)
                    curr = end
                }
                else -> idx++
            }
        }
        return id
    }

    private fun tokenizePath(d: String): List<String> {
        val regex = Regex("[A-Za-z]|[-+]?(?:\\d+\\.?\\d*|\\.\\d+)(?:[eE][-+]?\\d+)?")
        return regex.findAll(d).map { it.value }.toList()
    }

    private fun nextNum(tokens: List<String>, idx: Int): Double =
        tokens.getOrNull(idx)?.toDoubleOrNull() ?: 0.0

    private fun addSeg(
        p1: Point2D,
        p2: Point2D,
        layer: String,
        layerType: VectorLayerType,
        entityType: String,
        id: Int,
        out: MutableList<VectorSegment>,
    ): Int {
        val len = p1.distanceTo(p2)
        if (len <= 1e-4) return id
        out.add(VectorSegment(id, p1, p2, len, layer, layerType, entityType))
        return id + 1
    }

    private fun parseNumbers(text: String): List<Double> {
        if (text.isBlank()) return emptyList()
        return Regex("[-+]?(?:\\d+\\.?\\d*|\\.\\d+)(?:[eE][-+]?\\d+)?")
            .findAll(text)
            .mapNotNull { it.value.toDoubleOrNull() }
            .toList()
    }

    private fun attrD(el: Element, name: String): Double =
        el.getAttribute(name).replace("mm", "").replace("px", "").trim().toDoubleOrNull() ?: 0.0
}
