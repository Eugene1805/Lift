package com.eugene.lift.ui.components.exerciseillustration

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.hypot

/**
 * Shared minimalist stickman renderer for side and front exercise illustrations.
 *
 * Enforces uniform stroke hierarchy (`THIGH > CALF`, `UPPER_ARM > FOREARM`, compact neck)
 * with knockout limb separation (`athleteSeam`) and theme-reactive active-muscle glows.
 */
internal enum class SideLegMuscleHighlight {
    NONE,
    QUADRICEPS_AND_GLUTE,
    HAMSTRINGS_AND_GLUTE,
    CALVES
}

internal enum class SideArmMuscleHighlight {
    NONE,
    BICEPS,
    TRICEPS,
    UPPER_CHEST_AND_ARM
}

internal enum class FrontUpperBodyMuscleOverlay {
    LATERAL_DELTOIDS,
    UPPER_TRAPS
}

internal const val STICKMAN_KNOCKOUT_MARGIN = 2.6f
internal const val STICKMAN_TORSO_STROKE = 8.4f
internal const val STICKMAN_NECK_STROKE = 4.0f
internal const val STICKMAN_SIDE_HEAD_RADIUS = 6.6f
internal const val STICKMAN_FRONT_HEAD_RADIUS = 6.8f
internal const val STICKMAN_THIGH_STROKE = 8.2f
internal const val STICKMAN_CALF_STROKE = 5.2f
internal const val STICKMAN_UPPER_ARM_STROKE = 5.4f
internal const val STICKMAN_FOREARM_STROKE = 4.4f
internal const val STICKMAN_FOOT_STROKE = 4.2f

private const val KNOCKOUT_MARGIN = STICKMAN_KNOCKOUT_MARGIN
private const val TORSO_STROKE_WIDTH = STICKMAN_TORSO_STROKE
private const val NECK_STROKE_WIDTH = STICKMAN_NECK_STROKE
private const val SIDE_HEAD_RADIUS = STICKMAN_SIDE_HEAD_RADIUS
private const val MAX_SIDE_NECK_DIST = 12.6f
private const val THIGH_STROKE_WIDTH = STICKMAN_THIGH_STROKE
private const val CALF_STROKE_WIDTH = STICKMAN_CALF_STROKE
private const val UPPER_ARM_STROKE_WIDTH = STICKMAN_UPPER_ARM_STROKE
private const val FOREARM_STROKE_WIDTH = STICKMAN_FOREARM_STROKE
private const val FOOT_STROKE_WIDTH = STICKMAN_FOOT_STROKE
private const val FRONT_TORSO_CORNER_STROKE = 5.2f
private const val FRONT_HEAD_RADIUS = STICKMAN_FRONT_HEAD_RADIUS

internal fun DrawScope.drawStickmanGlowLine(
    start: Point2D,
    end: Point2D,
    width: Float,
    color: Color,
    activation: Float
) = drawMuscleGlowLine(start = start, end = end, width = width, color = color, activation = activation)

internal fun DrawScope.drawStickmanGlowDot(
    center: Point2D,
    radius: Float,
    color: Color,
    activation: Float
) {
    val clamped = activation.coerceIn(0f, 1f)
    drawCircle(
        color = color.copy(alpha = 0.24f * (0.45f + 0.55f * clamped)),
        radius = radius + 1.6f,
        center = center.toOffset()
    )
    drawCircle(
        color = color.copy(alpha = 0.72f + 0.28f * clamped),
        radius = radius,
        center = center.toOffset()
    )
}

private fun unitDir(from: Point2D, to: Point2D): Point2D {
    val dx = to.x - from.x
    val dy = to.y - from.y
    val len = hypot(dx, dy).coerceAtLeast(0.001f)
    return Point2D(dx / len, dy / len)
}

private fun sideLimbAnterior(u: Point2D, facingRight: Boolean): Point2D =
    if (facingRight) Point2D(u.y, -u.x) else Point2D(-u.y, u.x)

private fun sideTorsoAnterior(u: Point2D, facingRight: Boolean): Point2D =
    if (facingRight) Point2D(-u.y, u.x) else Point2D(u.y, -u.x)

