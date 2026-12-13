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
import com.eugene.lift.domain.model.AppTheme
import com.eugene.lift.ui.theme.LiftTheme
import kotlin.math.atan2
import kotlin.math.hypot

object DeclineChestPressGeometry {
    const val CANVAS_WIDTH = 320f
    const val CANVAS_HEIGHT = 180f

    internal val THUMB_BOUNDS = ThumbnailBounds(
        minX = 74f,
        maxX = 232f,
        minY = 24f,
        maxY = 162f
    )

    val PIVOT = Point2D(126f, 136f)
    const val PRESS_SWEEP_DEG = 28f

    val SHOULDER = Point2D(132f, 64f)
    val HIP = Point2D(138f, 98f)
    val HEAD = Point2D(129f, 48f)

    val KNEE = Point2D(174f, 102f)
    val ANKLE = Point2D(180f, 140f)
    val HEEL = Point2D(177f, 148f)
    val TOE = Point2D(194f, 146f)

    val HANDLE_START = Point2D(142f, 76f)
    val WEIGHT_CENTER_START = Point2D(98f, 114f)
    val WEIGHT_HORN_END_START = Point2D(90f, 108f)

    const val UPPER_ARM_LENGTH = 24f
    const val FOREARM_LENGTH = 24f

    val HANDLE_RADIUS = hypot(HANDLE_START.x - PIVOT.x, HANDLE_START.y - PIVOT.y)
    val HANDLE_START_ANGLE_DEG = Math.toDegrees(
        atan2((HANDLE_START.y - PIVOT.y).toDouble(), (HANDLE_START.x - PIVOT.x).toDouble())
    ).toFloat()
}

