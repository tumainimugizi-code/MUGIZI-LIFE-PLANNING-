package com.example.reminders

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

const val REMINDER_CHANNEL_ID = "mylife2027_reminders"
const val EXTRA_REMINDER_ID = "extra_reminder_id"
const val EXTRA_REMINDER_TITLE = "extra_reminder_title"
const val EXTRA_REMINDER_MESSAGE = "extra_reminder_message"
const val EXTRA_SOUND_ENABLED = "extra_sound_enabled"

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getIntExtra(EXTRA_REMINDER_ID, 1001)
        val title = intent.getStringExtra(EXTRA_REMINDER_TITLE) ?: "MY LIFE 2027"
        val message = intent.getStringExtra(EXTRA_REMINDER_MESSAGE) ?: "Kikumbusho chako!"
        val soundEnabled = intent.getBooleanExtra(EXTRA_SOUND_ENABLED, true)

        ReminderScheduler.ensureChannel(context)
        ReminderScheduler.postNotification(context, id, title, message, soundEnabled)
    }
}

object ReminderScheduler {
    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (manager.getNotificationChannel(REMINDER_CHANNEL_ID) != null) return

            val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val audioAttrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val channel = NotificationChannel(
                REMINDER_CHANNEL_ID,
                "Vikumbusho / Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "MY LIFE 2027 scheduled life reminders"
                enableVibration(true)
                setSound(soundUri, audioAttrs)
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun postNotification(
        context: Context,
        id: Int,
        title: String,
        message: String,
        playSound: Boolean
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannel(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPending = PendingIntent.getActivity(
            context,
            id,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, REMINDER_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPending)

        if (playSound) {
            builder.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))
            builder.setDefaults(NotificationCompat.DEFAULT_VIBRATE)
        }

        try {
            NotificationManagerCompat.from(context).notify(id, builder.build())
        } catch (_: SecurityException) {
            // Permission revoked at runtime.
        }
    }

    fun playTestChime(context: Context) {
        try {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val ringtone = RingtoneManager.getRingtone(context, uri)
            ringtone?.play()
        } catch (_: Exception) {
            // Device may lack audio output in headless preview.
        }
    }

    fun scheduleReminder(
        context: Context,
        id: Int,
        title: String,
        message: String,
        triggerAtMillis: Long,
        repeatInterval: String,
        soundEnabled: Boolean
    ) {
        ensureChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_REMINDER_ID, id)
            putExtra(EXTRA_REMINDER_TITLE, title)
            putExtra(EXTRA_REMINDER_MESSAGE, message)
            putExtra(EXTRA_SOUND_ENABLED, soundEnabled)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val adjustedTrigger = if (triggerAtMillis <= System.currentTimeMillis()) {
            System.currentTimeMillis() + 60_000L
        } else {
            triggerAtMillis
        }

        when (repeatInterval) {
            "DAILY" -> alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                adjustedTrigger,
                AlarmManager.INTERVAL_DAY,
                pendingIntent
            )
            "WEEKLY" -> alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                adjustedTrigger,
                AlarmManager.INTERVAL_DAY * 7L,
                pendingIntent
            )
            else -> alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                adjustedTrigger,
                pendingIntent
            )
        }
    }

    fun cancelReminder(context: Context, id: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            id,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }
}
