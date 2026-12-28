package com.omniscientreader.data.reminder

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.omniscientreader.EasyReadApp
import com.omniscientreader.MainActivity
import com.omniscientreader.R
import com.omniscientreader.data.CharacterLines
import com.omniscientreader.data.Moment
import com.omniscientreader.data.progress.StreakEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

/** The times a reader can choose for the daily reminder. */
object ReminderTimes {
    val hours = listOf(8, 13, 19, 21)
    fun label(hour: Int) = when (hour) { 8 -> "8 AM"; 13 -> "1 PM"; 19 -> "7 PM"; 21 -> "9 PM"; else -> "$hour:00" }
}

object ReminderRules {
    /** Next moment the reminder should fire: today at [hour]:00 if that is still ahead, otherwise tomorrow. */
    fun nextTrigger(now: ZonedDateTime, hour: Int): ZonedDateTime {
        val today = now.toLocalDate().atTime(hour, 0).atZone(now.zone)
        return if (today.isAfter(now)) today else now.toLocalDate().plusDays(1).atTime(hour, 0).atZone(now.zone)
    }

    /** No point nagging someone who has already reached today's goal. */
    fun shouldNotify(enabled: Boolean, wordsToday: Int, goalToday: Int): Boolean = enabled && wordsToday < goalToday
}

object ReminderScheduler {
    private const val REQUEST = 4001
    const val CHANNEL = "daily_reminder"

    private fun pending(context: Context): PendingIntent =
        PendingIntent.getBroadcast(context, REQUEST, Intent(context, ReminderReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    /** Schedules the next reminder. Not exact to the minute on purpose: that avoids needing the exact-alarm permission. */
    fun schedule(context: Context, hour: Int) {
        val alarms = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val at = ReminderRules.nextTrigger(ZonedDateTime.now(ZoneId.systemDefault()), hour)
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at.toInstant().toEpochMilli(), pending(context))
    }

    fun cancel(context: Context) {
        (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pending(context))
    }

    fun canNotify(context: Context): Boolean =
        Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val app = context.applicationContext as EasyReadApp
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val s = app.settings.settings.first()
                if (!s.reminderEnabled) return@launch
                val today = LocalDate.now()
                val log = app.db.dayLogs().byDate(today.toString())
                if (ReminderRules.shouldNotify(true, log?.wordsCount ?: 0, log?.goal ?: s.dailyGoal) && ReminderScheduler.canNotify(context)) {
                    val streak = StreakEngine.display(app.db.streak().get() ?: com.omniscientreader.data.db.StreakState(), today)
                    val moment = if (streak.current > 0 && (log?.wordsCount ?: 0) == 0) Moment.STREAK_RISK else Moment.REMINDER
                    val text = CharacterLines.pick(s.characterId, moment, today.toEpochDay().toInt())
                    show(context, text)
                }
                ReminderScheduler.schedule(context, s.reminderHour)      // line up tomorrow's reminder
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun show(context: Context, text: String) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(
            NotificationChannel(ReminderScheduler.CHANNEL, "Daily reminder", NotificationManager.IMPORTANCE_DEFAULT))
        val open = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val n = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Easy Read")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        manager.notify(1, n)
    }
}

/** Alarms are forgotten when the phone restarts, so the reminder is set up again. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pendingResult = goAsync()
        val app = context.applicationContext as EasyReadApp
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val s = app.settings.settings.first()
                if (s.reminderEnabled) ReminderScheduler.schedule(context, s.reminderHour)
            } finally { pendingResult.finish() }
        }
    }
}
