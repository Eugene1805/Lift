package com.eugene.lift.ui.components.exerciseillustration

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.tooling.preview.Preview
import com.eugene.lift.domain.model.AppTheme
import com.eugene.lift.ui.theme.LiftTheme

object ShrugsGeometry {
    const val CANVAS_WIDTH = 320f
    const val CANVAS_HEIGHT = 180f
    const val CENTER_X = 160f

    internal val THUMB_BOUNDS = ThumbnailBounds(
        minX = 96f,
        maxX = 224f,
        minY = 18f,
        maxY = 162f
    )

    val HEAD_CENTER = Point2D(160f, 42f)
    val PELVIS_CENTER = Point2D(160f, 96f)
    const val SHOULDER_BASE_Y = 62f
    const val SHRUG_LIFT_TRAVEL = 9.5f
}

data class ShrugsPose(
    val leftShoulder: Point2D,
    val rightShoulder: Point2D,
    val leftElbow: Point2D,
    val rightElbow: Point2D,
    val leftHand: Point2D,
    val rightHand: Point2D,
    val shrugLift: Float,
    val muscleActivation: Float
)

object ShrugsKinematics {

    fun computePose(progress: Float): ShrugsPose {
        val clamped = progress.coerceIn(0f, 1f)
        val lift = ShrugsGeometry.SHRUG_LIFT_TRAVEL * clamped
        val shoulderY = ShrugsGeometry.SHOULDER_BASE_Y - lift

        return ShrugsPose(
            leftShoulder = Point2D(146f, shoulderY),
            rightShoulder = Point2D(174f, shoulderY),
            leftElbow = Point2D(143f, shoulderY + 23f),
            rightElbow = Point2D(177f, shoulderY + 23f),
            leftHand = Point2D(141f, shoulderY + 46f),
            rightHand = Point2D(179f, shoulderY + 46f),
            shrugLift = lift,
            muscleActivation = smoothStep(clamped)
        )
    }
}

object ShrugsIllustration : ExerciseVectorIllustration {
    override val key: String = "shrugs"
    override val thumbnailProgress: Float = 0.78f
    override val cycleDurationMs: Int = 3400

    override fun repDepthForCycleFraction(cycleFraction: Float): Float =
        concentricFirstRepTempo(cycleFraction)

    override fun DrawScope.draw(
        progress: Float,
        palette: ExerciseVectorPalette,
        mode: ExerciseVisualMode
    ) {
        drawRect(color = palette.canvasBackground)
        val pose = ShrugsKinematics.computePose(progress)
        val transform = computeViewportTransform(
            canvasSize = size,
            fullWidth = ShrugsGeometry.CANVAS_WIDTH,
            fullHeight = ShrugsGeometry.CANVAS_HEIGHT,
            thumbBounds = ShrugsGeometry.THUMB_BOUNDS,
            mode = mode
        )
        withTransform({
            translate(left = transform.translateX, top = transform.translateY)
            scale(scaleX = transform.scale, scaleY = transform.scale, pivot = Offset.Zero)
        }) {
            val floorStart = if (mode == ExerciseVisualMode.THUMBNAIL) 96f else 56f
            val floorEnd = if (mode == ExerciseVisualMode.THUMBNAIL) 224f else 264f
            drawSceneFloor(palette, startX = floorStart, endX = floorEnd, y = 160f)

            if (mode == ExerciseVisualMode.HERO_ANIMATED) {
                drawShrugElevationGuides(palette)
            }

            drawAnatomicalFrontLegs(
                pelvisCenter = ShrugsGeometry.PELVIS_CENTER,
                leftHip = Point2D(154f, 96f),
                rightHip = Point2D(166f, 96f),
                leftKnee = Point2D(152f, 125f),
                rightKnee = Point2D(168f, 125f),
                leftAnkle = Point2D(151f, 152f),
                rightAnkle = Point2D(169f, 152f),
                isSeated = false,
                palette = palette
            )
            drawAnatomicalFrontUpperBody(
                centerX = ShrugsGeometry.CENTER_X,
                headCenter = ShrugsGeometry.HEAD_CENTER,
                leftShoulder = pose.leftShoulder,
                rightShoulder = pose.rightShoulder,
                leftElbow = pose.leftElbow,
                rightElbow = pose.rightElbow,
                leftHand = pose.leftHand,
                rightHand = pose.rightHand,
                pelvisY = 96f,
                trapPeakY = 56f - pose.shrugLift * 0.85f,
                palette = palette,
                muscleOverlay = FrontUpperBodyMuscleOverlay.UPPER_TRAPS,
                muscleActivation = pose.muscleActivation
            )
            drawDumbbell(center = pose.leftHand, angleRad = 0.1f, palette = palette, halfSpan = 6.8f)
            drawDumbbell(center = pose.rightHand, angleRad = 0.1f, palette = palette, halfSpan = 6.8f)
        }
    }
}

private fun DrawScope.drawShrugElevationGuides(palette: ExerciseVectorPalette) {
    val dash = PathEffect.dashPathEffect(floatArrayOf(3f, 3f), 0f)
    val topY = ShrugsGeometry.SHOULDER_BASE_Y - ShrugsGeometry.SHRUG_LIFT_TRAVEL - 4f
    val bottomY = ShrugsGeometry.SHOULDER_BASE_Y - 2f
    listOf(134f, 186f).forEach { x ->
        drawLine(
            color = palette.motionArc,
            start = Offset(x, bottomY),
            end = Offset(x, topY),
            strokeWidth = 1.5f,
            cap = StrokeCap.Round,
            pathEffect = dash
        )
        drawCircle(color = palette.motionArc, radius = 1.9f, center = Offset(x, bottomY))
        drawCircle(color = palette.motionArc, radius = 1.9f, center = Offset(x, topY))
    }
}

@Preview(name = "Shrugs - Top (Light)", showBackground = true)
@Composable
private fun ShrugsLightPreview() {
    LiftTheme(appTheme = AppTheme.VIPER, darkTheme = false) {
        val palette = rememberExerciseVectorPalette()
        Canvas(modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f)) {
            with(ShrugsIllustration) {
                draw(progress = 1f, palette = palette, mode = ExerciseVisualMode.HERO_ANIMATED)
            }
        }
    }
}
