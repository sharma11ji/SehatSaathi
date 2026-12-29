package com.example.services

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
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import java.util.Calendar

data class ReminderTime(
    val id: Int,
    val hour: Int,
    val minute: Int,
    val title: String,
    val body: String,
)

data class ReminderSettings(
    val enabled: Boolean,
    val medicineOn: Boolean = true,
    val medicineTimes: List<String> = listOf("09:00", "21:00"),
    val sleepTime: String = "22:30",
)

object ReminderScheduler {
    const val CHANNEL_ID = "sehat_reminders"
    private const val REQ_WATER_BASE = 1000
    private const val REQ_MED_BASE = 2000
    private const val REQ_SLEEP = 3001
    private const val REQ_STREAK = 3002

    /** Pure schedule calculator: 7 water reminders (8,10,12,14,16,18,20) + medicine + sleep + streak risk. */
    fun computeSchedule(settings: ReminderSettings): List<ReminderTime> {
        if (!settings.enabled) return emptyList()
        val list = mutableListOf<ReminderTime>()

        // 7 water reminders every 2 hours from 8am to 8pm
        listOf(8, 10, 12, 14, 16, 18, 20).forEachIndexed { idx, hour ->
            list.add(
                ReminderTime(
                    id = REQ_WATER_BASE + idx,
                    hour = hour,
                    minute = 0,
                    title = "Paani ka time!",
                    body = "1 glass paani piyen aur +2 pts kamayein.",
                )
            )
        }

        // Medicine reminders when medicine mission is enabled
        if (settings.medicineOn) {
            settings.medicineTimes.take(6).forEachIndexed { idx, timeStr ->
                val parts = timeStr.split(":")
                val hour = parts.getOrNull(0)?.trim()?.toIntOrNull() ?: return@forEachIndexed
                val min = parts.getOrNull(1)?.trim()?.toIntOrNull() ?: 0
                list.add(
                    ReminderTime(
                        id = REQ_MED_BASE + idx,
                        hour = hour.coerceIn(0, 23),
                        minute = min.coerceIn(0, 59),
                        title = "Medicine Reminder",
                        body = "Apni dawai lena mat bhoolna ($timeStr).",
                    )
                )
            }
        }

        // Sleep reminder (default 22:30)
        val sleepParts = settings.sleepTime.split(":")
        val sleepHour = sleepParts.getOrNull(0)?.trim()?.toIntOrNull() ?: 22
        val sleepMin = sleepParts.getOrNull(1)?.trim()?.toIntOrNull() ?: 30
        list.add(
            ReminderTime(
                id = REQ_SLEEP,
                hour = sleepHour.coerceIn(0, 23),
                minute = sleepMin.coerceIn(0, 59),
                title = "Neend ka time",
                body = "7 ghante achhi neend ke liye phone side rakhein.",
            )
        )

        // Evening streak protection reminder
        list.add(
            ReminderTime(
                id = REQ_STREAK,
                hour = 20,
                minute = 0,
                title = "Streak bachao!",
                body = "Aaj 1 mission complete karke apni streak zinda rakhein.",
            )
        )
        return list
    }

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "SehatSaathi Reminders",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Daily offline reminders for water, medicine, sleep, and streak"
            }
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }

    fun scheduleAll(
        context: Context,
        enabled: Boolean,
        waterIntervalHours: Int = 2,
        medicineTimes: List<String>,
        sleepTime: String,
        medicineOn: Boolean = true,
    ) {
        cancelAll(context)
        val items = computeSchedule(
            ReminderSettings(
                enabled = enabled,
                medicineOn = medicineOn,
                medicineTimes = medicineTimes,
                sleepTime = sleepTime,
            )
        )
        if (items.isEmpty()) return
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        items.forEach { item ->
            scheduleDailyAt(alarmManager, context, item)
        }
    }

    fun cancelAll(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val ids = (0..6).map { REQ_WATER_BASE + it } + (0..5).map { REQ_MED_BASE + it } + listOf(REQ_SLEEP, REQ_STREAK)
        ids.forEach { code ->
            alarmManager.cancel(reminderPendingIntent(context, code, "", ""))
        }
    }

    private fun scheduleDailyAt(alarmManager: AlarmManager, context: Context, item: ReminderTime) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, item.hour)
            set(Calendar.MINUTE, item.minute)
            set(Calendar.SECOND, 0)
            if (before(Calendar.getInstance())) add(Calendar.DAY_OF_YEAR, 1)
        }
        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            cal.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            reminderPendingIntent(context, item.id, item.title, item.body),
        )
    }

    private fun reminderPendingIntent(context: Context, requestCode: Int, title: String, body: String): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra("title", title)
            putExtra("body", body)
            putExtra("id", requestCode)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra("title") ?: "SehatSaathi"
        val body = intent.getStringExtra("body") ?: "Apna daily health mission dekhein."
        val notifId = intent.getIntExtra("id", 1000)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPending = PendingIntent.getActivity(
            context,
            notifId,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentPending)
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(notifId, notification) }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            ReminderScheduler.createNotificationChannel(context)
        }
    }
}
