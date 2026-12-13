package com.eugene.lift.ui.components.exerciseillustration

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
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
import com.eugene.lift.domain.model.AppTheme
import com.eugene.lift.ui.theme.LiftTheme
import kotlin.math.atan2
import kotlin.math.hypot

object SeatedCalfRaiseGeometry {
    const val CANVAS_WIDTH = 320f
    const val CANVAS_HEIGHT = 180f

    internal val THUMB_BOUNDS = ThumbnailBounds(
        minX = 82f,
        maxX = 238f,
        minY = 26f,
        maxY = 162f
    )

    val PIVOT = Point2D(104f, 124f)
    val HIP = Point2D(134f, 102f)
    val SHOULDER = Point2D(130f, 64f)
    val HEAD = Point2D(132f, 48f)

    val TOE = Point2D(196f, 144f)
    val ANKLE_BOTTOM = Point2D(182f, 144f)
    val ANKLE_TOP = Point2D(186f, 129f)
    val HEEL_BOTTOM = Point2D(176f, 152f)
    val HEEL_TOP = Point2D(180f, 134f)

    const val FEMUR_LENGTH = 46f
    const val TIBIA_LENGTH = 42f
}

data class SeatedCalfRaisePose(
    val pivot: Point2D,
    val hip: Point2D,
    val shoulder: Point2D,
    val head: Point2D,
    val knee: Point2D,
    val ankle: Point2D,
    val heel: Point2D,
    val toe: Point2D,
    val kneePad: Point2D,
    val weightCenter: Point2D,
    val leverEnd: Point2D,
    val muscleActivation: Float
)

object SeatedCalfRaiseKinematics {

    fun computePose(progress: Float): SeatedCalfRaisePose {
        val clamped = progress.coerceIn(0f, 1f)
        val ankle = Point2D(
            x = lerp(SeatedCalfRaiseGeometry.ANKLE_BOTTOM.x, SeatedCalfRaiseGeometry.ANKLE_TOP.x, clamped),
            y = lerp(SeatedCalfRaiseGeometry.ANKLE_BOTTOM.y, SeatedCalfRaiseGeometry.ANKLE_TOP.y, clamped)
        )
        val heel = Point2D(
            x = lerp(SeatedCalfRaiseGeometry.HEEL_BOTTOM.x, SeatedCalfRaiseGeometry.HEEL_TOP.x, clamped),
            y = lerp(SeatedCalfRaiseGeometry.HEEL_BOTTOM.y, SeatedCalfRaiseGeometry.HEEL_TOP.y, clamped)
        )
        val knee = solveTwoBoneIk(
            root = SeatedCalfRaiseGeometry.HIP,
            target = ankle,
            upperLength = SeatedCalfRaiseGeometry.FEMUR_LENGTH,
            lowerLength = SeatedCalfRaiseGeometry.TIBIA_LENGTH,
            bendSign = 1f
        )

        val pivot = SeatedCalfRaiseGeometry.PIVOT
        val kneePad = Point2D(knee.x - 4f, knee.y - 6f)
        val dx = kneePad.x - pivot.x
        val dy = kneePad.y - pivot.y
        val weightCenter = Point2D(pivot.x + dx * 1.40f, pivot.y + dy * 1.40f)
        val leverEnd = Point2D(pivot.x + dx * 1.52f, pivot.y + dy * 1.52f)

        return SeatedCalfRaisePose(
            pivot = pivot,
            hip = SeatedCalfRaiseGeometry.HIP,
            shoulder = SeatedCalfRaiseGeometry.SHOULDER,
            head = SeatedCalfRaiseGeometry.HEAD,
            knee = knee,
            ankle = ankle,
            heel = heel,
            toe = SeatedCalfRaiseGeometry.TOE,
            kneePad = kneePad,
            weightCenter = weightCenter,
            leverEnd = leverEnd,
            muscleActivation = smoothStep(clamped)
        )
    }
}

object SeatedCalfRaiseIllustration : ExerciseVectorIllustration {
    override val key: String = "seated_calf_raise"
    override val thumbnailProgress: Float = 0.78f
    override val cycleDurationMs: Int = 3600

    override fun repDepthForCycleFraction(cycleFraction: Float): Float =
        concentricFirstRepTempo(cycleFraction)

