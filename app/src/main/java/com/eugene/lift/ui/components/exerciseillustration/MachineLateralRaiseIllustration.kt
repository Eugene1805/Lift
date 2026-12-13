package com.eugene.lift.ui.components.exerciseillustration

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import kotlin.math.cos
import kotlin.math.sin

object MachineLateralRaiseGeometry {
    const val CANVAS_WIDTH = 320f
    const val CANVAS_HEIGHT = 180f
    const val CENTER_X = 160f

    internal val THUMB_BOUNDS = ThumbnailBounds(
        minX = 88f,
        maxX = 232f,
        minY = 18f,
        maxY = 162f
    )

    val LEFT_PIVOT = Point2D(130f, 64f)
    val RIGHT_PIVOT = Point2D(190f, 64f)
    val LEFT_SHOULDER = Point2D(146f, 62f)
    val RIGHT_SHOULDER = Point2D(174f, 62f)
    val HEAD_CENTER = Point2D(160f, 47f)
    val PELVIS_CENTER = Point2D(160f, 102f)

    const val UPPER_ARM_LENGTH = 29f
    const val FOREARM_LENGTH = 20f
    const val START_ABDUCTION_DEG = 16f
    const val END_ABDUCTION_DEG = 86f
    const val START_FOREARM_DEG = 6f
    const val END_FOREARM_DEG = 82f
    const val WEIGHT_STACK_TRAVEL = 20f
    const val MOTION_ARC_RADIUS = 28f
}

data class MachineLateralRaisePose(
    val leftPivot: Point2D,
    val rightPivot: Point2D,
    val leftShoulder: Point2D,
    val rightShoulder: Point2D,
    val leftElbow: Point2D,
    val rightElbow: Point2D,
    val leftHand: Point2D,
    val rightHand: Point2D,
    val leftPadCenter: Point2D,
    val rightPadCenter: Point2D,
    val weightStackLift: Float,
    val muscleActivation: Float
)

object MachineLateralRaiseKinematics {

    fun computePose(progress: Float): MachineLateralRaisePose {
        val clamped = progress.coerceIn(0f, 1f)
        val abductionRad = Math.toRadians(
            lerp(
                MachineLateralRaiseGeometry.START_ABDUCTION_DEG,
                MachineLateralRaiseGeometry.END_ABDUCTION_DEG,
                clamped
            ).toDouble()
        ).toFloat()
        val forearmRad = Math.toRadians(
            lerp(
                MachineLateralRaiseGeometry.START_FOREARM_DEG,
                MachineLateralRaiseGeometry.END_FOREARM_DEG,
                clamped
            ).toDouble()
        ).toFloat()

        val upperDx = MachineLateralRaiseGeometry.UPPER_ARM_LENGTH * sin(abductionRad)
        val upperDy = MachineLateralRaiseGeometry.UPPER_ARM_LENGTH * cos(abductionRad)
        val leftElbow = Point2D(
            x = MachineLateralRaiseGeometry.LEFT_SHOULDER.x - upperDx,
            y = MachineLateralRaiseGeometry.LEFT_SHOULDER.y + upperDy
        )
        val rightElbow = Point2D(
            x = MachineLateralRaiseGeometry.RIGHT_SHOULDER.x + upperDx,
            y = MachineLateralRaiseGeometry.RIGHT_SHOULDER.y + upperDy
        )

        val foreDx = MachineLateralRaiseGeometry.FOREARM_LENGTH * sin(forearmRad)
        val foreDy = MachineLateralRaiseGeometry.FOREARM_LENGTH * cos(forearmRad)
        val leftHand = Point2D(leftElbow.x - foreDx, leftElbow.y + foreDy)
        val rightHand = Point2D(rightElbow.x + foreDx, rightElbow.y + foreDy)

        val leftPadCenter = Point2D(
            x = lerp(MachineLateralRaiseGeometry.LEFT_SHOULDER.x, leftElbow.x, 0.72f),
            y = lerp(MachineLateralRaiseGeometry.LEFT_SHOULDER.y, leftElbow.y, 0.72f)
        )
        val rightPadCenter = Point2D(
            x = lerp(MachineLateralRaiseGeometry.RIGHT_SHOULDER.x, rightElbow.x, 0.72f),
            y = lerp(MachineLateralRaiseGeometry.RIGHT_SHOULDER.y, rightElbow.y, 0.72f)
        )

        return MachineLateralRaisePose(
            leftPivot = MachineLateralRaiseGeometry.LEFT_PIVOT,
            rightPivot = MachineLateralRaiseGeometry.RIGHT_PIVOT,
            leftShoulder = MachineLateralRaiseGeometry.LEFT_SHOULDER,
            rightShoulder = MachineLateralRaiseGeometry.RIGHT_SHOULDER,
            leftElbow = leftElbow,
            rightElbow = rightElbow,
            leftHand = leftHand,
            rightHand = rightHand,
            leftPadCenter = leftPadCenter,
            rightPadCenter = rightPadCenter,
            weightStackLift = MachineLateralRaiseGeometry.WEIGHT_STACK_TRAVEL * clamped,
            muscleActivation = smoothStep(clamped)
        )
    }
}

