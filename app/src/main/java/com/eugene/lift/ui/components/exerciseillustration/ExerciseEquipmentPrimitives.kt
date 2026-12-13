package com.eugene.lift.ui.components.exerciseillustration

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform

internal fun DrawScope.drawVectorExerciseCanvas(
    width: Float = 320f,
    height: Float = 180f,
    thumbBounds: ThumbnailBounds,
    mode: ExerciseVisualMode,
    palette: ExerciseVectorPalette,
    floorY: Float = 158f,
    content: DrawScope.() -> Unit
) {
    drawRect(color = palette.canvasBackground)
    val transform = computeViewportTransform(
        canvasSize = size,
        fullWidth = width,
        fullHeight = height,
        thumbBounds = thumbBounds,
        mode = mode
    )
    withTransform({
        translate(left = transform.translateX, top = transform.translateY)
        scale(scaleX = transform.scale, scaleY = transform.scale, pivot = Offset.Zero)
    }) {
        val floorStart = if (mode == ExerciseVisualMode.THUMBNAIL) thumbBounds.minX else 38f
        val floorEnd = if (mode == ExerciseVisualMode.THUMBNAIL) thumbBounds.maxX else 282f
        drawSceneFloor(palette, startX = floorStart, endX = floorEnd, y = floorY)
        content()
    }
}

internal fun DrawScope.drawFlatOrAngledBench(
    seatStart: Point2D,
    seatEnd: Point2D,
    backStart: Point2D? = null,
    backEnd: Point2D? = null,
    floorY: Float = 158f,
    palette: ExerciseVectorPalette
) {
    val frontLegX = lerp(seatStart.x, seatEnd.x, 0.80f)
    val rearLegX = lerp(seatStart.x, seatEnd.x, 0.22f)
    drawLine(
        color = palette.machineFrame,
        start = Offset(frontLegX, lerp(seatStart.y, seatEnd.y, 0.80f) + 2f),
        end = Offset(frontLegX, floorY - 3f),
        strokeWidth = 3.8f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = palette.machineFrame,
        start = Offset(rearLegX, lerp(seatStart.y, seatEnd.y, 0.22f) + 2f),
        end = Offset(rearLegX, floorY - 3f),
        strokeWidth = 3.8f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = palette.machinePad,
        start = seatStart.toOffset(),
        end = seatEnd.toOffset(),
        strokeWidth = 6.8f,
        cap = StrokeCap.Round
    )
    if (backStart != null && backEnd != null) {
        drawLine(
            color = palette.machinePad,
            start = backStart.toOffset(),
            end = backEnd.toOffset(),
            strokeWidth = 6.8f,
            cap = StrokeCap.Round
        )
    }
}

internal fun DrawScope.drawBarbell(
    barPos: Point2D,
    plateRadius: Float,
    palette: ExerciseVectorPalette,
    showSleeve: Boolean = true
) {
    if (showSleeve) {
        drawLine(
            color = palette.machineFrameAccent,
            start = Offset(barPos.x - 10f, barPos.y),
            end = Offset(barPos.x + 10f, barPos.y),
            strokeWidth = 2.6f,
            cap = StrokeCap.Round
        )
    }
    drawWeightPlate(center = barPos, radius = plateRadius, palette = palette, depthShiftX = -1.6f)
}

internal fun DrawScope.drawVerticalBarbellPlate(
    center: Point2D,
    radius: Float,
    palette: ExerciseVectorPalette
) {
    drawWeightPlate(center = center, radius = radius, palette = palette, depthShiftX = -1.5f)
}

internal fun DrawScope.drawSmithFrame(
    railX: Float,
    topY: Float,
    bottomY: Float,
    palette: ExerciseVectorPalette
) {
    drawLine(
        color = palette.machineFrame,
        start = Offset(railX - 18f, bottomY),
        end = Offset(railX + 18f, bottomY),
        strokeWidth = 4.6f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = palette.machineFrame,
        start = Offset(railX - 14f, topY),
        end = Offset(railX + 14f, topY),
        strokeWidth = 4.6f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = palette.machineFrameAccent,
        start = Offset(railX, topY),
        end = Offset(railX, bottomY),
        strokeWidth = 3.2f,
        cap = StrokeCap.Round
    )
}

internal fun DrawScope.drawCableTower(
    towerX: Float,
    topY: Float,
    bottomY: Float,
    pulleyPos: Point2D,
    stackLift: Float,
    palette: ExerciseVectorPalette,
    stackWidth: Float = 22f
) {
    val towerHalf = stackWidth * 0.5f + 2f
    drawLine(
        color = palette.machineFrame,
        start = Offset(towerX - towerHalf - 4f, bottomY),
        end = Offset(towerX + towerHalf + 4f, bottomY),
        strokeWidth = 4.8f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = palette.machineFrame,
        start = Offset(towerX - towerHalf, topY),
        end = Offset(towerX - towerHalf, bottomY),
        strokeWidth = 3.6f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = palette.machineFrame,
        start = Offset(towerX + towerHalf, topY),
        end = Offset(towerX + towerHalf, bottomY),
        strokeWidth = 3.6f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = palette.machineFrame,
        start = Offset(towerX - towerHalf, topY),
        end = Offset(towerX + towerHalf, topY),
        strokeWidth = 4.2f,
        cap = StrokeCap.Round
    )

    val stackTopY = lerp(topY, bottomY, 0.45f) - stackLift
    for (i in 0..3) {
        drawRoundRect(
            color = palette.weightPlate,
            topLeft = Offset(towerX - stackWidth * 0.5f, stackTopY + i * 5.2f),
            size = Size(stackWidth, 3.8f),
            cornerRadius = CornerRadius(1.5f, 1.5f)
        )
    }
    drawPivotHub(pulleyPos, palette, outerRadius = 4.4f, innerRadius = 2.0f)
}