    override fun DrawScope.draw(
        progress: Float,
        palette: ExerciseVectorPalette,
        mode: ExerciseVisualMode
    ) {
        drawRect(color = palette.canvasBackground)
        val pose = SeatedCalfRaiseKinematics.computePose(progress)
        val transform = computeViewportTransform(
            canvasSize = size,
            fullWidth = SeatedCalfRaiseGeometry.CANVAS_WIDTH,
            fullHeight = SeatedCalfRaiseGeometry.CANVAS_HEIGHT,
            thumbBounds = SeatedCalfRaiseGeometry.THUMB_BOUNDS,
            mode = mode
        )
        withTransform({
            translate(left = transform.translateX, top = transform.translateY)
            scale(scaleX = transform.scale, scaleY = transform.scale, pivot = Offset.Zero)
        }) {
            val floorStart = if (mode == ExerciseVisualMode.THUMBNAIL) 82f else 48f
            val floorEnd = if (mode == ExerciseVisualMode.THUMBNAIL) 238f else 274f
            drawSceneFloor(palette, startX = floorStart, endX = floorEnd, y = 160f)

            drawCalfMachineFrame(palette)
            if (mode == ExerciseVisualMode.HERO_ANIMATED) {
                val startPose = SeatedCalfRaiseKinematics.computePose(0f)
                val endPose = SeatedCalfRaiseKinematics.computePose(1f)
                val radius = hypot(startPose.kneePad.x - pose.pivot.x, startPose.kneePad.y - pose.pivot.y)
                val startAngle = Math.toDegrees(
                    atan2((startPose.kneePad.y - pose.pivot.y).toDouble(), (startPose.kneePad.x - pose.pivot.x).toDouble())
                ).toFloat()
                val endAngle = Math.toDegrees(
                    atan2((endPose.kneePad.y - pose.pivot.y).toDouble(), (endPose.kneePad.x - pose.pivot.x).toDouble())
                ).toFloat()
                drawDashedMotionArc(
                    pivot = pose.pivot,
                    radius = radius,
                    startAngleDeg = startAngle,
                    sweepAngleDeg = endAngle - startAngle,
                    palette = palette
                )
            }
            drawCalfAthlete(pose, palette)
            drawCalfLeverAndPlate(pose, palette)
            drawPivotHub(pose.pivot, palette, outerRadius = 5.4f, innerRadius = 2.6f)
        }
    }
}

private fun DrawScope.drawCalfMachineFrame(palette: ExerciseVectorPalette) {
    drawLine(palette.machineFrame, Offset(88f, 154f), Offset(224f, 154f), strokeWidth = 5.4f, cap = StrokeCap.Round)
    drawLine(palette.machinePad, Offset(84f, 157.5f), Offset(100f, 157.5f), strokeWidth = 4.2f, cap = StrokeCap.Round)
    drawLine(palette.machinePad, Offset(212f, 157.5f), Offset(228f, 157.5f), strokeWidth = 4.2f, cap = StrokeCap.Round)

    // Rear pivot post + seat post
    drawLine(palette.machineFrame, Offset(104f, 124f), Offset(104f, 154f), strokeWidth = 4.8f, cap = StrokeCap.Round)
    drawLine(palette.machineFrame, Offset(134f, 110f), Offset(134f, 154f), strokeWidth = 4.8f, cap = StrokeCap.Round)
    drawRoundRect(
        color = palette.machinePad,
        topLeft = Offset(116f, 106f),
        size = Size(38f, 8f),
        cornerRadius = CornerRadius(4f, 4f)
    )

    // Raised front toe platform block
    drawLine(palette.machineFrameAccent, Offset(196f, 148f), Offset(196f, 154f), strokeWidth = 4.2f)
    drawLine(palette.machineFrame, Offset(186f, 146f), Offset(206f, 146f), strokeWidth = 5.2f, cap = StrokeCap.Round)
    drawLine(palette.machinePad, Offset(186f, 144.2f), Offset(206f, 144.2f), strokeWidth = 2.6f, cap = StrokeCap.Round)
}

private fun DrawScope.drawCalfAthlete(pose: SeatedCalfRaisePose, palette: ExerciseVectorPalette) {
    val shift = Point2D(3.5f, -2f)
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
        torsoShoulder = pose.shoulder,
        muscleHighlight = SideLegMuscleHighlight.CALVES,
        muscleActivation = pose.muscleActivation
    )

    val handleGrip = Point2D(pose.kneePad.x - 4f, pose.kneePad.y - 6f)
    val elbow = solveTwoBoneIk(pose.shoulder, handleGrip, 22f, 20f, bendSign = -1f)
    drawAnatomicalSideArm(
        shoulder = pose.shoulder,
        elbow = elbow,
        hand = handleGrip,
        facingRight = true,
        isFarArm = false,
        palette = palette
    )
}

private fun DrawScope.drawCalfLeverAndPlate(pose: SeatedCalfRaisePose, palette: ExerciseVectorPalette) {
    val leverPath = Path().apply {
        moveTo(pose.pivot.x, pose.pivot.y)
        lineTo(pose.kneePad.x, pose.kneePad.y)
        lineTo(pose.leverEnd.x, pose.leverEnd.y)
    }
    drawPath(
        path = leverPath,
        color = palette.machineFrame,
        style = Stroke(width = 4.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    // Contoured knee pad resting on top of thighs
    drawLine(
        color = palette.machinePad,
        start = Offset(pose.kneePad.x - 9f, pose.kneePad.y),
        end = Offset(pose.kneePad.x + 8f, pose.kneePad.y),
        strokeWidth = 7.4f,
        cap = StrokeCap.Round
    )
    drawWeightPlate(center = pose.weightCenter, radius = 12.0f, palette = palette, depthShiftX = -1.8f)
}

@Preview(name = "Seated Calf Raise - Top (Light)", showBackground = true)
@Composable
private fun SeatedCalfRaiseLightPreview() {
    LiftTheme(appTheme = AppTheme.MAKO, darkTheme = false) {
        val palette = rememberExerciseVectorPalette()
        Canvas(modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f)) {
            with(SeatedCalfRaiseIllustration) {
                draw(progress = 1f, palette = palette, mode = ExerciseVisualMode.HERO_ANIMATED)
            }
        }
    }
}
