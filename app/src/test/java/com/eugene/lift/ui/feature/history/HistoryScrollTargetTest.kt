package com.eugene.lift.ui.feature.history

import com.eugene.lift.domain.model.WorkoutSession
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class HistoryScrollTargetTest {

    @Test
    fun `buildHistoryPrefixSlots returns 2 slots while loading and 9 slots when loaded`() {
        val loadingSlots = buildHistoryPrefixSlots(isProfileLoading = true)
        val loadedSlots = buildHistoryPrefixSlots(isProfileLoading = false)

        assertEquals(2, loadingSlots.size)
        assertEquals(
            listOf(HistoryPrefixSlot.PROFILE_SKELETON, HistoryPrefixSlot.HISTORY_SECTION_HEADER),
            loadingSlots
        )

        assertEquals(9, loadedSlots.size)
        assertEquals(
            listOf(
                HistoryPrefixSlot.PROFILE_HEADER,
                HistoryPrefixSlot.PROFILE_STREAK_MASCOT,
                HistoryPrefixSlot.PROFILE_ACHIEVEMENTS,
                HistoryPrefixSlot.PROFILE_INSIGHTS,
                HistoryPrefixSlot.PROFILE_MUSCLE_HEATMAP,
                HistoryPrefixSlot.PROFILE_HISTOGRAM,
                HistoryPrefixSlot.PROFILE_DASHBOARD,
                HistoryPrefixSlot.PROFILE_PROGRESSIONS,
                HistoryPrefixSlot.HISTORY_SECTION_HEADER
            ),
            loadedSlots
        )
    }

    @Test
    fun `computeHistoryScrollTargetIndex returns -1 when scrollToDate is null or missing`() {
        val targetDate = LocalDate.of(2026, 4, 10)
        val items = listOf(
            HistoryUiItem.Header("Today"),
            HistoryUiItem.SessionItem(sessionOn(LocalDate.of(2026, 4, 12)))
        )

        assertEquals(-1, computeHistoryScrollTargetIndex(null, items, prefixCount = 7))
        assertEquals(-1, computeHistoryScrollTargetIndex(targetDate, items, prefixCount = 7))
    }

    @Test
    fun `computeHistoryScrollTargetIndex adds prefixCount and ignores headers`() {
        val targetDate = LocalDate.of(2026, 4, 10)
        val items = listOf(
            HistoryUiItem.Header("Today"),
            HistoryUiItem.SessionItem(sessionOn(LocalDate.of(2026, 4, 12))),
            HistoryUiItem.Header("April 10"),
            HistoryUiItem.SessionItem(sessionOn(targetDate))
        )

        assertEquals(2 + 3, computeHistoryScrollTargetIndex(targetDate, items, prefixCount = 2))
        assertEquals(9 + 3, computeHistoryScrollTargetIndex(targetDate, items, prefixCount = 9))
    }

    private fun sessionOn(date: LocalDate): WorkoutSession = WorkoutSession(
        id = "session_$date",
        templateId = null,
        name = "Push",
        date = LocalDateTime.of(date.year, date.monthValue, date.dayOfMonth, 10, 0),
        durationSeconds = 3600L
    )
}
