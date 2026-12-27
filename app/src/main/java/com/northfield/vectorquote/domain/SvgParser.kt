package com.northfield.vectorquote.domain

import org.w3c.dom.Element
import org.w3c.dom.Node
import org.xml.sax.InputSource
import org.xml.sax.SAXException
import java.io.IOException
import java.io.StringReader
import javax.xml.parsers.DocumentBuilderFactory
import javax.xml.parsers.ParserConfigurationException
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object SvgParser {
    private const val PX_TO_MM = 25.4 / 96.0
    private const val CURVE_STEPS = 12
    private const val CIRCLE_STEPS = 36

    private data class EmitTarget(
        val layer: String,
        val layerType: VectorLayerType,
        val entityType: String,
        val scale: Double,
        val out: MutableList<VectorSegment>,
    )

    private class PathCursor(
        var cmd: Char = 'M',
        var curr: Point2D = Point2D(0.0, 0.0),
        var subStart: Point2D = Point2D(0.0, 0.0),
        var nextId: Int = 1,
    )

    fun parse(
        content: String,
        sourceName: String = "part.svg",
    ): ParsedVectorJob {
        val warnings = mutableListOf<String>()
        val segments = mutableListOf<VectorSegment>()
        var detectedUnit = LengthUnit.MM

        try {
            val factory = DocumentBuilderFactory.newInstance().apply {
                isNamespaceAware = false
                setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
                setFeature("http://xml.org/sax/features/external-general-entities", false)
                setFeature("http://xml.org/sax/features/external-parameter-entities", false)
            }
            val doc = factory.newDocumentBuilder().parse(InputSource(StringReader(content)))
            val root = doc.documentElement
            val (unit, scaleToMm) = resolveScale(root)
            detectedUnit = unit
            walkElement(root, "CUT", scaleToMm, 1, segments)
        } catch (e: SAXException) {
            warnings.add("SVG parse notice: ${e.message ?: "malformed XML"}")
        } catch (e: IOException) {
            warnings.add("SVG read notice: ${e.message ?: "I/O error"}")
        } catch (e: ParserConfigurationException) {
            warnings.add("SVG parser error: ${e.message ?: "config"}")
        }

        return ContourAnalyzer.analyze(
            sourceName = sourceName,
            format = VectorFormat.SVG,
            detectedUnit = detectedUnit,
            rawSegments = segments,
            preWarnings = warnings,
        )
    }

    private fun resolveScale(root: Element): Pair<LengthUnit, Double> {
        val widthAttr = root.getAttribute("width")
        val viewBox = parseNumbers(root.getAttribute("viewBox"))
        val hasViewBoxW = viewBox.size == 4 && viewBox[2] > 0.0

        return when {
            widthAttr.endsWith("in", ignoreCase = true) -> {
                val widthIn = widthAttr.dropLast(2).trim().toDoubleOrNull()
                val scale = if (hasViewBoxW && widthIn != null) (widthIn * 25.4) / viewBox[2] else 25.4
                LengthUnit.INCH to scale
            }
            widthAttr.endsWith("mm", ignoreCase = true) && hasViewBoxW -> {
                val widthMm = widthAttr.dropLast(2).trim().toDoubleOrNull()
                LengthUnit.MM to (if (widthMm != null) widthMm / viewBox[2] else 1.0)
            }
            viewBox.isEmpty() && widthAttr.endsWith("px", ignoreCase = true) -> LengthUnit.MM to PX_TO_MM
            else -> LengthUnit.MM to 1.0
        }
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
        val target = EmitTarget(layer, layerType, element.tagName.uppercase(), scale, out)

        when (element.tagName.lowercase()) {
            "line" -> {
                val p1 = Point2D(attrD(element, "x1") * scale, attrD(element, "y1") * scale)
                val p2 = Point2D(attrD(element, "x2") * scale, attrD(element, "y2") * scale)
                id = addSeg(p1, p2, target.copy(entityType = "SVG_LINE"), id)
            }
            "rect" -> id = parseRect(element, target.copy(entityType = "SVG_RECT"), id)
            "circle" -> {
                val cx = attrD(element, "cx") * scale
                val cy = attrD(element, "cy") * scale
                val r = attrD(element, "r") * scale
                id = emitEllipse(Point2D(cx, cy), r, r, target.copy(entityType = "SVG_CIRCLE"), id)
            }
            "ellipse" -> {
                val cx = attrD(element, "cx") * scale
                val cy = attrD(element, "cy") * scale
                val rx = attrD(element, "rx") * scale
                val ry = attrD(element, "ry") * scale
                id = emitEllipse(Point2D(cx, cy), rx, ry, target.copy(entityType = "SVG_ELLIPSE"), id)
            }
            "polygon", "polyline" -> {
                val pts = parseNumbers(element.getAttribute("points"))
                val closed = element.tagName.equals("polygon", ignoreCase = true)
                val vertices = (0 until pts.size - 1 step 2).map { i ->
                    Point2D(pts[i] * scale, pts[i + 1] * scale)
                }
                id = emitPolygonPoints(vertices, closed, target.copy(entityType = "SVG_POLY"), id)
            }
            "path" -> id = parsePathD(element.getAttribute("d"), target.copy(entityType = "SVG_PATH"), id)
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

    private fun parseRect(element: Element, target: EmitTarget, startId: Int): Int {
        val x = attrD(element, "x") * target.scale
        val y = attrD(element, "y") * target.scale
        val w = attrD(element, "width") * target.scale
        val h = attrD(element, "height") * target.scale
        if (w <= 1e-4 || h <= 1e-4) return startId
        val pts = listOf(Point2D(x, y), Point2D(x + w, y), Point2D(x + w, y + h), Point2D(x, y + h))
        return emitPolygonPoints(pts, closed = true, target = target, startId = startId)
    }

    private fun emitEllipse(
        center: Point2D,
        rx: Double,
        ry: Double,
        target: EmitTarget,
        startId: Int,
    ): Int {
        if (rx <= 1e-4 || ry <= 1e-4) return startId
        var id = startId
        for (s in 0 until CIRCLE_STEPS) {
            val a1 = 2.0 * PI * s / CIRCLE_STEPS
            val a2 = 2.0 * PI * (s + 1) / CIRCLE_STEPS
            val p1 = Point2D(center.x + rx * cos(a1), center.y + ry * sin(a1))
            val p2 = Point2D(center.x + rx * cos(a2), center.y + ry * sin(a2))
            id = addSeg(p1, p2, target, id)
        }
        return id
    }

    private fun emitPolygonPoints(
        pts: List<Point2D>,
        closed: Boolean,
        target: EmitTarget,
        startId: Int,
    ): Int {
        if (pts.size < 2) return startId
        var id = startId
        val count = if (closed) pts.size else pts.size - 1
        for (i in 0 until count) {
            id = addSeg(pts[i], pts[(i + 1) % pts.size], target, id)
        }
        return id
    }

    private fun parsePathD(d: String, target: EmitTarget, startId: Int): Int {
        val tokens = Regex("[A-Za-z]|[-+]?(?:\\d+\\.?\\d*|\\.\\d+)(?:[eE][-+]?\\d+)?")
            .findAll(d)
            .map { it.value }
            .toList()
        val cursor = PathCursor(nextId = startId)
        var idx = 0

        while (idx < tokens.size) {
            val t = tokens[idx]
            if (t.length == 1 && t[0].isLetter()) {
                cursor.cmd = t[0]
                idx++
                if (cursor.cmd == 'Z' || cursor.cmd == 'z') {
                    cursor.nextId = addSeg(cursor.curr, cursor.subStart, target, cursor.nextId)
                    cursor.curr = cursor.subStart
                }
            } else {
                idx = applyPathCommand(tokens, idx, target, cursor)
            }
        }
        return cursor.nextId
    }

    private fun applyPathCommand(
        tokens: List<String>,
        idx: Int,
        target: EmitTarget,
        cursor: PathCursor,
    ): Int {
        val isRel = cursor.cmd.isLowerCase()
        val s = target.scale
        return when (cursor.cmd.uppercaseChar()) {
            'M' -> {
                val x = nextNum(tokens, idx) * s
                val y = nextNum(tokens, idx + 1) * s
                cursor.curr = if (isRel) Point2D(cursor.curr.x + x, cursor.curr.y + y) else Point2D(x, y)
                cursor.subStart = cursor.curr
                cursor.cmd = if (isRel) 'l' else 'L'
                idx + 2
            }
            'L' -> {
                val next = readPoint(tokens, idx, s, isRel, cursor.curr)
                cursor.nextId = addSeg(cursor.curr, next, target, cursor.nextId)
                cursor.curr = next
                idx + 2
            }
            'H' -> {
                val x = nextNum(tokens, idx) * s
                val next = if (isRel) Point2D(cursor.curr.x + x, cursor.curr.y) else Point2D(x, cursor.curr.y)
                cursor.nextId = addSeg(cursor.curr, next, target, cursor.nextId)
                cursor.curr = next
                idx + 1
            }
            'V' -> {
                val y = nextNum(tokens, idx) * s
                val next = if (isRel) Point2D(cursor.curr.x, cursor.curr.y + y) else Point2D(cursor.curr.x, y)
                cursor.nextId = addSeg(cursor.curr, next, target, cursor.nextId)
                cursor.curr = next
                idx + 1
            }
            'Q' -> {
                val ctrl = readPoint(tokens, idx, s, isRel, cursor.curr)
                val end = readPoint(tokens, idx + 2, s, isRel, cursor.curr)
                emitQuadCurve(cursor, ctrl, end, target)
                idx + 4
            }
            'C' -> {
                val c1 = readPoint(tokens, idx, s, isRel, cursor.curr)
                val c2 = readPoint(tokens, idx + 2, s, isRel, cursor.curr)
                val end = readPoint(tokens, idx + 4, s, isRel, cursor.curr)
                emitCubicCurve(cursor, c1, c2, end, target)
                idx + 6
            }
            'A' -> {
                val end = readPoint(tokens, idx + 5, s, isRel, cursor.curr)
                cursor.nextId = addSeg(cursor.curr, end, target, cursor.nextId)
                cursor.curr = end
                idx + 7
            }
            else -> idx + 1
        }
    }

    private fun readPoint(
        tokens: List<String>,
        idx: Int,
        scale: Double,
        isRel: Boolean,
        origin: Point2D,
    ): Point2D {
        val x = nextNum(tokens, idx) * scale
        val y = nextNum(tokens, idx + 1) * scale
        return if (isRel) Point2D(origin.x + x, origin.y + y) else Point2D(x, y)
    }

    private fun emitQuadCurve(cursor: PathCursor, ctrl: Point2D, end: Point2D, target: EmitTarget) {
        var prev = cursor.curr
        for (step in 1..CURVE_STEPS) {
            val u = step.toDouble() / CURVE_STEPS
            val inv = 1.0 - u
            val pt = Point2D(
                inv * inv * cursor.curr.x + 2 * inv * u * ctrl.x + u * u * end.x,
                inv * inv * cursor.curr.y + 2 * inv * u * ctrl.y + u * u * end.y,
            )
            cursor.nextId = addSeg(prev, pt, target, cursor.nextId)
            prev = pt
        }
        cursor.curr = end
    }

    private fun emitCubicCurve(
        cursor: PathCursor,
        c1: Point2D,
        c2: Point2D,
        end: Point2D,
        target: EmitTarget,
    ) {
        var prev = cursor.curr
        for (step in 1..CURVE_STEPS) {
            val u = step.toDouble() / CURVE_STEPS
            val inv = 1.0 - u
            val pt = Point2D(
                inv * inv * inv * cursor.curr.x + 3 * inv * inv * u * c1.x +
                    3 * inv * u * u * c2.x + u * u * u * end.x,
                inv * inv * inv * cursor.curr.y + 3 * inv * inv * u * c1.y +
                    3 * inv * u * u * c2.y + u * u * u * end.y,
            )
            cursor.nextId = addSeg(prev, pt, target, cursor.nextId)
            prev = pt
        }
        cursor.curr = end
    }

    private fun nextNum(tokens: List<String>, idx: Int): Double =
        tokens.getOrNull(idx)?.toDoubleOrNull() ?: 0.0

    private fun addSeg(p1: Point2D, p2: Point2D, target: EmitTarget, id: Int): Int {
        val len = p1.distanceTo(p2)
        if (len <= 1e-4) return id
        target.out.add(VectorSegment(id, p1, p2, len, target.layer, target.layerType, target.entityType))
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
