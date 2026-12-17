package com.eugene.lift.ui.components.tour

import androidx.compose.ui.geometry.Rect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppTourStateTest {

    @Test
    fun `startTour steps sequentially through all steps and dismisses cleanly at the end`() {
        val state = AppTourState()
        assertFalse(state.isActive)
        assertNull(state.currentStep)

        state.startTour()
        assertTrue(state.isActive)
        assertEquals(0, state.currentStepIndex)
        assertEquals(AppTourStep.WORKOUT_ACTIONS, state.currentStep)

        state.nextStep()
        assertEquals(1, state.currentStepIndex)
        assertEquals(AppTourStep.NAV_WORKOUT, state.currentStep)

        state.previousStep()
        assertEquals(0, state.currentStepIndex)
        state.previousStep()
        assertEquals(0, state.currentStepIndex)

        state.nextStep()
        state.nextStep()
        state.nextStep()
        assertEquals(AppTourStep.NAV_EXERCISES, state.currentStep)

        state.nextStep()
        assertFalse(state.isActive)
        assertEquals(0, state.currentStepIndex)
    }

    @Test
    fun `registerTarget stores bounds for active step lookup`() {
        val state = AppTourState()
        val bounds = Rect(10f, 20f, 110f, 80f)
        state.registerTarget(AppTourStep.WORKOUT_ACTIONS, bounds)
        state.startTour()

        assertEquals(bounds, state.currentTargetRect)
    }
}