private fun lerpPoint(a: Point2D, b: Point2D, t: Float, normal: Point2D = Point2D(0f, 0f), offset: Float = 0f): Point2D =
    Point2D(
        x = lerp(a.x, b.x, t) + normal.x * offset,
        y = lerp(a.y, b.y, t) + normal.y * offset
    )

private fun DrawScope.drawMuscleGlowLine(
    start: Point2D,
    end: Point2D,
    width: Float,
    color: Color,
    activation: Float
) {
    val clamped = activation.coerceIn(0f, 1f)
    val glowAlpha = 0.24f * (0.45f + 0.55f * clamped)
    val coreAlpha = 0.78f + 0.22f * clamped
    drawLine(
        color = color.copy(alpha = glowAlpha),
        start = start.toOffset(),
        end = end.toOffset(),
        strokeWidth = width + 2.6f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = color.copy(alpha = coreAlpha),
        start = start.toOffset(),
        end = end.toOffset(),
        strokeWidth = width,
        cap = StrokeCap.Round
    )
}

internal fun DrawScope.drawAnatomicalSideTorsoAndHead(
    hip: Point2D,
    shoulder: Point2D,
    head: Point2D,
    facingRight: Boolean,
    palette: ExerciseVectorPalette,
    lowerBackAccent: Float = 0f
) {
    val neckDist = hypot(head.x - shoulder.x, head.y - shoulder.y)
    val visualHead = if (neckDist > MAX_SIDE_NECK_DIST) {
        val neckU = unitDir(shoulder, head)
        Point2D(shoulder.x + neckU.x * MAX_SIDE_NECK_DIST, shoulder.y + neckU.y * MAX_SIDE_NECK_DIST)
    } else {
        head
    }

    drawLine(
        color = palette.athleteSeam,
        start = hip.toOffset(),
        end = shoulder.toOffset(),
        strokeWidth = TORSO_STROKE_WIDTH + KNOCKOUT_MARGIN,
        cap = StrokeCap.Round
    )
    drawLine(
        color = palette.athleteBody,
        start = hip.toOffset(),
        end = shoulder.toOffset(),
        strokeWidth = TORSO_STROKE_WIDTH,
        cap = StrokeCap.Round
    )
    drawLine(
        color = palette.athleteBody,
        start = shoulder.toOffset(),
        end = visualHead.toOffset(),
        strokeWidth = NECK_STROKE_WIDTH,
        cap = StrokeCap.Round
    )
    drawCircle(
        color = palette.athleteBody,
        radius = SIDE_HEAD_RADIUS,
        center = visualHead.toOffset()
    )

    if (lowerBackAccent > 0f) {
        val spineU = unitDir(hip, shoulder)
        val posterior = Point2D(-sideTorsoAnterior(spineU, facingRight).x, -sideTorsoAnterior(spineU, facingRight).y)
        val start = lerpPoint(hip, shoulder, 0.14f, posterior, 0.8f)
        val end = lerpPoint(hip, shoulder, 0.44f, posterior, 0.8f)
        drawMuscleGlowLine(start, end, width = 4.0f, color = palette.secondaryMuscle, activation = lowerBackAccent)
    }
}

