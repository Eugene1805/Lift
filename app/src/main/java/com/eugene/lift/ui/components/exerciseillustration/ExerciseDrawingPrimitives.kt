package com.eugene.lift.ui.components.exerciseillustration

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

internal data class ThumbnailBounds(
    val minX: Float,
    val maxX: Float,
    val minY: Float,
    val maxY: Float
)

internal data class ViewportTransform(
    val scale: Float,
    val translateX: Float,
    val translateY: Float
)

internal fun computeViewportTransform(
    canvasSize: Size,
    fullWidth: Float,
    fullHeight: Float,
    thumbBounds: ThumbnailBounds,
    mode: ExerciseVisualMode
): ViewportTransform {
    val srcWidth: Float
    val srcHeight: Float
    val srcCenterX: Float
    val srcCenterY: Float
    if (mode == ExerciseVisualMode.THUMBNAIL) {
        srcWidth = thumbBounds.maxX - thumbBounds.minX
        srcHeight = thumbBounds.maxY - thumbBounds.minY
        srcCenterX = (thumbBounds.minX + thumbBounds.maxX) / 2f
        srcCenterY = (thumbBounds.minY + thumbBounds.maxY) / 2f
    } else {
        srcWidth = fullWidth
        srcHeight = fullHeight
        srcCenterX = fullWidth / 2f
        srcCenterY = fullHeight / 2f
    }
    val scale = min(canvasSize.width / srcWidth, canvasSize.height / srcHeight)
    val translateX = canvasSize.width / 2f - srcCenterX * scale
    val translateY = canvasSize.height / 2f - srcCenterY * scale
    return ViewportTransform(scale = scale, translateX = translateX, translateY = translateY)
}

internal fun Point2D.toOffset(): Offset = Offset(x, y)

internal fun unitPerp(from: Point2D, to: Point2D): Point2D {
    val dx = to.x - from.x
    val dy = to.y - from.y
    val len = hypot(dx, dy).coerceAtLeast(0.001f)
    return Point2D(-dy / len, dx / len)
}

internal fun DrawScope.drawSceneFloor(
    palette: ExerciseVectorPalette,
    startX: Float,
    endX: Float,
    y: Float = 158f
) {
    drawLine(
        color = palette.floorLine,
        start = Offset(startX, y),
        end = Offset(endX, y),
        strokeWidth = 1.6f,
        cap = StrokeCap.Round
    )
}

internal fun DrawScope.drawWeightPlate(
    center: Point2D,
    radius: Float,
    palette: ExerciseVectorPalette,
    depthShiftX: Float = -2f
) {
    val c = center.toOffset()
    drawCircle(
        color = palette.machineFrameAccent,
        radius = radius + 0.9f,
        center = Offset(c.x + depthShiftX, c.y)
    )
    drawCircle(color = palette.weightPlate, radius = radius, center = c)
    drawCircle(
        color = palette.weightPlateRim,
        radius = radius * 0.74f,
        center = c,
        style = Stroke(width = 1.5f)
    )
    drawCircle(color = palette.machineFrameAccent, radius = radius * 0.24f, center = c)
    drawCircle(color = palette.machinePad, radius = radius * 0.11f, center = c)
}

internal fun DrawScope.drawPivotHub(
    pivot: Point2D,
    palette: ExerciseVectorPalette,
    outerRadius: Float = 6.0f,
    innerRadius: Float = 3.0f
) {
    val center = pivot.toOffset()
    drawCircle(color = palette.machineFrameAccent, radius = outerRadius, center = center)
    drawCircle(color = palette.pivotAccent, radius = innerRadius, center = center)
}

internal fun DrawScope.drawDashedMotionArc(
    pivot: Point2D,
    radius: Float,
    startAngleDeg: Float,
    sweepAngleDeg: Float,
    palette: ExerciseVectorPalette
) {
    drawArc(
        color = palette.motionArc,
        startAngle = startAngleDeg,
        sweepAngle = sweepAngleDeg,
        useCenter = false,
        topLeft = Offset(pivot.x - radius, pivot.y - radius),
        size = Size(radius * 2f, radius * 2f),
        style = Stroke(
            width = 1.5f,
            cap = StrokeCap.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f), 0f)
        )
    )
    val startRad = Math.toRadians(startAngleDeg.toDouble()).toFloat()
    val endRad = Math.toRadians((startAngleDeg + sweepAngleDeg).toDouble()).toFloat()
    drawCircle(
        color = palette.motionArc,
        radius = 2.0f,
        center = Offset(pivot.x + radius * cos(startRad), pivot.y + radius * sin(startRad))
    )
    drawCircle(
        color = palette.motionArc,
        radius = 2.0f,
        center = Offset(pivot.x + radius * cos(endRad), pivot.y + radius * sin(endRad))
    )
}

internal fun DrawScope.drawDumbbell(
    center: Point2D,
    angleRad: Float,
    palette: ExerciseVectorPalette,
    halfSpan: Float = 7.5f
) {
    val dx = cos(angleRad) * halfSpan
    val dy = sin(angleRad) * halfSpan
    val perpX = -sin(angleRad)
    val perpY = cos(angleRad)
    val p1 = Offset(center.x - dx, center.y - dy)
    val p2 = Offset(center.x + dx, center.y + dy)

    // Handle bar
    drawLine(
        color = palette.machineFrameAccent,
        start = p1,
        end = p2,
        strokeWidth = 2.6f,
        cap = StrokeCap.Round
    )
    // Dual weighted heads
    listOf(p1, p2).forEach { head ->
        val plateStart = Offset(head.x - perpX * 4.2f, head.y - perpY * 4.2f)
        val plateEnd = Offset(head.x + perpX * 4.2f, head.y + perpY * 4.2f)
        drawLine(
            color = palette.weightPlateRim,
            start = plateStart,
            end = plateEnd,
            strokeWidth = 5.4f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = palette.weightPlate,
            start = plateStart,
            end = plateEnd,
            strokeWidth = 3.8f,
            cap = StrokeCap.Round
        )
    }
}