data class DeclineChestPressPose(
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

object DeclineChestPressKinematics {

    fun computePose(progress: Float): DeclineChestPressPose {
        val clamped = progress.coerceIn(0f, 1f)
        val deltaRad = Math.toRadians((DeclineChestPressGeometry.PRESS_SWEEP_DEG * clamped).toDouble()).toFloat()
        val pivot = DeclineChestPressGeometry.PIVOT

        val handle = rotateAround(DeclineChestPressGeometry.HANDLE_START, pivot, deltaRad)
        val weightCenter = rotateAround(DeclineChestPressGeometry.WEIGHT_CENTER_START, pivot, deltaRad)
        val weightHornEnd = rotateAround(DeclineChestPressGeometry.WEIGHT_HORN_END_START, pivot, deltaRad)

        val elbow = solveTwoBoneIk(
            root = DeclineChestPressGeometry.SHOULDER,
            target = handle,
            upperLength = DeclineChestPressGeometry.UPPER_ARM_LENGTH,
            lowerLength = DeclineChestPressGeometry.FOREARM_LENGTH,
            bendSign = -1f
        )

        return DeclineChestPressPose(
            pivot = pivot,
            shoulder = DeclineChestPressGeometry.SHOULDER,
            hip = DeclineChestPressGeometry.HIP,
            head = DeclineChestPressGeometry.HEAD,
            knee = DeclineChestPressGeometry.KNEE,
            ankle = DeclineChestPressGeometry.ANKLE,
            heel = DeclineChestPressGeometry.HEEL,
            toe = DeclineChestPressGeometry.TOE,
            handle = handle,
            elbow = elbow,
            weightCenter = weightCenter,
            weightHornEnd = weightHornEnd,
            muscleActivation = smoothStep(clamped)
        )
    }
}

object DeclineChestPressMachineIllustration : ExerciseVectorIllustration {
    override val key: String = "decline_chest_press_machine"
    override val thumbnailProgress: Float = 0.75f
    override val cycleDurationMs: Int = 3800

    override fun repDepthForCycleFraction(cycleFraction: Float): Float =
        concentricFirstRepTempo(cycleFraction)

    override fun DrawScope.draw(
        progress: Float,
        palette: ExerciseVectorPalette,
        mode: ExerciseVisualMode
    ) {
        drawRect(color = palette.canvasBackground)
        val pose = DeclineChestPressKinematics.computePose(progress)
        val transform = computeViewportTransform(
            canvasSize = size,
            fullWidth = DeclineChestPressGeometry.CANVAS_WIDTH,
            fullHeight = DeclineChestPressGeometry.CANVAS_HEIGHT,
            thumbBounds = DeclineChestPressGeometry.THUMB_BOUNDS,
            mode = mode
        )
        withTransform({
            translate(left = transform.translateX, top = transform.translateY)
            scale(scaleX = transform.scale, scaleY = transform.scale, pivot = Offset.Zero)
        }) {
            val floorStart = if (mode == ExerciseVisualMode.THUMBNAIL) 74f else 42f
            val floorEnd = if (mode == ExerciseVisualMode.THUMBNAIL) 232f else 278f
            drawSceneFloor(palette, startX = floorStart, endX = floorEnd, y = 160f)

            drawDeclineMachineFrame(palette)
            if (mode == ExerciseVisualMode.HERO_ANIMATED) {
                drawDashedMotionArc(
                    pivot = DeclineChestPressGeometry.PIVOT,
                    radius = DeclineChestPressGeometry.HANDLE_RADIUS,
                    startAngleDeg = DeclineChestPressGeometry.HANDLE_START_ANGLE_DEG,
                    sweepAngleDeg = DeclineChestPressGeometry.PRESS_SWEEP_DEG,
                    palette = palette
                )
            }
            drawDeclinePressArmAndWeight(pose, palette)
            drawDeclineFarLimbs(pose, palette)
            drawDeclineSeatedAthlete(pose, palette)
            drawLowerChestAndArmMuscles(pose, palette)
            drawDeclineNearArm(pose, palette)
            drawPivotHub(pose.pivot, palette, outerRadius = 5.6f, innerRadius = 2.8f)
        }
    }
}

private fun DrawScope.drawDeclineMachineFrame(palette: ExerciseVectorPalette) {
    drawLine(palette.machineFrame, Offset(82f, 154f), Offset(220f, 154f), strokeWidth = 5.4f, cap = StrokeCap.Round)
    drawLine(palette.machinePad, Offset(78f, 157.5f), Offset(94f, 157.5f), strokeWidth = 4.2f, cap = StrokeCap.Round)
    drawLine(palette.machinePad, Offset(208f, 157.5f), Offset(224f, 157.5f), strokeWidth = 4.2f, cap = StrokeCap.Round)

    // Rear upright supporting seat/backrest
    drawLine(palette.machineFrame, Offset(120f, 54f), Offset(126f, 154f), strokeWidth = 4.8f, cap = StrokeCap.Round)
    drawLine(palette.machineFrameAccent, Offset(142f, 108f), Offset(148f, 154f), strokeWidth = 3.6f, cap = StrokeCap.Round)

    // Near-upright backrest & seat
    drawLine(palette.machinePad, Offset(121f, 60f), Offset(129f, 100f), strokeWidth = 8.4f, cap = StrokeCap.Round)
    drawLine(palette.machinePad, Offset(132f, 104f), Offset(168f, 110f), strokeWidth = 7.6f, cap = StrokeCap.Round)
    drawLine(palette.machineFrameAccent, Offset(176f, 148f), Offset(196f, 148f), strokeWidth = 3.2f, cap = StrokeCap.Round)
}

private fun DrawScope.drawDeclinePressArmAndWeight(
    pose: DeclineChestPressPose,
    palette: ExerciseVectorPalette
) {
    val leverPath = Path().apply {
        moveTo(pose.weightHornEnd.x, pose.weightHornEnd.y)
        lineTo(pose.pivot.x, pose.pivot.y)
        lineTo(pose.handle.x, pose.handle.y)
    }
    drawPath(
        path = leverPath,
        color = palette.machineFrame,
        style = Stroke(width = 4.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawWeightPlate(center = pose.weightCenter, radius = 12.5f, palette = palette, depthShiftX = -1.8f)
    drawLine(
        color = palette.machinePad,
        start = Offset(pose.handle.x - 1f, pose.handle.y - 5f),
        end = Offset(pose.handle.x + 1f, pose.handle.y + 5f),
        strokeWidth = 4.4f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawDeclineFarLimbs(pose: DeclineChestPressPose, palette: ExerciseVectorPalette) {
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

private fun DrawScope.drawDeclineSeatedAthlete(pose: DeclineChestPressPose, palette: ExerciseVectorPalette) {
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

private fun DrawScope.drawLowerChestAndArmMuscles(
    pose: DeclineChestPressPose,
    palette: ExerciseVectorPalette
) = Unit

private fun DrawScope.drawDeclineNearArm(pose: DeclineChestPressPose, palette: ExerciseVectorPalette) {
    drawAnatomicalSideArm(
        shoulder = pose.shoulder,
        elbow = pose.elbow,
        hand = pose.handle,
        facingRight = true,
        isFarArm = false,
        palette = palette,
        muscleHighlight = SideArmMuscleHighlight.UPPER_CHEST_AND_ARM,
        muscleActivation = pose.muscleActivation,
        isDeclineChest = true
    )
}

@Preview(name = "Decline Chest Press - Peak (Dark)", showBackground = true)
@Composable
private fun DeclineChestPressDarkPreview() {
    LiftTheme(appTheme = AppTheme.LION, darkTheme = true) {
        val palette = rememberExerciseVectorPalette()
        Canvas(modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f)) {
            with(DeclineChestPressMachineIllustration) {
                draw(progress = 1f, palette = palette, mode = ExerciseVisualMode.HERO_ANIMATED)
            }
        }
    }
}