@Suppress("UNUSED_PARAMETER")
internal fun DrawScope.drawAnatomicalSideLeg(
    hip: Point2D,
    knee: Point2D,
    ankle: Point2D,
    heel: Point2D,
    toe: Point2D,
    facingRight: Boolean,
    isFarLeg: Boolean,
    palette: ExerciseVectorPalette,
    withShorts: Boolean = !isFarLeg,
    torsoShoulder: Point2D = Point2D(hip.x, hip.y - 36f),
    muscleHighlight: SideLegMuscleHighlight = SideLegMuscleHighlight.NONE,
    muscleActivation: Float = 0f
) {
    val fill = if (isFarLeg) palette.athleteFarLimb else palette.athleteBody
    if (!isFarLeg) {
        drawLine(
            color = palette.athleteSeam,
            start = hip.toOffset(),
            end = knee.toOffset(),
            strokeWidth = THIGH_STROKE_WIDTH + KNOCKOUT_MARGIN,
            cap = StrokeCap.Round
        )
        drawLine(
            color = palette.athleteSeam,
            start = knee.toOffset(),
            end = ankle.toOffset(),
            strokeWidth = CALF_STROKE_WIDTH + KNOCKOUT_MARGIN,
            cap = StrokeCap.Round
        )
    }
    drawLine(
        color = fill,
        start = hip.toOffset(),
        end = knee.toOffset(),
        strokeWidth = THIGH_STROKE_WIDTH,
        cap = StrokeCap.Round
    )
    drawLine(
        color = fill,
        start = knee.toOffset(),
        end = ankle.toOffset(),
        strokeWidth = CALF_STROKE_WIDTH,
        cap = StrokeCap.Round
    )

    val footMid = Offset((heel.x + toe.x) * 0.5f, (heel.y + toe.y) * 0.5f)
    drawLine(
        color = fill,
        start = ankle.toOffset(),
        end = footMid,
        strokeWidth = FOOT_STROKE_WIDTH,
        cap = StrokeCap.Round
    )
    drawLine(
        color = fill,
        start = heel.toOffset(),
        end = toe.toOffset(),
        strokeWidth = FOOT_STROKE_WIDTH,
        cap = StrokeCap.Round
    )

    if (!isFarLeg && muscleHighlight != SideLegMuscleHighlight.NONE) {
        val dir = if (facingRight) 1f else -1f
        when (muscleHighlight) {
            SideLegMuscleHighlight.NONE -> Unit
            SideLegMuscleHighlight.QUADRICEPS_AND_GLUTE -> {
                val ant = sideLimbAnterior(unitDir(hip, knee), facingRight)
                drawMuscleGlowLine(
                    start = lerpPoint(hip, knee, 0.16f, ant, 0.5f),
                    end = lerpPoint(hip, knee, 0.82f, ant, 0.5f),
                    width = 4.6f,
                    color = palette.primaryMuscle,
                    activation = muscleActivation
                )
                val gluteCenter = Offset(hip.x - dir * 1.8f, hip.y)
                drawCircle(
                    color = palette.secondaryMuscle.copy(alpha = 0.24f * (0.45f + 0.55f * muscleActivation)),
                    radius = 4.6f,
                    center = gluteCenter
                )
                drawCircle(
                    color = palette.secondaryMuscle.copy(alpha = 0.72f + 0.28f * muscleActivation),
                    radius = 3.4f,
                    center = gluteCenter
                )
            }
            SideLegMuscleHighlight.HAMSTRINGS_AND_GLUTE -> {
                val ant = sideLimbAnterior(unitDir(hip, knee), facingRight)
                val post = Point2D(-ant.x, -ant.y)
                drawMuscleGlowLine(
                    start = lerpPoint(hip, knee, 0.16f, post, 0.5f),
                    end = lerpPoint(hip, knee, 0.82f, post, 0.5f),
                    width = 4.6f,
                    color = palette.primaryMuscle,
                    activation = muscleActivation
                )
                val gluteCenter = Offset(hip.x - dir * 1.8f, hip.y)
                drawCircle(
                    color = palette.secondaryMuscle.copy(alpha = 0.24f * (0.45f + 0.55f * muscleActivation)),
                    radius = 4.6f,
                    center = gluteCenter
                )
                drawCircle(
                    color = palette.secondaryMuscle.copy(alpha = 0.72f + 0.28f * muscleActivation),
                    radius = 3.4f,
                    center = gluteCenter
                )
            }
            SideLegMuscleHighlight.CALVES -> {
                val ant = sideLimbAnterior(unitDir(knee, ankle), facingRight)
                val post = Point2D(-ant.x, -ant.y)
                drawMuscleGlowLine(
                    start = lerpPoint(knee, ankle, 0.14f, post, 0.5f),
                    end = lerpPoint(knee, ankle, 0.68f, post, 0.5f),
                    width = 3.4f,
                    color = palette.primaryMuscle,
                    activation = muscleActivation
                )
            }
        }
    }
}

