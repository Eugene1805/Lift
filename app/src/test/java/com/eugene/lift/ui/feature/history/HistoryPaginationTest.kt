package com.eugene.lift.ui.feature.history

import com.eugene.lift.domain.model.WorkoutSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class HistoryPaginationTest {

    private fun sessionOn(index: Int): WorkoutSession {
        val date = LocalDate.of(2026, 6, 15).minusDays(index.toLong())
        return WorkoutSession(
            id = "s-$index",
            templateId = null,
            name = "Workout $index",
            date = date.atTime(18, 0),
            durationSeconds = 3600L
        )
    }

    @Test
    fun `paginateHistorySessions caps list at limit and sets hasMore accurately`() {
        val fortySessions = (0 until 40).map(::sessionOn)

        val firstPage = paginateHistorySessions(fortySessions, limit = 30)
        assertEquals(30, firstPage.visible.size)
        assertTrue(firstPage.hasMore)
        assertEquals(40, firstPage.totalCount)

        val fullPage = paginateHistorySessions(fortySessions, limit = 60)
        assertEquals(40, fullPage.visible.size)
        assertFalse(fullPage.hasMore)
        assertEquals(40, fullPage.totalCount)
    }

    @Test
    fun `requiredLimitForDate expands window only when target session is beyond currentLimit`() {
        val fortySessions = (0 until 40).map(::sessionOn)

        val insideDate = fortySessions[5].date.toLocalDate()
        assertEquals(30, requiredLimitForDate(fortySessions, insideDate, currentLimit = 30))

        val olderDate = fortySessions[35].date.toLocalDate()
        assertEquals(60, requiredLimitForDate(fortySessions, olderDate, currentLimit = 30))

        val missingDate = LocalDate.of(2020, 1, 1)
        assertEquals(30, requiredLimitForDate(fortySessions, missingDate, currentLimit = 30))
    }
}