object MachineLateralRaiseIllustration : ExerciseVectorIllustration {
    override val key: String = "machine_lateral_raise"
    override val thumbnailProgress: Float = 0.78f
    override val cycleDurationMs: Int = 3800

    override fun repDepthForCycleFraction(cycleFraction: Float): Float =
        concentricFirstRepTempo(cycleFraction)

    override fun DrawScope.draw(
        progress: Float,
        palette: ExerciseVectorPalette,
        mode: ExerciseVisualMode
    ) {
        drawRect(color = palette.canvasBackground)
        val pose = MachineLateralRaiseKinematics.computePose(progress)
        val transform = computeViewportTransform(
            canvasSize = size,
            fullWidth = MachineLateralRaiseGeometry.CANVAS_WIDTH,
            fullHeight = MachineLateralRaiseGeometry.CANVAS_HEIGHT,
            thumbBounds = MachineLateralRaiseGeometry.THUMB_BOUNDS,
            mode = mode
        )
        withTransform({
            translate(left = transform.translateX, top = transform.translateY)
            scale(scaleX = transform.scale, scaleY = transform.scale, pivot = Offset.Zero)
        }) {
            val floorStart = if (mode == ExerciseVisualMode.THUMBNAIL) 88f else 44f
            val floorEnd = if (mode == ExerciseVisualMode.THUMBNAIL) 232f else 276f
            drawSceneFloor(palette, startX = floorStart, endX = floorEnd, y = 160f)

            drawMachineTowerAndWeightStack(pose.weightStackLift, palette)
            if (mode == ExerciseVisualMode.HERO_ANIMATED) {
                drawDashedMotionArc(
                    pivot = pose.rightPivot,
                    radius = MachineLateralRaiseGeometry.MOTION_ARC_RADIUS,
                    startAngleDeg = 0f,
                    sweepAngleDeg = 76f,
                    palette = palette
                )
                drawDashedMotionArc(
                    pivot = pose.leftPivot,
                    radius = MachineLateralRaiseGeometry.MOTION_ARC_RADIUS,
                    startAngleDeg = 104f,
                    sweepAngleDeg = 76f,
                    palette = palette
                )
            }
            drawSeatAndLegs(palette)
            drawSeatedAthleteTorsoAndHead(pose, palette)
            drawArmsAndDelts(pose, palette)
            drawLeverArmsAndPads(pose, palette)
            drawPivotHub(pose.leftPivot, palette, outerRadius = 4.6f, innerRadius = 2.2f)
            drawPivotHub(pose.rightPivot, palette, outerRadius = 4.6f, innerRadius = 2.2f)
        }
    }
}

private fun DrawScope.drawMachineTowerAndWeightStack(
    weightStackLift: Float,
    palette: ExerciseVectorPalette
) {
    // Base frame feet
    drawLine(palette.machineFrame, Offset(114f, 154f), Offset(206f, 154f), strokeWidth = 5.0f, cap = StrokeCap.Round)
    drawLine(palette.machinePad, Offset(110f, 157.5f), Offset(124f, 157.5f), strokeWidth = 4.0f, cap = StrokeCap.Round)
    drawLine(palette.machinePad, Offset(196f, 157.5f), Offset(210f, 157.5f), strokeWidth = 4.0f, cap = StrokeCap.Round)

    // Rear tower uprights + overhead arch
    drawLine(palette.machineFrame, Offset(126f, 26f), Offset(126f, 154f), strokeWidth = 4.6f, cap = StrokeCap.Round)
    drawLine(palette.machineFrame, Offset(194f, 26f), Offset(194f, 154f), strokeWidth = 4.6f, cap = StrokeCap.Round)
    drawLine(palette.machineFrame, Offset(126f, 26f), Offset(194f, 26f), strokeWidth = 5.0f, cap = StrokeCap.Round)

    // Internal guide rods
    drawLine(palette.machineFrameAccent, Offset(146f, 30f), Offset(146f, 150f), strokeWidth = 2.0f)
    drawLine(palette.machineFrameAccent, Offset(174f, 30f), Offset(174f, 150f), strokeWidth = 2.0f)

    // Moving active plates inside weight stack (rise cleanly with abduction)
    val plateBaseY = 92f - weightStackLift
    for (i in 0..3) {
        val y = plateBaseY + i * 6.5f
        drawRoundRect(
            color = palette.weightPlate,
            topLeft = Offset(138f, y),
            size = Size(44f, 4.8f),
            cornerRadius = CornerRadius(2f, 2f)
        )
    }
    // Static unused lower plates at base
    for (i in 0..2) {
        val y = 132f + i * 6.5f
        drawRoundRect(
            color = palette.machineFrameAccent.copy(alpha = 0.65f),
            topLeft = Offset(138f, y),
            size = Size(44f, 4.8f),
            cornerRadius = CornerRadius(2f, 2f)
        )
    }

    // Backrest pad & seat post
    drawRoundRect(
        color = palette.machinePad,
        topLeft = Offset(148f, 56f),
        size = Size(24f, 46f),
        cornerRadius = CornerRadius(6f, 6f)
    )
    drawLine(palette.machineFrame, Offset(160f, 108f), Offset(160f, 154f), strokeWidth = 4.6f, cap = StrokeCap.Round)
}

