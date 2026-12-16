package com.eugene.lift.ui.components.mascot

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eugene.lift.R
import com.eugene.lift.domain.model.MascotMood
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@DrawableRes
fun MascotMood.drawableRes(): Int = when (this) {
    MascotMood.STRONG_HAPPY -> R.drawable.mascot_cat_happy
    MascotMood.CELEBRATING_PR -> R.drawable.mascot_cat_celebrating
    MascotMood.MOTIVATING -> R.drawable.mascot_cat_motivating
    MascotMood.STREAK_AT_RISK -> R.drawable.mascot_cat_at_risk
}

@StringRes
fun MascotMood.contentDescriptionRes(): Int = when (this) {
    MascotMood.STRONG_HAPPY -> R.string.cd_mascot_happy
    MascotMood.CELEBRATING_PR -> R.string.cd_mascot_celebrating
    MascotMood.MOTIVATING -> R.string.cd_mascot_motivating
    MascotMood.STREAK_AT_RISK -> R.string.cd_mascot_at_risk
}

@Immutable
private data class MascotMotionState(
    val scaleX: Float,
    val scaleY: Float,
    val rotationZ: Float,
    val translationYDp: Float,
    val ringPulseAlpha: Float
)

@Composable
fun LiftCatMascot(
    mood: MascotMood,
    modifier: Modifier = Modifier,
    size: Dp = 96.dp,
    showBackdrop: Boolean = true,
    interactive: Boolean = true
) {
    val motion = rememberMascotMotion(mood)
    val tapScale = remember { Animatable(1f) }
    val tapTilt = remember { Animatable(0f) }
    val entryScale = remember(mood) {
        Animatable(if (mood == MascotMood.CELEBRATING_PR) 0.68f else 0.92f)
    }
    val scope = rememberCoroutineScope()
    val interactionSource = remember { MutableInteractionSource() }
    val density = LocalDensity.current

    LaunchedEffect(mood) {
        entryScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }

    val containerColors = resolveBackdropColors(mood)
    val clickModifier = if (interactive) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = null
        ) {
            scope.launch {
                launch {
                    tapScale.snapTo(0.86f)
                    tapScale.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    )
                }
                launch {
                    tapTilt.snapTo(if (mood == MascotMood.STREAK_AT_RISK) -9f else 8f)
                    tapTilt.animateTo(
                        targetValue = 0f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    )
                }
            }
        }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .size(size)
            .then(clickModifier),
        contentAlignment = Alignment.Center
    ) {
        if (showBackdrop) {
            // Light-toned inner circular medallion keeps tuxedo black ink crisp in dark mode
            Surface(
                modifier = Modifier.fillMaxSize(),
                shape = CircleShape,
                color = containerColors.background,
                border = BorderStroke(
                    width = 2.dp,
                    color = containerColors.border.copy(alpha = motion.ringPulseAlpha)
                )
            ) {}
        }

        if (mood == MascotMood.CELEBRATING_PR) {
            MascotCelebrationSparkles(
                primaryColor = MaterialTheme.colorScheme.primary,
                tertiaryColor = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.fillMaxSize()
            )
        }

        val translationPx = with(density) { motion.translationYDp.dp.toPx() }
        Image(
            painter = painterResource(id = mood.drawableRes()),
            contentDescription = stringResource(id = mood.contentDescriptionRes()),
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .padding(if (showBackdrop) size * 0.10f else 0.dp)
                .graphicsLayer {
                    val combinedScale = entryScale.value * tapScale.value
                    scaleX = motion.scaleX * combinedScale
                    scaleY = motion.scaleY * combinedScale
                    rotationZ = motion.rotationZ + tapTilt.value
                    translationY = translationPx
                }
        )
    }
}

@Immutable
private data class MascotBackdropColors(
    val background: Color,
    val border: Color
)

@Composable
private fun resolveBackdropColors(mood: MascotMood): MascotBackdropColors {
    val colorScheme = MaterialTheme.colorScheme
    // Light surface medallion guarantees dark fur contrast even when surfaceContainerLow is dark
    val brightMedallion = colorScheme.primaryContainer.copy(alpha = 0.28f)
        .compositeOverLightBase()
    return when (mood) {
        MascotMood.STRONG_HAPPY -> MascotBackdropColors(
            background = brightMedallion,
            border = colorScheme.primary
        )
        MascotMood.CELEBRATING_PR -> MascotBackdropColors(
            background = colorScheme.tertiaryContainer.copy(alpha = 0.36f).compositeOverLightBase(),
            border = colorScheme.tertiary
        )
        MascotMood.MOTIVATING -> MascotBackdropColors(
            background = brightMedallion,
            border = colorScheme.secondary
        )
        MascotMood.STREAK_AT_RISK -> MascotBackdropColors(
            background = colorScheme.errorContainer.copy(alpha = 0.28f).compositeOverLightBase(),
            border = colorScheme.error
        )
    }
}

