package com.eugene.lift.ui.components.exerciseillustration

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.tooling.preview.Preview
import com.eugene.lift.domain.model.AppTheme
import com.eugene.lift.ui.theme.LiftTheme
import kotlin.math.cos
import kotlin.math.sin

object ConcentrationCurlGeometry {
    const val CANVAS_WIDTH = 320f
    const val CANVAS_HEIGHT = 180f

    internal val THUMB_BOUNDS = ThumbnailBounds(
        minX = 96f,
        maxX = 224f,
        minY = 30f,
        maxY = 160f
    )

    val HIP = Point2D(132f, 106f)
    val SHOULDER = Point2D(154f, 68f)
    val HEAD = Point2D(163f, 53f)
    val ELBOW = Point2D(164f, 102f)

    val KNEE = Point2D(176f, 114f)
    val ANKLE = Point2D(176f, 150f)
    val HEEL = Point2D(173f, 157f)
    val TOE = Point2D(192f, 157f)

    const val FOREARM_LENGTH = 27f
    const val START_ANGLE_DEG = 82f
    const val END_ANGLE_DEG = -46f
}

data class ConcentrationCurlPose(
    val hip: Point2D,
    val shoulder: Point2D,
    val head: Point2D,
    val elbow: Point2D,
    val hand: Point2D,
    val knee: Point2D,
    val ankle: Point2D,
    val heel: Point2D,
    val toe: Point2D,
    val muscleActivation: Float
)

object ConcentrationCurlKinematics {

    fun computePose(progress: Float): ConcentrationCurlPose {
        val clamped = progress.coerceIn(0f, 1f)
        val angleDeg = lerp(
            ConcentrationCurlGeometry.START_ANGLE_DEG,
            ConcentrationCurlGeometry.END_ANGLE_DEG,
            clamped
        )
        val angleRad = Math.toRadians(angleDeg.toDouble()).toFloat()
        val elbow = ConcentrationCurlGeometry.ELBOW
        val hand = Point2D(
            x = elbow.x + ConcentrationCurlGeometry.FOREARM_LENGTH * cos(angleRad),
            y = elbow.y + ConcentrationCurlGeometry.FOREARM_LENGTH * sin(angleRad)
        )

        return ConcentrationCurlPose(
            hip = ConcentrationCurlGeometry.HIP,
            shoulder = ConcentrationCurlGeometry.SHOULDER,
            head = ConcentrationCurlGeometry.HEAD,
            elbow = elbow,
            hand = hand,
            knee = ConcentrationCurlGeometry.KNEE,
            ankle = ConcentrationCurlGeometry.ANKLE,
            heel = ConcentrationCurlGeometry.HEEL,
            toe = ConcentrationCurlGeometry.TOE,
            muscleActivation = smoothStep(clamped)
        )
    }
}

object ConcentrationCurlIllustration : ExerciseVectorIllustration {
    override val key: String = "concentration_curl"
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
        val pose = ConcentrationCurlKinematics.computePose(progress)
        val transform = computeViewportTransform(
            canvasSize = size,
            fullWidth = ConcentrationCurlGeometry.CANVAS_WIDTH,
            fullHeight = ConcentrationCurlGeometry.CANVAS_HEIGHT,
            thumbBounds = ConcentrationCurlGeometry.THUMB_BOUNDS,
            mode = mode
        )
        withTransform({
            translate(left = transform.translateX, top = transform.translateY)
            scale(scaleX = transform.scale, scaleY = transform.scale, pivot = Offset.Zero)
        }) {
            val floorStart = if (mode == ExerciseVisualMode.THUMBNAIL) 96f else 56f
            val floorEnd = if (mode == ExerciseVisualMode.THUMBNAIL) 224f else 264f
            drawSceneFloor(palette, startX = floorStart, endX = floorEnd, y = 160f)

            drawWeightBench(palette)
            if (mode == ExerciseVisualMode.HERO_ANIMATED) {
                drawDashedMotionArc(
                    pivot = pose.elbow,
                    radius = ConcentrationCurlGeometry.FOREARM_LENGTH,
                    startAngleDeg = ConcentrationCurlGeometry.START_ANGLE_DEG,
                    sweepAngleDeg = ConcentrationCurlGeometry.END_ANGLE_DEG -
                        ConcentrationCurlGeometry.START_ANGLE_DEG,
                    palette = palette
                )
            }

            // Far resting leg & supporting arm
            val farKnee = Point2D(pose.knee.x + 12f, pose.knee.y - 2f)
            val farAnkle = Point2D(pose.ankle.x + 14f, pose.ankle.y)
            drawAnatomicalSideLeg(
                hip = pose.hip,
                knee = farKnee,
                ankle = farAnkle,
                heel = Point2D(farAnkle.x - 3f, 157f),
                toe = Point2D(farAnkle.x + 15f, 157f),
                facingRight = true,
                isFarLeg = true,
                palette = palette
            )
            val farShoulder = Point2D(pose.shoulder.x + 4f, pose.shoulder.y - 1f)
            val farHand = Point2D(farKnee.x - 2f, farKnee.y - 2f)
            drawAnatomicalSideArm(
                shoulder = farShoulder,
                elbow = Point2D(lerp(farShoulder.x, farHand.x, 0.5f) - 2f, lerp(farShoulder.y, farHand.y, 0.5f)),
                hand = farHand,
                facingRight = true,
                isFarArm = true,
                palette = palette
            )

            // Torso & head leaning forward
            drawAnatomicalSideTorsoAndHead(
                hip = pose.hip,
                shoulder = pose.shoulder,
                head = pose.head,
                facingRight = true,
                palette = palette
            )

            // Near braced leg + shorts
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

            // Braced working arm + dumbbell + sculpted biceps highlight
            drawAnatomicalSideArm(
                shoulder = pose.shoulder,
                elbow = pose.elbow,
                hand = pose.hand,
                facingRight = true,
                isFarArm = false,
                palette = palette,
                muscleHighlight = SideArmMuscleHighlight.BICEPS,
                muscleActivation = pose.muscleActivation
            )
            drawDumbbell(center = pose.hand, angleRad = 0.1f, palette = palette, halfSpan = 7.5f)
        }
    }
}

private fun DrawScope.drawWeightBench(palette: ExerciseVectorPalette) {
    drawLine(palette.machineFrame, Offset(102f, 154f), Offset(164f, 154f), strokeWidth = 4.8f, cap = StrokeCap.Round)
    drawLine(palette.machineFrame, Offset(116f, 118f), Offset(112f, 154f), strokeWidth = 4.4f, cap = StrokeCap.Round)
    drawLine(palette.machineFrame, Offset(150f, 118f), Offset(154f, 154f), strokeWidth = 4.4f, cap = StrokeCap.Round)
    drawRoundRect(
        color = palette.machinePad,
        topLeft = Offset(104f, 110f),
        size = Size(58f, 9f),
        cornerRadius = CornerRadius(4f, 4f)
    )
}

@Preview(name = "Concentration Curl - Peak (Dark)", showBackground = true)
@Composable
private fun ConcentrationCurlDarkPreview() {
    LiftTheme(appTheme = AppTheme.FOX, darkTheme = true) {
        val palette = rememberExerciseVectorPalette()
        Canvas(modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f)) {
            with(ConcentrationCurlIllustration) {
                draw(progress = 1f, palette = palette, mode = ExerciseVisualMode.HERO_ANIMATED)
            }
        }
    }
}