internal fun DrawScope.drawAnatomicalSideArm(
    shoulder: Point2D,
    elbow: Point2D,
    hand: Point2D,
    facingRight: Boolean,
    isFarArm: Boolean,
    palette: ExerciseVectorPalette,
    muscleHighlight: SideArmMuscleHighlight = SideArmMuscleHighlight.NONE,
    muscleActivation: Float = 0f,
    isDeclineChest: Boolean = false
) {
    val fill = if (isFarArm) palette.athleteFarLimb else palette.athleteBody
    if (!isFarArm) {
        drawLine(
            color = palette.athleteSeam,
            start = shoulder.toOffset(),
            end = elbow.toOffset(),
            strokeWidth = UPPER_ARM_STROKE_WIDTH + 2.4f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = palette.athleteSeam,
            start = elbow.toOffset(),
            end = hand.toOffset(),
            strokeWidth = FOREARM_STROKE_WIDTH + 2.4f,
            cap = StrokeCap.Round
        )
    }
    drawLine(
        color = fill,
        start = shoulder.toOffset(),
        end = elbow.toOffset(),
        strokeWidth = UPPER_ARM_STROKE_WIDTH,
        cap = StrokeCap.Round
    )
    drawLine(
        color = fill,
        start = elbow.toOffset(),
        end = hand.toOffset(),
        strokeWidth = FOREARM_STROKE_WIDTH,
        cap = StrokeCap.Round
    )

    if (!isFarArm && muscleHighlight != SideArmMuscleHighlight.NONE) {
        val dir = if (facingRight) 1f else -1f
        val ant = sideLimbAnterior(unitDir(shoulder, elbow), facingRight)
        val post = Point2D(-ant.x, -ant.y)
        when (muscleHighlight) {
            SideArmMuscleHighlight.NONE -> Unit
            SideArmMuscleHighlight.BICEPS -> {
                drawMuscleGlowLine(
                    start = lerpPoint(shoulder, elbow, 0.16f, ant, 0.4f),
                    end = lerpPoint(shoulder, elbow, 0.80f, ant, 0.4f),
                    width = 3.6f,
                    color = palette.primaryMuscle,
                    activation = muscleActivation
                )
            }
            SideArmMuscleHighlight.TRICEPS -> {
                drawMuscleGlowLine(
                    start = lerpPoint(shoulder, elbow, 0.16f, post, 0.4f),
                    end = lerpPoint(shoulder, elbow, 0.80f, post, 0.4f),
                    width = 3.6f,
                    color = palette.primaryMuscle,
                    activation = muscleActivation
                )
            }
            SideArmMuscleHighlight.UPPER_CHEST_AND_ARM -> {
                val chestStart = Point2D(
                    shoulder.x + dir * 2.8f,
                    shoulder.y + if (isDeclineChest) 8f else 2f
                )
                val chestEnd = Point2D(
                    shoulder.x + dir * 4.5f,
                    shoulder.y + if (isDeclineChest) 17f else 11f
                )
                drawMuscleGlowLine(
                    start = chestStart,
                    end = chestEnd,
                    width = 4.0f,
                    color = palette.primaryMuscle,
                    activation = muscleActivation
                )
                drawMuscleGlowLine(
                    start = lerpPoint(shoulder, elbow, 0.22f),
                    end = lerpPoint(shoulder, elbow, 0.72f),
                    width = 3.0f,
                    color = palette.secondaryMuscle,
                    activation = muscleActivation
                )
            }
        }
    }
}

