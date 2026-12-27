package com.northfield.vectorquote.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.northfield.vectorquote.R
import com.northfield.vectorquote.domain.ContourLoop
import com.northfield.vectorquote.domain.ParsedVectorJob
import com.northfield.vectorquote.domain.VectorLayerType
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max

@Composable
fun VectorCadCanvas(
    job: ParsedVectorJob,
    contours: List<ContourLoop>,
    showPierceOrder: Boolean,
    animateToolpath: Boolean,
    fitTrigger: Int,
    modifier: Modifier = Modifier,
) {
    val bgColor = MaterialTheme.colorScheme.background
    val gridMinorColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)
    val gridMajorColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.34f)
    val cutColor = MaterialTheme.colorScheme.primary
    val engraveColor = MaterialTheme.colorScheme.tertiary
    val openLoopColor = MaterialTheme.colorScheme.secondary
    val drillColor = Color(0xFF8B5CF6)
    val rapidColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
    val badgeBgColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val badgeTextColor = MaterialTheme.colorScheme.onSurface
    val cdCanvas = stringResource(R.string.cd_cad_canvas)

    var userZoom by remember { mutableFloatStateOf(1f) }
    var userPan by remember { mutableStateOf(Offset.Zero) }

    LaunchedEffect(fitTrigger, job.sourceName) {
        userZoom = 1f
        userPan = Offset.Zero
    }

    val infiniteTransition = rememberInfiniteTransition(label = "toolpath_tracer")
    val traceProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "tracer_progress",
    )

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
            .testTag("vector_cad_canvas")
            .semantics { contentDescription = cdCanvas }
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    userZoom = (userZoom * zoom).coerceIn(0.35f, 12f)
                    userPan += pan
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = {
                        userZoom = 1f
                        userPan = Offset.Zero
                    },
                )
            },
    ) {
        val partW = max(job.widthMm, 1.0).toFloat()
        val partH = max(job.heightMm, 1.0).toFloat()
        val usableW = size.width * 0.78f
        val usableH = size.height * 0.56f
        val baseScale = minOf(usableW / partW, usableH / partH)
        val scale = baseScale * userZoom

        val centerWorldX = ((job.boundsMinX + job.boundsMaxX) / 2.0).toFloat()
        val centerWorldY = ((job.boundsMinY + job.boundsMaxY) / 2.0).toFloat()
        val screenCenter = Offset(
            x = size.width / 2f + userPan.x,
            y = size.height * 0.44f + userPan.y,
        )

        fun worldToScreen(wx: Double, wy: Double): Offset = Offset(
            x = screenCenter.x + (wx.toFloat() - centerWorldX) * scale,
            y = screenCenter.y - (wy.toFloat() - centerWorldY) * scale,
        )

        drawCadGrid(
            scale = scale,
            screenCenter = screenCenter,
            centerWorldX = centerWorldX,
            centerWorldY = centerWorldY,
            minorColor = gridMinorColor,
            majorColor = gridMajorColor,
        )

        drawBoundingBox(
            job = job,
            worldToScreen = ::worldToScreen,
            outlineColor = gridMajorColor,
        )

        // Rapid travel dotted lines between contours
        if (showPierceOrder && contours.size > 1) {
            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
            for (i in 0 until contours.size - 1) {
                val p1 = worldToScreen(contours[i].endPoint.x, contours[i].endPoint.y)
                val p2 = worldToScreen(contours[i + 1].startPoint.x, contours[i + 1].startPoint.y)
                drawLine(
                    color = rapidColor,
                    start = p1,
                    end = p2,
                    strokeWidth = 1.6f,
                    pathEffect = dashEffect,
                )
            }
        }

        // Vector geometry contours
        val engraveDash = PathEffect.dashPathEffect(floatArrayOf(12f, 6f), 0f)
        for (contour in contours) {
            val isOpenCut = !contour.isClosed && contour.layerType == VectorLayerType.CUT
            val strokeColor = when {
                isOpenCut -> openLoopColor
                contour.layerType == VectorLayerType.ENGRAVE -> engraveColor
                contour.layerType == VectorLayerType.DRILL -> drillColor
                else -> cutColor
            }
            val strokeWidth = if (isOpenCut) 5.5f else 4.2f
            val effect = if (contour.layerType == VectorLayerType.ENGRAVE) engraveDash else null

            for (seg in contour.segments) {
                drawLine(
                    color = strokeColor,
                    start = worldToScreen(seg.start.x, seg.start.y),
                    end = worldToScreen(seg.end.x, seg.end.y),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round,
                    pathEffect = effect,
                )
            }

            if (isOpenCut) {
                val sPt = worldToScreen(contour.startPoint.x, contour.startPoint.y)
                val ePt = worldToScreen(contour.endPoint.x, contour.endPoint.y)
                drawCircle(
                    color = openLoopColor.copy(alpha = 0.28f),
                    radius = 18f,
                    center = sPt,
                )
                drawCircle(
                    color = openLoopColor,
                    radius = 10f,
                    center = sPt,
                    style = Stroke(width = 3f),
                )
                drawCircle(
                    color = openLoopColor.copy(alpha = 0.28f),
                    radius = 18f,
                    center = ePt,
                )
                drawCircle(
                    color = openLoopColor,
                    radius = 10f,
                    center = ePt,
                    style = Stroke(width = 3f),
                )
            }

            if (showPierceOrder) {
                val piercePt = worldToScreen(contour.startPoint.x, contour.startPoint.y)
                drawCircle(color = openLoopColor, radius = 6.5f, center = piercePt)
                drawPierceBadge(
                    center = piercePt,
                    order = contour.pierceOrder,
                    badgeBg = badgeBgColor,
                    badgeText = badgeTextColor,
                )
            }
        }

        if (animateToolpath && contours.isNotEmpty()) {
            drawAnimatedHead(contours, traceProgress, ::worldToScreen, openLoopColor)
        }
    }
}

