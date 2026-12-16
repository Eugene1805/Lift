package com.eugene.lift.common.work

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.eugene.lift.worker.WeeklySummaryWorker
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.TemporalAdjusters
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WeeklySummaryScheduler @Inject constructor(
    @ApplicationContext private val context: Context
) {
    fun schedule(now: LocalDateTime = LocalDateTime.now()) {
        val initialDelayMillis = computeInitialDelayMillis(now)
        val request = PeriodicWorkRequestBuilder<WeeklySummaryWorker>(7, TimeUnit.DAYS)
            .setInitialDelay(initialDelayMillis, TimeUnit.MILLISECONDS)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WEEKLY_SUMMARY_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    fun cancel() {
        WorkManager.getInstance(context).cancelUniqueWork(WEEKLY_SUMMARY_WORK_NAME)
    }

    fun sync(enabled: Boolean) {
        if (enabled) schedule() else cancel()
    }

    companion object {
        const val WEEKLY_SUMMARY_WORK_NAME = "weekly_summary_notification_work"
        private val TARGET_TIME = LocalTime.of(19, 0)

        internal fun computeInitialDelayMillis(now: LocalDateTime): Long {
            val todaySundayTarget = now.toLocalDate()
                .with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
                .atTime(TARGET_TIME)

            val nextTarget = if (!todaySundayTarget.isAfter(now)) {
                todaySundayTarget.plusWeeks(1)
            } else {
                todaySundayTarget
            }

            return Duration.between(now, nextTarget).toMillis().coerceAtLeast(60_000L)
        }
    }
}
