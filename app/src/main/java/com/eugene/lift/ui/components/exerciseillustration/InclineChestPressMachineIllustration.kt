package com.eugene.lift.ui.components.exerciseillustration

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.eugene.lift.domain.model.AppTheme
import com.eugene.lift.ui.theme.LiftTheme
import kotlin.math.atan2
import kotlin.math.hypot

object InclineChestPressGeometry {
    const val CANVAS_WIDTH = 320f
    const val CANVAS_HEIGHT = 180f

    internal val THUMB_BOUNDS = ThumbnailBounds(
        minX = 74f,
        maxX = 236f,
        minY = 20f,
        maxY = 162f
    )

    val PIVOT = Point2D(114f, 36f)
    const val PRESS_SWEEP_DEG = -38f

    val SHOULDER = Point2D(130f, 68f)
    val HIP = Point2D(146f, 100f)
    val HEAD = Point2D(121f, 54f)

    val KNEE = Point2D(180f, 106f)
    val ANKLE = Point2D(186f, 142f)
    val HEEL = Point2D(183f, 149f)
    val TOE = Point2D(200f, 147f)

    val HANDLE_START = Point2D(148f, 82f)
    val WEIGHT_CENTER_START = Point2D(168f, 102f)
    val WEIGHT_HORN_END_START = Point2D(176f, 110f)

    const val UPPER_ARM_LENGTH = 23f
    const val FOREARM_LENGTH = 23f

    val HANDLE_RADIUS = hypot(HANDLE_START.x - PIVOT.x, HANDLE_START.y - PIVOT.y)
    val HANDLE_START_ANGLE_DEG = Math.toDegrees(
        atan2((HANDLE_START.y - PIVOT.y).toDouble(), (HANDLE_START.x - PIVOT.x).toDouble())
    ).toFloat()
}

data class InclineChestPressPose(
    val pivot: Point2D,
    val shoulder: Point2D,
    val hip: Point2D,
    val head: Point2D,
    val knee: Point2D,
    val ankle: Point2D,
    val heel: Point2D,
    val toe: Point2D,
    val handle: Point2D,
    val elbow: Point2D,
    val weightCenter: Point2D,
    val weightHornEnd: Point2D,
    val muscleActivation: Float
)

object InclineChestPressKinematics {

    fun computePose(progress: Float): InclineChestPressPose {
        val clamped = progress.coerceIn(0f, 1f)
        val deltaRad = Math.toRadians((InclineChestPressGeometry.PRESS_SWEEP_DEG * clamped).toDouble()).toFloat()
        val pivot = InclineChestPressGeometry.PIVOT

        val handle = rotateAround(InclineChestPressGeometry.HANDLE_START, pivot, deltaRad)
        val weightCenter = rotateAround(InclineChestPressGeometry.WEIGHT_CENTER_START, pivot, deltaRad)
        val weightHornEnd = rotateAround(InclineChestPressGeometry.WEIGHT_HORN_END_START, pivot, deltaRad)

        val elbow = solveTwoBoneIk(
            root = InclineChestPressGeometry.SHOULDER,
            target = handle,
            upperLength = InclineChestPressGeometry.UPPER_ARM_LENGTH,
            lowerLength = InclineChestPressGeometry.FOREARM_LENGTH,
            bendSign = -1f
        )

        return InclineChestPressPose(
            pivot = pivot,
            shoulder = InclineChestPressGeometry.SHOULDER,
            hip = InclineChestPressGeometry.HIP,
            head = InclineChestPressGeometry.HEAD,
            knee = InclineChestPressGeometry.KNEE,
            ankle = InclineChestPressGeometry.ANKLE,
            heel = InclineChestPressGeometry.HEEL,
            toe = InclineChestPressGeometry.TOE,
            handle = handle,
            elbow = elbow,
            weightCenter = weightCenter,
            weightHornEnd = weightHornEnd,
            muscleActivation = smoothStep(clamped)
        )
    }
}

object InclineChestPressMachineIllustration : ExerciseVectorIllustration {
    override val key: String = "incline_chest_press_machine"
    override val thumbnailProgress: Float = 0.72f
    override val cycleDurationMs: Int = 3800

