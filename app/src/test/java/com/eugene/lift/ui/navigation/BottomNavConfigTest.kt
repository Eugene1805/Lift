package com.eugene.lift.ui.navigation

import org.junit.Assert.assertEquals
import org.junit.Test

class BottomNavConfigTest {

    @Test
    fun `getBottomNavItems returns exactly 3 items in History, Workout, Exercises order`() {
        val items = BottomNavConfig.getBottomNavItems()

        assertEquals(3, items.size)
        assertEquals(HistoryRoute, items[0].route)
        assertEquals(WorkoutRoute, items[1].route)
        assertEquals(ExerciseListRoute, items[2].route)
    }

    @Test
    fun `center tab is WorkoutRoute`() {
        val items = BottomNavConfig.getBottomNavItems()
        val centerIndex = items.size / 2

        assertEquals(WorkoutRoute, items[centerIndex].route)
    }
}
