package com.eugene.lift.ui.components.tour

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eugene.lift.R

enum class AppTourStep(
    @get:StringRes val titleRes: Int,
    @get:StringRes val descriptionRes: Int
) {
    WORKOUT_ACTIONS(
        titleRes = R.string.tour_step_workout_actions_title,
        descriptionRes = R.string.tour_step_workout_actions_desc
    ),
    NAV_WORKOUT(
        titleRes = R.string.tour_step_nav_workout_title,
        descriptionRes = R.string.tour_step_nav_workout_desc
    ),
    NAV_HISTORY(
        titleRes = R.string.tour_step_nav_history_title,
        descriptionRes = R.string.tour_step_nav_history_desc
    ),
    NAV_EXERCISES(
        titleRes = R.string.tour_step_nav_exercises_title,
        descriptionRes = R.string.tour_step_nav_exercises_desc
    )
}

@Stable
class AppTourState(
    val steps: List<AppTourStep> = AppTourStep.entries
) {
    var isActive by mutableStateOf(false)
        private set

    var currentStepIndex by mutableIntStateOf(0)
        private set

    private val targetBounds = mutableStateMapOf<AppTourStep, Rect>()

    val currentStep: AppTourStep?
        get() = if (isActive) steps.getOrNull(currentStepIndex) else null

    val currentTargetRect: Rect?
        get() = currentStep?.let { targetBounds[it] }

    fun registerTarget(step: AppTourStep, rect: Rect) {
        if (!rect.isEmpty) {
            targetBounds[step] = rect
        }
    }

    fun startTour() {
        currentStepIndex = 0
        isActive = true
    }

    fun nextStep() {
        if (!isActive) return
        if (currentStepIndex < steps.lastIndex) {
            currentStepIndex++
        } else {
            dismiss()
        }
    }

    fun previousStep() {
        if (!isActive) return
        if (currentStepIndex > 0) {
            currentStepIndex--
        }
    }

    fun dismiss() {
        isActive = false
        currentStepIndex = 0
    }
}

@Composable
fun rememberAppTourState(): AppTourState = remember { AppTourState() }

val LocalAppTourState = compositionLocalOf<AppTourState?> { null }

fun Modifier.tourTarget(step: AppTourStep): Modifier = composed {
    val tourState = LocalAppTourState.current
    if (tourState == null) {
        this
    } else {
        this.onGloballyPositioned { coordinates ->
            tourState.registerTarget(step, coordinates.boundsInRoot())
        }
    }
}

@Composable
fun AppTourOverlay(
    tourState: AppTourState,
    onFinishOrSkip: () -> Unit
) {
    val activeStep = tourState.currentStep

    AnimatedVisibility(
        visible = tourState.isActive && activeStep != null,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        val step = activeStep ?: return@AnimatedVisibility
        val targetRect = tourState.currentTargetRect
        val primaryColor = MaterialTheme.colorScheme.primary
        val density = LocalDensity.current
        val padPx = with(density) { 8.dp.toPx() }
        val ringStrokePx = with(density) { 2.5.dp.toPx() }
        val cornerPx = with(density) { 14.dp.toPx() }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) { detectTapGestures { } }
        ) {
            val containerHeightPx = with(density) { maxHeight.toPx() }
            val targetInUpperHalf = targetRect != null && targetRect.center.y < containerHeightPx * 0.5f

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
            ) {
                drawRect(color = Color.Black.copy(alpha = 0.72f))

                targetRect?.let { rect ->
                    val left = (rect.left - padPx).coerceAtLeast(0f)
                    val top = (rect.top - padPx).coerceAtLeast(0f)
                    val right = (rect.right + padPx).coerceAtMost(size.width)
                    val bottom = (rect.bottom + padPx).coerceAtMost(size.height)
                    val highlightSize = Size(
                        width = (right - left).coerceAtLeast(0f),
                        height = (bottom - top).coerceAtLeast(0f)
                    )
                    val topLeft = Offset(left, top)
                    val corner = CornerRadius(cornerPx, cornerPx)

                    drawRoundRect(
                        color = Color.Transparent,
                        topLeft = topLeft,
                        size = highlightSize,
                        cornerRadius = corner,
                        blendMode = BlendMode.Clear
                    )
                    drawRoundRect(
                        color = primaryColor,
                        topLeft = topLeft,
                        size = highlightSize,
                        cornerRadius = corner,
                        style = Stroke(width = ringStrokePx)
                    )
                }
            }

            val cardAlignment = if (targetInUpperHalf) Alignment.BottomCenter else Alignment.Center
            val bottomExtraPadding = if (targetInUpperHalf) 96.dp else 24.dp

            TourTooltipCard(
                step = step,
                stepIndex = tourState.currentStepIndex,
                totalSteps = tourState.steps.size,
                onSkip = onFinishOrSkip,
                onBack = { tourState.previousStep() },
                onNext = {
                    if (tourState.currentStepIndex >= tourState.steps.lastIndex) {
                        onFinishOrSkip()
                    } else {
                        tourState.nextStep()
                    }
                },
                modifier = Modifier
                    .align(cardAlignment)
                    .padding(horizontal = 20.dp)
                    .padding(bottom = bottomExtraPadding)
            )
        }
    }
}

@Composable
private fun TourTooltipCard(
    step: AppTourStep,
    stepIndex: Int,
    totalSteps: Int,
    onSkip: () -> Unit,
    onBack: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLast = stepIndex >= totalSteps - 1

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.tour_step_counter, stepIndex + 1, totalSteps),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                TextButton(onClick = onSkip) {
                    Text(stringResource(R.string.tour_skip))
                }
            }

            Text(
                text = stringResource(step.titleRes),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = stringResource(step.descriptionRes),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (stepIndex > 0) {
                    TextButton(onClick = onBack) {
                        Text(stringResource(R.string.tour_back))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Button(onClick = onNext) {
                    Text(
                        stringResource(
                            if (isLast) R.string.tour_done else R.string.tour_next
                        )
                    )
                }
            }
        }
    }
}
