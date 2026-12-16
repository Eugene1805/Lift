package com.eugene.lift.ui.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WidgetLaunchDestinationTest {

    @Test
    fun `parseWidgetLaunchDestination resolves history and quick workout`() {
        assertEquals(
            WidgetLaunchDestination.OpenHistory,
            parseWidgetLaunchDestination(ACTION_OPEN_HISTORY)
        )
        assertEquals(
            WidgetLaunchDestination.StartQuickWorkout,
            parseWidgetLaunchDestination(ACTION_START_QUICK_WORKOUT)
        )
    }

    @Test
    fun `parseWidgetLaunchDestination resolves template and session with non-blank IDs`() {
        assertEquals(
            WidgetLaunchDestination.StartTemplate("tmpl_upper_a"),
            parseWidgetLaunchDestination(ACTION_START_TEMPLATE, templateId = "tmpl_upper_a")
        )
        assertEquals(
            WidgetLaunchDestination.OpenSession("sess_42"),
            parseWidgetLaunchDestination(ACTION_OPEN_SESSION, sessionId = "sess_42")
        )
    }

    @Test
    fun `parseWidgetLaunchDestination returns null for missing IDs or unknown actions`() {
        assertNull(parseWidgetLaunchDestination(null))
        assertNull(parseWidgetLaunchDestination("unknown"))
        assertNull(parseWidgetLaunchDestination(ACTION_START_TEMPLATE, templateId = null))
        assertNull(parseWidgetLaunchDestination(ACTION_START_TEMPLATE, templateId = "   "))
        assertNull(parseWidgetLaunchDestination(ACTION_OPEN_SESSION, sessionId = ""))
    }
}
