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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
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

private data class CadViewport(
    val scale: Float,
    val screenCenter: Offset,
    val centerWorldX: Float,
    val centerWorldY: Float,
) {
    fun toScreen(wx: Double, wy: Double): Offset = Offset(
        x = screenCenter.x + (wx.toFloat() - centerWorldX) * scale,
        y = screenCenter.y - (wy.toFloat() - centerWorldY) * scale,
    )
}

private data class CadPalette(
    val minorGrid: Color,
    val majorGrid: Color,
    val cut: Color,
    val engrave: Color,
    val openLoop: Color,
    val drill: Color,
    val rapid: Color,
    val badgeBg: Color,
    val badgeText: Color,
)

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
    val isDark = bgColor.luminance() < 0.5f
    val palette = CadPalette(
        minorGrid = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f),
        majorGrid = MaterialTheme.colorScheme.outline.copy(alpha = 0.34f),
        cut = MaterialTheme.colorScheme.primary,
        engrave = MaterialTheme.colorScheme.tertiary,
        openLoop = MaterialTheme.colorScheme.secondary,
        drill = if (isDark) Color(0xFFA78BFA) else Color(0xFF6D28D9),
        rapid = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
        badgeBg = MaterialTheme.colorScheme.surfaceContainerHigh,
        badgeText = MaterialTheme.colorScheme.onSurface,
    )
    val cdCanvas = stringResource(R.string.cd_cad_canvas)

    var userZoom by rememberSaveable { mutableFloatStateOf(1f) }
    var userPanX by rememberSaveable { mutableFloatStateOf(0f) }
    var userPanY by rememberSaveable { mutableFloatStateOf(0f) }
    var lastFitTrigger by rememberSaveable { mutableIntStateOf(fitTrigger) }
    var lastPartName by rememberSaveable { mutableStateOf(job.sourceName) }

    LaunchedEffect(fitTrigger, job.sourceName) {
        if (fitTrigger != lastFitTrigger || job.sourceName != lastPartName) {
            userZoom = 1f
            userPanX = 0f
            userPanY = 0f
            lastFitTrigger = fitTrigger
            lastPartName = job.sourceName
        }
    }

    val traceProgress = if (animateToolpath) {
        val infiniteTransition = rememberInfiniteTransition(label = "toolpath_tracer")
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4500, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "tracer_progress",
        ).value
    } else {
        0f
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
            .testTag("vector_cad_canvas")
            .semantics { contentDescription = cdCanvas }
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    userZoom = (userZoom * zoom).coerceIn(0.35f, 12f)
                    userPanX += pan.x
                    userPanY += pan.y
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = {
                        userZoom = 1f
                        userPanX = 0f
                        userPanY = 0f
                    },
                )
            },
    ) {
        val partW = max(job.widthMm, 1.0).toFloat()
        val partH = max(job.heightMm, 1.0).toFloat()
        val baseScale = minOf((size.width * 0.78f) / partW, (size.height * 0.56f) / partH)
        val viewport = CadViewport(
            scale = baseScale * userZoom,
            screenCenter = Offset(size.width / 2f + userPanX, size.height * 0.44f + userPanY),
            centerWorldX = ((job.boundsMinX + job.boundsMaxX) / 2.0).toFloat(),
            centerWorldY = ((job.boundsMinY + job.boundsMaxY) / 2.0).toFloat(),
        )

        drawCadGrid(viewport, palette)
        drawBoundingBox(job, viewport, palette.majorGrid)
        drawRapidTravelLines(contours, showPierceOrder, viewport, palette.rapid)
        drawContourLoops(contours, showPierceOrder, viewport, palette)
        if (animateToolpath && contours.isNotEmpty()) {
            drawAnimatedHead(contours, traceProgress, viewport, palette.openLoop)
        }
    }
}

private fun DrawScope.drawRapidTravelLines(
    contours: List<ContourLoop>,
    showPierceOrder: Boolean,
    viewport: CadViewport,
    rapidColor: Color,
) {
    if (!showPierceOrder || contours.size <= 1) return
    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
    for (i in 0 until contours.size - 1) {
        drawLine(
            color = rapidColor,
            start = viewport.toScreen(contours[i].endPoint.x, contours[i].endPoint.y),
            end = viewport.toScreen(contours[i + 1].startPoint.x, contours[i + 1].startPoint.y),
            strokeWidth = 1.6f,
            pathEffect = dashEffect,
        )
    }
}

