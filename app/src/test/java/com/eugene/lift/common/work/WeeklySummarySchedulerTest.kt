package com.eugene.lift.common.work

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

class WeeklySummarySchedulerTest {

    @Test
    fun `computeInitialDelayMillis schedules for upcoming Sunday at 19-00`() {
        // Wednesday 2026-06-17 10:00 -> Sunday 2026-06-21 19:00 (4 days + 9 hours = 105 hours)
        val wednesday = LocalDateTime.of(2026, 6, 17, 10, 0)
        val expectedMillis = TimeUnit.HOURS.toMillis(4 * 24L + 9L)
        assertEquals(expectedMillis, WeeklySummaryScheduler.computeInitialDelayMillis(wednesday))
    }

    @Test
    fun `computeInitialDelayMillis schedules same Sunday when before 19-00`() {
        // Sunday 2026-06-21 15:00 -> Sunday 2026-06-21 19:00 (4 hours)
        val sundayAfternoon = LocalDateTime.of(2026, 6, 21, 15, 0)
        val expectedMillis = TimeUnit.HOURS.toMillis(4L)
        assertEquals(expectedMillis, WeeklySummaryScheduler.computeInitialDelayMillis(sundayAfternoon))
    }

    @Test
    fun `computeInitialDelayMillis rolls over to next Sunday when already past 19-00`() {
        // Sunday 2026-06-21 20:00 -> Sunday 2026-06-28 19:00 (7 days - 1 hour = 167 hours)
        val sundayNight = LocalDateTime.of(2026, 6, 21, 20, 0)
        val expectedMillis = TimeUnit.HOURS.toMillis(7 * 24L - 1L)
        val delay = WeeklySummaryScheduler.computeInitialDelayMillis(sundayNight)
        assertEquals(expectedMillis, delay)
        assertTrue(delay > 0L)
    }
}