private fun Color.compositeOverLightBase(): Color {
    val base = Color(0xFFF6F7F9)
    val a = alpha.coerceIn(0f, 1f)
    return Color(
        red = red * a + base.red * (1f - a),
        green = green * a + base.green * (1f - a),
        blue = blue * a + base.blue * (1f - a),
        alpha = 1f
    )
}

@Composable
private fun rememberMascotMotion(mood: MascotMood): MascotMotionState {
    val transition = rememberInfiniteTransition(label = "mascot_motion_${mood.name}")
    return when (mood) {
        MascotMood.STRONG_HAPPY -> {
            val breath by transition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 1700, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "happy_breath"
            )
            val sway by transition.animateFloat(
                initialValue = -2.2f,
                targetValue = 2.2f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "happy_sway"
            )
            MascotMotionState(
                scaleX = 1.015f - (breath * 0.025f),
                scaleY = 0.975f + (breath * 0.055f),
                rotationZ = sway,
                translationYDp = -breath * 3f,
                ringPulseAlpha = 0.55f + (breath * 0.30f)
            )
        }

        MascotMood.CELEBRATING_PR -> {
            val bounce by transition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "pr_bounce"
            )
            val tilt by transition.animateFloat(
                initialValue = -4f,
                targetValue = 4f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 1250, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "pr_tilt"
            )
            MascotMotionState(
                scaleX = 0.98f + (bounce * 0.04f),
                scaleY = 1.02f - (bounce * 0.03f) + (bounce * 0.04f),
                rotationZ = tilt,
                translationYDp = -bounce * 6f,
                ringPulseAlpha = 0.65f + (bounce * 0.35f)
            )
        }

        MascotMood.MOTIVATING -> {
            val bob by transition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "motivating_bob"
            )
            MascotMotionState(
                scaleX = 1f,
                scaleY = 0.985f + (bob * 0.035f),
                rotationZ = -1.5f + (bob * 4f),
                translationYDp = -bob * 4f,
                ringPulseAlpha = 0.45f + (bob * 0.30f)
            )
        }

        MascotMood.STREAK_AT_RISK -> {
            val shiver by transition.animateFloat(
                initialValue = 0f,
                targetValue = 0f,
                animationSpec = infiniteRepeatable(
                    animation = keyframes {
                        durationMillis = 2600
                        0f at 0
                        0f at 1750
                        -5.5f at 1870
                        5.5f at 1990
                        -4.5f at 2110
                        4f at 2230
                        -2f at 2350
                        0f at 2500
                    }
                ),
                label = "at_risk_shiver"
            )
            val pulse by transition.animateFloat(
                initialValue = 0.4f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "at_risk_ring"
            )
            MascotMotionState(
                scaleX = 1f,
                scaleY = 0.99f + (pulse * 0.02f),
                rotationZ = shiver,
                translationYDp = 0f,
                ringPulseAlpha = pulse
            )
        }
    }
}

@Composable
private fun MascotCelebrationSparkles(
    primaryColor: Color,
    tertiaryColor: Color,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "mascot_sparkles")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sparkle_phase"
    )

    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val baseRadius = size.minDimension * 0.44f
        val starAngles = listOf(0.35f, 1.35f, 2.55f, 3.65f, 4.95f, 5.75f)

        starAngles.forEachIndexed { index, angleOffset ->
            val twinkle = ((sin(phase * 2f + index * 1.1f) + 1f) / 2f).coerceIn(0.15f, 1f)
            val angle = angleOffset + phase * 0.18f
            val r = baseRadius * (0.94f + 0.08f * cos(phase + index))
            val pos = Offset(
                x = center.x + r * cos(angle),
                y = center.y + r * sin(angle)
            )
            val starColor = if (index % 2 == 0) tertiaryColor else primaryColor
            if (index % 3 == 0) {
                drawCircle(
                    color = starColor.copy(alpha = twinkle * 0.85f),
                    radius = size.minDimension * 0.026f * (0.6f + 0.5f * twinkle),
                    center = pos
                )
            } else {
                drawFourPointStar(
                    center = pos,
                    outerRadius = size.minDimension * 0.055f * (0.55f + 0.55f * twinkle),
                    color = starColor.copy(alpha = twinkle * 0.92f)
                )
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawFourPointStar(
    center: Offset,
    outerRadius: Float,
    color: Color
) {
    val inner = outerRadius * 0.32f
    val path = Path().apply {
        moveTo(center.x, center.y - outerRadius)
        lineTo(center.x + inner, center.y - inner)
        lineTo(center.x + outerRadius, center.y)
        lineTo(center.x + inner, center.y + inner)
        lineTo(center.x, center.y + outerRadius)
        lineTo(center.x - inner, center.y + inner)
        lineTo(center.x - outerRadius, center.y)
        lineTo(center.x - inner, center.y - inner)
        close()
    }
    drawPath(path = path, color = color)
}