internal fun DrawScope.drawAnatomicalFrontUpperBody(
    centerX: Float,
    headCenter: Point2D,
    leftShoulder: Point2D,
    rightShoulder: Point2D,
    leftElbow: Point2D,
    rightElbow: Point2D,
    leftHand: Point2D,
    rightHand: Point2D,
    pelvisY: Float,
    trapPeakY: Float,
    palette: ExerciseVectorPalette,
    muscleOverlay: FrontUpperBodyMuscleOverlay,
    muscleActivation: Float
) {
    val torsoPath = Path().apply {
        moveTo(leftShoulder.x + 2.5f, leftShoulder.y + 1.5f)
        lineTo(rightShoulder.x - 2.5f, rightShoulder.y + 1.5f)
        lineTo(centerX + 5.8f, pelvisY)
        lineTo(centerX - 5.8f, pelvisY)
        close()
    }
    drawPath(path = torsoPath, color = palette.athleteBody)
    drawPath(
        path = torsoPath,
        color = palette.athleteBody,
        style = Stroke(width = FRONT_TORSO_CORNER_STROKE, join = StrokeJoin.Round)
    )
    drawLine(
        color = palette.athleteBody,
        start = leftShoulder.toOffset(),
        end = rightShoulder.toOffset(),
        strokeWidth = FRONT_TORSO_CORNER_STROKE,
        cap = StrokeCap.Round
    )

    val shoulderMidY = (leftShoulder.y + rightShoulder.y) * 0.5f
    drawLine(
        color = palette.athleteBody,
        start = Offset(centerX, shoulderMidY),
        end = headCenter.toOffset(),
        strokeWidth = NECK_STROKE_WIDTH,
        cap = StrokeCap.Round
    )
    drawCircle(
        color = palette.athleteBody,
        radius = FRONT_HEAD_RADIUS,
        center = headCenter.toOffset()
    )

    listOf(
        Triple(leftShoulder, leftElbow, leftHand),
        Triple(rightShoulder, rightElbow, rightHand)
    ).forEach { (shoulder, elbow, hand) ->
        drawLine(
            color = palette.athleteBody,
            start = shoulder.toOffset(),
            end = elbow.toOffset(),
            strokeWidth = UPPER_ARM_STROKE_WIDTH,
            cap = StrokeCap.Round
        )
        drawLine(
            color = palette.athleteBody,
            start = elbow.toOffset(),
            end = hand.toOffset(),
            strokeWidth = FOREARM_STROKE_WIDTH,
            cap = StrokeCap.Round
        )
    }

    when (muscleOverlay) {
        FrontUpperBodyMuscleOverlay.LATERAL_DELTOIDS -> {
            listOf(leftShoulder to leftElbow, rightShoulder to rightElbow).forEach { (shoulder, elbow) ->
                drawMuscleGlowLine(
                    start = shoulder,
                    end = lerpPoint(shoulder, elbow, 0.44f),
                    width = 4.6f,
                    color = palette.primaryMuscle,
                    activation = muscleActivation
                )
            }
        }
        FrontUpperBodyMuscleOverlay.UPPER_TRAPS -> {
            listOf(leftShoulder to -1f, rightShoulder to 1f).forEach { (shoulder, sign) ->
                drawMuscleGlowLine(
                    start = Point2D(centerX + sign * 2.4f, trapPeakY + 1.5f),
                    end = Point2D(shoulder.x - sign * 1.5f, shoulder.y - 0.5f),
                    width = 4.0f,
                    color = palette.primaryMuscle,
                    activation = muscleActivation
                )
            }
        }
    }
}

@Suppress("UNUSED_PARAMETER")
internal fun DrawScope.drawAnatomicalFrontLegs(
    pelvisCenter: Point2D,
    leftHip: Point2D,
    rightHip: Point2D,
    leftKnee: Point2D,
    rightKnee: Point2D,
    leftAnkle: Point2D,
    rightAnkle: Point2D,
    isSeated: Boolean,
    palette: ExerciseVectorPalette
) {
    listOf(
        Triple(leftHip, leftKnee, leftAnkle),
        Triple(rightHip, rightKnee, rightAnkle)
    ).forEach { (hip, knee, ankle) ->
        if (isSeated) {
            drawLine(
                color = palette.athleteFarLimb,
                start = hip.toOffset(),
                end = knee.toOffset(),
                strokeWidth = THIGH_STROKE_WIDTH,
                cap = StrokeCap.Round
            )
            drawLine(
                color = palette.athleteSeam,
                start = knee.toOffset(),
                end = ankle.toOffset(),
                strokeWidth = CALF_STROKE_WIDTH + 2.4f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = palette.athleteBody,
                start = knee.toOffset(),
                end = ankle.toOffset(),
                strokeWidth = CALF_STROKE_WIDTH,
                cap = StrokeCap.Round
            )
        } else {
            drawLine(
                color = palette.athleteBody,
                start = hip.toOffset(),
                end = knee.toOffset(),
                strokeWidth = THIGH_STROKE_WIDTH,
                cap = StrokeCap.Round
            )
            drawLine(
                color = palette.athleteBody,
                start = knee.toOffset(),
                end = ankle.toOffset(),
                strokeWidth = CALF_STROKE_WIDTH,
                cap = StrokeCap.Round
            )
        }

        drawLine(
            color = palette.athleteBody,
            start = Offset(ankle.x - 4.0f, ankle.y + 1.5f),
            end = Offset(ankle.x + 4.0f, ankle.y + 1.5f),
            strokeWidth = FOOT_STROKE_WIDTH,
            cap = StrokeCap.Round
        )
    }
}
