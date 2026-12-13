package com.eugene.lift.ui.components.exerciseillustration

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

private const val SMOOTH_STEP_COEFF_A = 3f
private const val SMOOTH_STEP_COEFF_B = 2f
private const val ECCENTRIC_PHASE_END = 0.46f
private const val DEPTH_PAUSE_PHASE_END = 0.56f
private const val CONCENTRIC_PHASE_END = 0.86f
private const val CONCENTRIC_FIRST_DRIVE_END = 0.34f
private const val CONCENTRIC_FIRST_HOLD_END = 0.46f
private const val CONCENTRIC_FIRST_ECCENTRIC_END = 0.88f
private const val IK_EPSILON = 0.001f

data class Point2D(
    val x: Float,
    val y: Float
)

fun lerp(start: Float, end: Float, fraction: Float): Float =
    start + (end - start) * fraction

fun smoothStep(t: Float): Float {
    val clamped = t.coerceIn(0f, 1f)
    return clamped * clamped * (SMOOTH_STEP_COEFF_A - SMOOTH_STEP_COEFF_B * clamped)
}

/**
 * Maps a normalized animation cycle fraction [0f..1f] to a biomechanical repetition depth [0f..1f]:
 * controlled eccentric descent, brief depth pause, concentric drive, and top lockout pause.
 */
fun defaultRepTempo(cycleFraction: Float): Float {
    val f = cycleFraction.coerceIn(0f, 1f)
    return when {
        f <= ECCENTRIC_PHASE_END -> smoothStep(f / ECCENTRIC_PHASE_END)
        f <= DEPTH_PAUSE_PHASE_END -> 1f
        f <= CONCENTRIC_PHASE_END -> {
            val concentricDuration = CONCENTRIC_PHASE_END - DEPTH_PAUSE_PHASE_END
            1f - smoothStep((f - DEPTH_PAUSE_PHASE_END) / concentricDuration)
        }
        else -> 0f
    }
}

/**
 * Maps a normalized animation cycle fraction [0f..1f] to a repetition intensity [0f..1f]
 * for exercises starting from rest: concentric drive, peak squeeze hold, controlled return, reset.
 */
fun concentricFirstRepTempo(cycleFraction: Float): Float {
    val f = cycleFraction.coerceIn(0f, 1f)
    return when {
        f <= CONCENTRIC_FIRST_DRIVE_END -> smoothStep(f / CONCENTRIC_FIRST_DRIVE_END)
        f <= CONCENTRIC_FIRST_HOLD_END -> 1f
        f <= CONCENTRIC_FIRST_ECCENTRIC_END -> {
            val eccentricDuration = CONCENTRIC_FIRST_ECCENTRIC_END - CONCENTRIC_FIRST_HOLD_END
            1f - smoothStep((f - CONCENTRIC_FIRST_HOLD_END) / eccentricDuration)
        }
        else -> 0f
    }
}

fun rotateAround(point: Point2D, pivot: Point2D, angleRad: Float): Point2D {
    val cosA = cos(angleRad)
    val sinA = sin(angleRad)
    val dx = point.x - pivot.x
    val dy = point.y - pivot.y
    return Point2D(
        x = pivot.x + dx * cosA - dy * sinA,
        y = pivot.y + dx * sinA + dy * cosA
    )
}

/**
 * Analytical 2-bone inverse kinematics solver using the law of cosines.
 *
 * In screen coordinates (`+x` right, `+y` down), `(ux, uy)` is the unit vector from [root] to
 * [target]:
 * - [bendSign] = `+1f` picks `(uy, -ux)` (90 deg counter-clockwise in screen space: forward knees
 *   on upright standing poses, upward knees on horizontal right leg press, elbow away from chest).
 * - [bendSign] = `-1f` picks `(-uy, ux)` (90 deg clockwise in screen space: natural elbow flexion
 *   in front of torso on overhead/bench press, pull-down, and handlebar grips).
 */
fun solveTwoBoneIk(
    root: Point2D,
    target: Point2D,
    upperLength: Float,
    lowerLength: Float,
    bendSign: Float
): Point2D {
    val dx = target.x - root.x
    val dy = target.y - root.y
    val rawDistance = hypot(dx, dy)
    val minDistance = abs(upperLength - lowerLength) + IK_EPSILON
    val maxDistance = (upperLength + lowerLength) - IK_EPSILON
    val clampedDistance = rawDistance.coerceIn(minDistance, max(minDistance, maxDistance))

    val ux = if (rawDistance > IK_EPSILON) dx / rawDistance else 1f
    val uy = if (rawDistance > IK_EPSILON) dy / rawDistance else 0f
    val nx = uy * bendSign
    val ny = -ux * bendSign

    val a = (upperLength * upperLength - lowerLength * lowerLength + clampedDistance * clampedDistance) /
        (2f * clampedDistance)
    val h = sqrt(max(0f, upperLength * upperLength - a * a))

    return Point2D(
        x = root.x + a * ux + h * nx,
        y = root.y + a * uy + h * ny
    )
}