private fun DrawScope.drawSeatAndLegs(palette: ExerciseVectorPalette) {
    drawRoundRect(
        color = palette.machinePad,
        topLeft = Offset(140f, 102f),
        size = Size(40f, 8f),
        cornerRadius = CornerRadius(4f, 4f)
    )
    drawAnatomicalFrontLegs(
        pelvisCenter = MachineLateralRaiseGeometry.PELVIS_CENTER,
        leftHip = Point2D(154f, 102f),
        rightHip = Point2D(166f, 102f),
        leftKnee = Point2D(149f, 116f),
        rightKnee = Point2D(171f, 116f),
        leftAnkle = Point2D(148f, 150f),
        rightAnkle = Point2D(172f, 150f),
        isSeated = true,
        palette = palette
    )
}

private fun DrawScope.drawSeatedAthleteTorsoAndHead(
    pose: MachineLateralRaisePose,
    palette: ExerciseVectorPalette
) {
    drawAnatomicalFrontUpperBody(
        centerX = MachineLateralRaiseGeometry.CENTER_X,
        headCenter = MachineLateralRaiseGeometry.HEAD_CENTER,
        leftShoulder = pose.leftShoulder,
        rightShoulder = pose.rightShoulder,
        leftElbow = pose.leftElbow,
        rightElbow = pose.rightElbow,
        leftHand = pose.leftHand,
        rightHand = pose.rightHand,
        pelvisY = 100f,
        trapPeakY = 48f,
        palette = palette,
        muscleOverlay = FrontUpperBodyMuscleOverlay.LATERAL_DELTOIDS,
        muscleActivation = pose.muscleActivation
    )
}

private fun DrawScope.drawArmsAndDelts(
    pose: MachineLateralRaisePose,
    palette: ExerciseVectorPalette
) = Unit

private fun DrawScope.drawLeverArmsAndPads(
    pose: MachineLateralRaisePose,
    palette: ExerciseVectorPalette
) {
    listOf(
        Triple(pose.leftPivot, pose.leftPadCenter, pose.leftHand),
        Triple(pose.rightPivot, pose.rightPadCenter, pose.rightHand)
    ).forEach { (pivot, padCenter, hand) ->
        val leverPath = Path().apply {
            moveTo(pivot.x, pivot.y)
            lineTo(padCenter.x, padCenter.y)
            lineTo(hand.x, hand.y)
        }
        drawPath(
            path = leverPath,
            color = palette.machineFrameAccent,
            style = Stroke(width = 3.4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawCircle(color = palette.machinePad, radius = 5.0f, center = padCenter.toOffset())
        drawCircle(color = palette.machineFrame, radius = 5.0f, center = padCenter.toOffset(), style = Stroke(width = 1.0f))
        drawCircle(color = palette.machinePad, radius = 3.3f, center = hand.toOffset())
    }
}

@Preview(name = "Machine Lateral Raise - Top (Light)", showBackground = true)
@Composable
private fun MachineLateralRaiseTopLightPreview() {
    LiftTheme(appTheme = AppTheme.VIPER, darkTheme = false) {
        val palette = rememberExerciseVectorPalette()
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
        ) {
            with(MachineLateralRaiseIllustration) {
                draw(progress = 1f, palette = palette, mode = ExerciseVisualMode.HERO_ANIMATED)
            }
        }
    }
}

@Preview(name = "Machine Lateral Raise - Bottom (Dark)", showBackground = true)
@Composable
private fun MachineLateralRaiseBottomDarkPreview() {
    LiftTheme(appTheme = AppTheme.MAKO, darkTheme = true) {
        val palette = rememberExerciseVectorPalette()
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
        ) {
            with(MachineLateralRaiseIllustration) {
                draw(progress = 0f, palette = palette, mode = ExerciseVisualMode.HERO_ANIMATED)
            }
        }
    }
}