    override fun repDepthForCycleFraction(cycleFraction: Float): Float =
        concentricFirstRepTempo(cycleFraction)

    override fun DrawScope.draw(
        progress: Float,
        palette: ExerciseVectorPalette,
        mode: ExerciseVisualMode
    ) {
        drawRect(color = palette.canvasBackground)
        val pose = InclineChestPressKinematics.computePose(progress)
        val transform = computeViewportTransform(
            canvasSize = size,
            fullWidth = InclineChestPressGeometry.CANVAS_WIDTH,
            fullHeight = InclineChestPressGeometry.CANVAS_HEIGHT,
            thumbBounds = InclineChestPressGeometry.THUMB_BOUNDS,
            mode = mode
        )
        withTransform({
            translate(left = transform.translateX, top = transform.translateY)
            scale(scaleX = transform.scale, scaleY = transform.scale, pivot = Offset.Zero)
        }) {
            val floorStart = if (mode == ExerciseVisualMode.THUMBNAIL) 74f else 42f
            val floorEnd = if (mode == ExerciseVisualMode.THUMBNAIL) 236f else 278f
            drawSceneFloor(palette, startX = floorStart, endX = floorEnd, y = 160f)

            drawMachineFrameAndBench(palette)
            if (mode == ExerciseVisualMode.HERO_ANIMATED) {
                drawDashedMotionArc(
                    pivot = InclineChestPressGeometry.PIVOT,
                    radius = InclineChestPressGeometry.HANDLE_RADIUS,
                    startAngleDeg = InclineChestPressGeometry.HANDLE_START_ANGLE_DEG,
                    sweepAngleDeg = InclineChestPressGeometry.PRESS_SWEEP_DEG,
                    palette = palette
                )
            }
            drawFarLimbs(pose, palette)
            drawSeatedAthlete(pose, palette)
            drawUpperChestAndArmMuscles(pose, palette)
            drawPressArmAndPlate(pose, palette)
            drawNearArm(pose, palette)
            drawPivotHub(pose.pivot, palette, outerRadius = 6.0f, innerRadius = 3.0f)
        }
    }
}

private fun DrawScope.drawMachineFrameAndBench(palette: ExerciseVectorPalette) {
    // Base horizontal rail + rubber feet
    drawLine(palette.machineFrame, Offset(82f, 154f), Offset(224f, 154f), strokeWidth = 5.4f, cap = StrokeCap.Round)
    drawLine(palette.machinePad, Offset(78f, 157.5f), Offset(94f, 157.5f), strokeWidth = 4.2f, cap = StrokeCap.Round)
    drawLine(palette.machinePad, Offset(212f, 157.5f), Offset(228f, 157.5f), strokeWidth = 4.2f, cap = StrokeCap.Round)

    // Rear overhead pivot tower + rear angled brace
    drawLine(palette.machineFrame, Offset(114f, 34f), Offset(114f, 154f), strokeWidth = 5.2f, cap = StrokeCap.Round)
    drawLine(palette.machineFrameAccent, Offset(92f, 154f), Offset(114f, 68f), strokeWidth = 3.6f, cap = StrokeCap.Round)

    // Bench support post + reclined ~35° backrest & angled seat
    drawLine(palette.machineFrameAccent, Offset(146f, 108f), Offset(152f, 154f), strokeWidth = 3.6f, cap = StrokeCap.Round)
    drawLine(palette.machineFrameAccent, Offset(122f, 70f), Offset(114f, 96f), strokeWidth = 3.2f, cap = StrokeCap.Round)
    drawLine(palette.machinePad, Offset(120f, 66f), Offset(138f, 102f), strokeWidth = 8.4f, cap = StrokeCap.Round)
    drawLine(palette.machinePad, Offset(140f, 106f), Offset(172f, 114f), strokeWidth = 7.6f, cap = StrokeCap.Round)

    // Front footrest bar
    drawLine(palette.machineFrameAccent, Offset(182f, 150f), Offset(202f, 150f), strokeWidth = 3.4f, cap = StrokeCap.Round)
}