private fun DrawScope.drawContourLoops(
    contours: List<ContourLoop>,
    showPierceOrder: Boolean,
    viewport: CadViewport,
    palette: CadPalette,
) {
    val engraveDash = PathEffect.dashPathEffect(floatArrayOf(12f, 6f), 0f)
    for (contour in contours) {
        val isOpenCut = !contour.isClosed && contour.layerType == VectorLayerType.CUT
        val strokeColor = when {
            isOpenCut -> palette.openLoop
            contour.layerType == VectorLayerType.ENGRAVE -> palette.engrave
            contour.layerType == VectorLayerType.DRILL -> palette.drill
            else -> palette.cut
        }
        val strokeWidth = if (isOpenCut) 5.5f else 4.2f
        val effect = if (contour.layerType == VectorLayerType.ENGRAVE) engraveDash else null

        for (seg in contour.segments) {
            drawLine(
                color = strokeColor,
                start = viewport.toScreen(seg.start.x, seg.start.y),
                end = viewport.toScreen(seg.end.x, seg.end.y),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round,
                pathEffect = effect,
            )
        }

        if (isOpenCut) {
            drawOpenEndpointHalo(viewport.toScreen(contour.startPoint.x, contour.startPoint.y), palette.openLoop)
            drawOpenEndpointHalo(viewport.toScreen(contour.endPoint.x, contour.endPoint.y), palette.openLoop)
        }

        if (showPierceOrder) {
            val piercePt = viewport.toScreen(contour.startPoint.x, contour.startPoint.y)
            drawCircle(color = palette.openLoop, radius = 6.5f, center = piercePt)
            drawPierceBadge(piercePt, contour.pierceOrder, palette.badgeBg, palette.badgeText)
        }
    }
}

private fun DrawScope.drawOpenEndpointHalo(center: Offset, color: Color) {
    drawCircle(color = color.copy(alpha = 0.28f), radius = 18f, center = center)
    drawCircle(color = color, radius = 10f, center = center, style = Stroke(width = 3f))
}

private fun DrawScope.drawCadGrid(viewport: CadViewport, palette: CadPalette) {
    val scale = viewport.scale
    val stepMm = when {
        scale > 12f -> 5f
        scale > 4f -> 10f
        scale > 1.5f -> 25f
        else -> 50f
    }
    val minWorldX = viewport.centerWorldX - (viewport.screenCenter.x / scale)
    val maxWorldX = viewport.centerWorldX + ((size.width - viewport.screenCenter.x) / scale)
    val minWorldY = viewport.centerWorldY - ((size.height - viewport.screenCenter.y) / scale)
    val maxWorldY = viewport.centerWorldY + (viewport.screenCenter.y / scale)

    var x = floor(minWorldX / stepMm) * stepMm
    val endX = ceil(maxWorldX / stepMm) * stepMm
    while (x <= endX) {
        val sx = viewport.screenCenter.x + (x - viewport.centerWorldX) * scale
        val isMajor = ((x / (stepMm * 5f)).toInt() * (stepMm * 5f)) == x
        drawLine(
            color = if (isMajor) palette.majorGrid else palette.minorGrid,
            start = Offset(sx, 0f),
            end = Offset(sx, size.height),
            strokeWidth = if (isMajor) 1.5f else 0.8f,
        )
        x += stepMm
    }

    var y = floor(minWorldY / stepMm) * stepMm
    val endY = ceil(maxWorldY / stepMm) * stepMm
    while (y <= endY) {
        val sy = viewport.screenCenter.y - (y - viewport.centerWorldY) * scale
        val isMajor = ((y / (stepMm * 5f)).toInt() * (stepMm * 5f)) == y
        drawLine(
            color = if (isMajor) palette.majorGrid else palette.minorGrid,
            start = Offset(0f, sy),
            end = Offset(size.width, sy),
            strokeWidth = if (isMajor) 1.5f else 0.8f,
        )
        y += stepMm
    }
}

private fun DrawScope.drawBoundingBox(
    job: ParsedVectorJob,
    viewport: CadViewport,
    outlineColor: Color,
) {
    if (job.segments.isEmpty()) return
    val tl = viewport.toScreen(job.boundsMinX, job.boundsMaxY)
    val br = viewport.toScreen(job.boundsMaxX, job.boundsMinY)
    val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
    drawRect(
        color = outlineColor,
        topLeft = tl,
        size = Size(br.x - tl.x, br.y - tl.y),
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
        size = Size(14f + label.length * 14f, 28f),
        cornerRadius = CornerRadius(6f, 6f),
    )
    drawContext.canvas.nativeCanvas.drawText(label, bx + 2f, by, paint)
}

private fun DrawScope.drawAnimatedHead(
    contours: List<ContourLoop>,
    progress: Float,
    viewport: CadViewport,
    headColor: Color,
) {
    val allSegs = contours.flatMap { it.segments }
    if (allSegs.isEmpty()) return
    val targetIdx = ((allSegs.size - 1) * progress).toInt().coerceIn(0, allSegs.lastIndex)
    val seg = allSegs[targetIdx]
    val localFrac = ((allSegs.size - 1) * progress) - targetIdx
    val wx = seg.start.x + (seg.end.x - seg.start.x) * localFrac
    val wy = seg.start.y + (seg.end.y - seg.start.y) * localFrac
    val pt = viewport.toScreen(wx, wy)
    drawCircle(color = headColor.copy(alpha = 0.35f), radius = 22f, center = pt)
    drawCircle(color = headColor, radius = 9f, center = pt)
}
