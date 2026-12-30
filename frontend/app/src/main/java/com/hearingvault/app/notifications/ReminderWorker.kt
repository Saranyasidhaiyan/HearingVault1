package com.hearingvault.app.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.hearingvault.app.HearingVaultApp
import com.hearingvault.app.data.repository.ApiResult
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Background WorkManager task that fetches the signed-in user's real upcoming
 * check-ups, appointments, and pending reminders from Django and posts Android
 * notifications for items due within the next 7 days.
 */
class ReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? HearingVaultApp ?: return Result.success()
        if (!app.container.authRepository.isLoggedIn.value) {
            return Result.success()
        }

        return when (val res = app.container.vaultRepository.getSummary()) {
            is ApiResult.Success -> {
                val summary = res.data
                val today = LocalDate.now()

                // Upcoming check-ups & appointments due within 7 days
                summary.upcomingCheckups.forEach { appt ->
                    val apptDate = runCatching { LocalDate.parse(appt.appointmentDate) }.getOrNull()
                    if (apptDate != null) {
                        val days = ChronoUnit.DAYS.between(today, apptDate)
                        if (days in 0..7) {
                            val whenText = when (days) {
                                0L -> "today"
                                1L -> "tomorrow"
                                else -> "in $days days (${appt.appointmentDate})"
                            }
                            ReminderNotificationHelper.showReminder(
                                context = applicationContext,
                                notificationId = 10_000 + appt.id,
                                title = "Upcoming Appointment: ${appt.title}",
                                message = "Scheduled $whenText${if (appt.clinicName.isNotBlank()) " at ${appt.clinicName}" else ""}.",
                            )
                        }
                    }
                }

                // Pending health reminders due within 3 days (or overdue)
                summary.pendingReminders.forEach { reminder ->
                    val dueDate = runCatching { LocalDate.parse(reminder.dueDate) }.getOrNull()
                    if (dueDate != null) {
                        val days = ChronoUnit.DAYS.between(today, dueDate)
                        if (days <= 3) {
                            val statusText = when {
                                days < 0 -> "overdue (${reminder.dueDate})"
                                days == 0L -> "due today"
                                days == 1L -> "due tomorrow"
                                else -> "due in $days days"
                            }
                            ReminderNotificationHelper.showReminder(
                                context = applicationContext,
                                notificationId = 20_000 + reminder.id,
                                title = "Health Reminder",
                                message = "${reminder.title} is $statusText.",
                            )
                        }
                    }
                }

                Result.success()
            }
            is ApiResult.Error -> Result.retry()
        }
    }
}