private fun DrawScope.drawFarLimbs(pose: InclineChestPressPose, palette: ExerciseVectorPalette) {
    val shift = Point2D(3.5f, -2.5f)
    drawAnatomicalSideLeg(
        hip = Point2D(pose.hip.x + shift.x, pose.hip.y + shift.y),
        knee = Point2D(pose.knee.x + shift.x, pose.knee.y + shift.y),
        ankle = Point2D(pose.ankle.x + shift.x, pose.ankle.y + shift.y),
        heel = Point2D(pose.heel.x + shift.x, pose.heel.y + shift.y),
        toe = Point2D(pose.toe.x + shift.x, pose.toe.y + shift.y),
        facingRight = true,
        isFarLeg = true,
        palette = palette
    )
    drawAnatomicalSideArm(
        shoulder = Point2D(pose.shoulder.x + 2.5f, pose.shoulder.y - 2.5f),
        elbow = Point2D(pose.elbow.x + 2.5f, pose.elbow.y - 2.5f),
        hand = Point2D(pose.handle.x + 2.5f, pose.handle.y - 2.5f),
        facingRight = true,
        isFarArm = true,
        palette = palette
    )
}

private fun DrawScope.drawSeatedAthlete(pose: InclineChestPressPose, palette: ExerciseVectorPalette) {
    drawAnatomicalSideTorsoAndHead(
        hip = pose.hip,
        shoulder = pose.shoulder,
        head = pose.head,
        facingRight = true,
        palette = palette
    )
    drawAnatomicalSideLeg(
        hip = pose.hip,
        knee = pose.knee,
        ankle = pose.ankle,
        heel = pose.heel,
        toe = pose.toe,
        facingRight = true,
        isFarLeg = false,
        palette = palette,
        withShorts = true,
        torsoShoulder = pose.shoulder
    )
}

private fun DrawScope.drawUpperChestAndArmMuscles(
    pose: InclineChestPressPose,
    palette: ExerciseVectorPalette
) = Unit

private fun DrawScope.drawPressArmAndPlate(pose: InclineChestPressPose, palette: ExerciseVectorPalette) {
    val armPath = Path().apply {
        moveTo(pose.pivot.x, pose.pivot.y)
        lineTo(pose.handle.x, pose.handle.y)
        lineTo(pose.weightHornEnd.x, pose.weightHornEnd.y)
    }
    drawPath(
        path = armPath,
        color = palette.machineFrame,
        style = Stroke(width = 4.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawWeightPlate(center = pose.weightCenter, radius = 12.5f, palette = palette, depthShiftX = -1.8f)

    drawLine(
        color = palette.machinePad,
        start = Offset(pose.handle.x - 2f, pose.handle.y - 5f),
        end = Offset(pose.handle.x + 2f, pose.handle.y + 5f),
        strokeWidth = 4.4f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawNearArm(pose: InclineChestPressPose, palette: ExerciseVectorPalette) {
    drawAnatomicalSideArm(
        shoulder = pose.shoulder,
        elbow = pose.elbow,
        hand = pose.handle,
        facingRight = true,
        isFarArm = false,
        palette = palette,
        muscleHighlight = SideArmMuscleHighlight.UPPER_CHEST_AND_ARM,
        muscleActivation = pose.muscleActivation,
        isDeclineChest = false
    )
}

@Preview(name = "Incline Chest Press - Top (Light)", showBackground = true)
@Composable
private fun InclineChestPressLightPreview() {
    LiftTheme(appTheme = AppTheme.LION, darkTheme = false) {
        val palette = rememberExerciseVectorPalette()
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
        ) {
            with(InclineChestPressMachineIllustration) {
                draw(progress = 1f, palette = palette, mode = ExerciseVisualMode.HERO_ANIMATED)
            }
        }
    }
}

@Preview(name = "Incline Chest Press - Stretch (Dark)", showBackground = true)
@Composable
private fun InclineChestPressDarkPreview() {
    LiftTheme(appTheme = AppTheme.JELLYFISH, darkTheme = true) {
        val palette = rememberExerciseVectorPalette()
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
        ) {
            with(InclineChestPressMachineIllustration) {
                draw(progress = 0f, palette = palette, mode = ExerciseVisualMode.HERO_ANIMATED)
            }
        }
    }
}
