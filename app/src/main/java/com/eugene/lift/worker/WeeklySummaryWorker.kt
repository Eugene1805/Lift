package com.eugene.lift.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.eugene.lift.MainActivity
import com.eugene.lift.R
import com.eugene.lift.common.localization.createLocalizedContext
import com.eugene.lift.domain.repository.SettingsRepository
import com.eugene.lift.domain.repository.WorkoutRepository
import com.eugene.lift.ui.widget.ACTION_OPEN_HISTORY
import com.eugene.lift.ui.widget.EXTRA_WIDGET_ACTION
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

@HiltWorker
class WeeklySummaryWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val settingsRepository: SettingsRepository,
    private val workoutRepository: WorkoutRepository
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val settings = settingsRepository.getSettings().first()
        if (!settings.weeklySummaryEnabled) return Result.success()

        val today = LocalDate.now()
        val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val workoutsThisWeek = workoutRepository.getHistory(weekStart, today).first().size

        val localizedContext = applicationContext.createLocalizedContext(settings.languageCode)
        createNotificationChannel(localizedContext)

        if (canPostNotifications()) {
            try {
                NotificationManagerCompat.from(applicationContext).notify(
                    NOTIFICATION_ID,
                    buildNotification(localizedContext, workoutsThisWeek)
                )
            } catch (_: SecurityException) {
                // Permission can be revoked between the check and notify call.
            }
        }

        return Result.success()
    }

    private fun canPostNotifications(): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                applicationContext,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
    }

    private fun buildNotification(
        localizedContext: Context,
        workoutCount: Int
    ): android.app.Notification {
        val openHistoryIntent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_WIDGET_ACTION, ACTION_OPEN_HISTORY)
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            NOTIFICATION_ID,
            openHistoryIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val message = when (workoutCount) {
            0 -> localizedContext.getString(R.string.weekly_summary_zero_message)
            1 -> localizedContext.getString(R.string.weekly_summary_one_message)
            else -> localizedContext.getString(R.string.weekly_summary_multi_message, workoutCount)
        }

        return NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(localizedContext.getString(R.string.weekly_summary_notification_title))
            .setContentText(message)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
    }

    private fun createNotificationChannel(localizedContext: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            localizedContext.getString(R.string.weekly_summary_notification_channel),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = localizedContext.getString(R.string.weekly_summary_notification_channel_desc)
        }
        manager.createNotificationChannel(channel)
    }

    companion object {
        private const val CHANNEL_ID = "weekly_summary_channel"
        private const val NOTIFICATION_ID = 2002
    }
}