internal fun DrawScope.drawPullUpBarFrame(
    barY: Float,
    leftX: Float,
    rightX: Float,
    floorY: Float,
    palette: ExerciseVectorPalette
) {
    drawLine(
        color = palette.machineFrame,
        start = Offset(leftX, barY),
        end = Offset(leftX, floorY),
        strokeWidth = 4.2f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = palette.machineFrame,
        start = Offset(rightX, barY),
        end = Offset(rightX, floorY),
        strokeWidth = 4.2f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = palette.machineFrameAccent,
        start = Offset(leftX - 4f, barY),
        end = Offset(rightX + 4f, barY),
        strokeWidth = 4.6f,
        cap = StrokeCap.Round
    )
}

internal fun DrawScope.drawPlyoBox(
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    palette: ExerciseVectorPalette
) {
    drawRoundRect(
        color = palette.machinePad,
        topLeft = Offset(left, top),
        size = Size(width, height),
        cornerRadius = CornerRadius(4f, 4f)
    )
    drawLine(
        color = palette.machineFrameAccent,
        start = Offset(left + 3f, top + 3f),
        end = Offset(left + width - 3f, top + 3f),
        strokeWidth = 2.4f,
        cap = StrokeCap.Round
    )
}

internal fun DrawScope.drawAngledTrackSled(
    trackStart: Point2D,
    trackEnd: Point2D,
    carriageCenter: Point2D,
    plateRadius: Float,
    palette: ExerciseVectorPalette
) {
    drawLine(
        color = palette.machineFrame,
        start = trackStart.toOffset(),
        end = trackEnd.toOffset(),
        strokeWidth = 4.2f,
        cap = StrokeCap.Round
    )
    drawWeightPlate(center = carriageCenter, radius = plateRadius, palette = palette, depthShiftX = -1.5f)
}

internal fun DrawScope.drawMotionLineGuide(
    start: Point2D,
    end: Point2D,
    palette: ExerciseVectorPalette
) {
    drawLine(
        color = palette.motionArc,
        start = start.toOffset(),
        end = end.toOffset(),
        strokeWidth = 1.6f,
        cap = StrokeCap.Round,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f), 0f)
    )
    drawCircle(color = palette.motionArc, radius = 2.0f, center = start.toOffset())
    drawCircle(color = palette.motionArc, radius = 2.0f, center = end.toOffset())
}

internal fun DrawScope.drawSideStickmanBody(
    hip: Point2D,
    shoulder: Point2D,
    head: Point2D,
    knee: Point2D,
    ankle: Point2D,
    heel: Point2D,
    toe: Point2D,
    elbow: Point2D,
    hand: Point2D,
    facingRight: Boolean,
    palette: ExerciseVectorPalette,
    legHighlight: SideLegMuscleHighlight = SideLegMuscleHighlight.NONE,
    armHighlight: SideArmMuscleHighlight = SideArmMuscleHighlight.NONE,
    lowerBackAccent: Float = 0f,
    activation: Float = 0f,
    drawFarLimbs: Boolean = true,
    isDeclineChest: Boolean = false
) {
    if (drawFarLimbs) {
        val farShift = Point2D(3.0f, -2.0f)
        drawAnatomicalSideLeg(
            hip = Point2D(hip.x + farShift.x, hip.y + farShift.y),
            knee = Point2D(knee.x + farShift.x, knee.y + farShift.y),
            ankle = Point2D(ankle.x + farShift.x, ankle.y + farShift.y),
            heel = Point2D(heel.x + farShift.x, heel.y + farShift.y),
            toe = Point2D(toe.x + farShift.x, toe.y + farShift.y),
            facingRight = facingRight,
            isFarLeg = true,
            palette = palette
        )
        drawAnatomicalSideArm(
            shoulder = Point2D(shoulder.x + farShift.x, shoulder.y + farShift.y),
            elbow = Point2D(elbow.x + farShift.x, elbow.y + farShift.y),
            hand = Point2D(hand.x + farShift.x, hand.y + farShift.y),
            facingRight = facingRight,
            isFarArm = true,
            palette = palette
        )
    }
    drawAnatomicalSideTorsoAndHead(
        hip = hip,
        shoulder = shoulder,
        head = head,
        facingRight = facingRight,
        palette = palette,
        lowerBackAccent = lowerBackAccent
    )
    drawAnatomicalSideLeg(
        hip = hip,
        knee = knee,
        ankle = ankle,
        heel = heel,
        toe = toe,
        facingRight = facingRight,
        isFarLeg = false,
        palette = palette,
        withShorts = false,
        torsoShoulder = shoulder,
        muscleHighlight = legHighlight,
        muscleActivation = activation
    )
    drawAnatomicalSideArm(
        shoulder = shoulder,
        elbow = elbow,
        hand = hand,
        facingRight = facingRight,
        isFarArm = false,
        palette = palette,
        muscleHighlight = armHighlight,
        muscleActivation = activation,
        isDeclineChest = isDeclineChest
    )
}