private fun DrawScope.drawCadGrid(
    scale: Float,
    screenCenter: Offset,
    centerWorldX: Float,
    centerWorldY: Float,
    minorColor: Color,
    majorColor: Color,
) {
    val stepMm = when {
        scale > 12f -> 5f
        scale > 4f -> 10f
        scale > 1.5f -> 25f
        else -> 50f
    }
    val minWorldX = centerWorldX - (screenCenter.x / scale)
    val maxWorldX = centerWorldX + ((size.width - screenCenter.x) / scale)
    val minWorldY = centerWorldY - ((size.height - screenCenter.y) / scale)
    val maxWorldY = centerWorldY + (screenCenter.y / scale)

    val startX = floor(minWorldX / stepMm) * stepMm
    val endX = ceil(maxWorldX / stepMm) * stepMm
    var x = startX
    while (x <= endX) {
        val sx = screenCenter.x + (x - centerWorldX) * scale
        val isMajor = ((x / (stepMm * 5f)).toInt() * (stepMm * 5f)) == x
        drawLine(
            color = if (isMajor) majorColor else minorColor,
            start = Offset(sx, 0f),
            end = Offset(sx, size.height),
            strokeWidth = if (isMajor) 1.5f else 0.8f,
        )
        x += stepMm
    }

    val startY = floor(minWorldY / stepMm) * stepMm
    val endY = ceil(maxWorldY / stepMm) * stepMm
    var y = startY
    while (y <= endY) {
        val sy = screenCenter.y - (y - centerWorldY) * scale
        val isMajor = ((y / (stepMm * 5f)).toInt() * (stepMm * 5f)) == y
        drawLine(
            color = if (isMajor) majorColor else minorColor,
            start = Offset(0f, sy),
            end = Offset(size.width, sy),
            strokeWidth = if (isMajor) 1.5f else 0.8f,
        )
        y += stepMm
    }
}

private fun DrawScope.drawBoundingBox(
    job: ParsedVectorJob,
    worldToScreen: (Double, Double) -> Offset,
    outlineColor: Color,
) {
    if (job.segments.isEmpty()) return
    val tl = worldToScreen(job.boundsMinX, job.boundsMaxY)
    val br = worldToScreen(job.boundsMaxX, job.boundsMinY)
    val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
    drawRect(
        color = outlineColor,
        topLeft = tl,
        size = androidx.compose.ui.geometry.Size(br.x - tl.x, br.y - tl.y),
        style = Stroke(width = 1.5f, pathEffect = dash),
    )
}

private fun DrawScope.drawPierceBadge(
    center: Offset,
    order: Int,
    badgeBg: Color,
    badgeText: Color,
) {
    val label = "P$order"
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(
            (badgeText.red * 255).toInt(),
            (badgeText.green * 255).toInt(),
            (badgeText.blue * 255).toInt(),
        )
        textSize = 24f
        isFakeBoldText = true
    }
    val bx = center.x + 8f
    val by = center.y - 8f
    drawRoundRect(
        color = badgeBg.copy(alpha = 0.88f),
        topLeft = Offset(bx - 4f, by - 22f),
        size = androidx.compose.ui.geometry.Size(14f + label.length * 14f, 28f),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f),
    )
    drawContext.canvas.nativeCanvas.drawText(label, bx + 2f, by, paint)
}

private fun DrawScope.drawAnimatedHead(
    contours: List<ContourLoop>,
    progress: Float,
    worldToScreen: (Double, Double) -> Offset,
    headColor: Color,
) {
    val allSegs = contours.flatMap { it.segments }
    if (allSegs.isEmpty()) return
    val targetIdx = ((allSegs.size - 1) * progress).toInt().coerceIn(0, allSegs.lastIndex)
    val seg = allSegs[targetIdx]
    val localFrac = ((allSegs.size - 1) * progress) - targetIdx
    val wx = seg.start.x + (seg.end.x - seg.start.x) * localFrac
    val wy = seg.start.y + (seg.end.y - seg.start.y) * localFrac
    val pt = worldToScreen(wx, wy)
    drawCircle(color = headColor.copy(alpha = 0.35f), radius = 22f, center = pt)
    drawCircle(color = headColor, radius = 9f, center = pt)
}
