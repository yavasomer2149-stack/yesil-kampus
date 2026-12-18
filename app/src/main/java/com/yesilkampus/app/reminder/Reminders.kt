package com.yesilkampus.app.reminder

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
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.yesilkampus.app.MainActivity
import com.yesilkampus.app.R
import com.yesilkampus.app.data.ReminderStore
import com.yesilkampus.app.data.SessionStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

private const val CHANNEL_ID = "daily_reminder"
private const val NOTIFICATION_ID = 1001
private const val ACTION_REMIND = "com.yesilkampus.app.action.REMIND"
private val TURKEY: ZoneId = ZoneId.of("Europe/Istanbul")

/**
 * Günlük hatırlatıcıyı AlarmManager ile kurar. Tam zamanlı alarm izni gerektirmemek için
 * 10 dakikalık bir pencere kullanılır; her tetiklemede ertesi gün yeniden kurulur.
 */
object ReminderScheduler {
    fun schedule(context: Context, hour: Int, minute: Int) {
        val now = ZonedDateTime.now(TURKEY)
        var next = now.withHour(hour).withMinute(minute).withSecond(0).withNano(0)
        if (!next.isAfter(now)) next = next.plusDays(1)
        val alarm = context.getSystemService(AlarmManager::class.java)
        alarm.setWindow(AlarmManager.RTC_WAKEUP, next.toInstant().toEpochMilli(), 10 * 60 * 1000L, pendingIntent(context))
    }

    fun cancel(context: Context) {
        context.getSystemService(AlarmManager::class.java).cancel(pendingIntent(context))
    }

    private fun pendingIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, ReminderReceiver::class.java).setAction(ACTION_REMIND),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    fun canNotify(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun showNotification(context: Context, streak: Int) {
        if (!canNotify(context)) return
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Günlük hatırlatıcı", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Günlük karbon ayak izini girmeyi hatırlatır"
            },
        )
        val open = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val (title, text) = if (streak > 0) {
            "🔥 $streak günlük serini bozma!" to "Bugünkü aktivitelerini girmeyi unutma."
        } else {
            "Bugünü girdin mi? 🌿" to "Birkaç dokunuşla bugünkü karbon ayak izini kaydet."
        }
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(0xFF2E9E5B.toInt())
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // İzin tam bu sırada geri alınmış olabilir.
        }
    }
}

private val receiverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

/** Hatırlatma zamanı geldiğinde: kullanıcı oturum açıksa ve bugünü girmediyse bildirim gösterir, yarını kurar. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_REMIND) return
        val pending = goAsync()
        val app = context.applicationContext
        receiverScope.launch {
            try {
                val settings = ReminderStore(app).current()
                if (!settings.enabled || SessionStore(app).load() == null) return@launch
                val today = LocalDate.now(TURKEY).toString()
                if (settings.lastLoggedDate != today) ReminderScheduler.showNotification(app, settings.streak)
                ReminderScheduler.schedule(app, settings.hour, settings.minute)
            } finally {
                pending.finish()
            }
        }
    }
}

/** Telefon yeniden başlayınca ya da uygulama güncellenince alarm silinir; yeniden kurar. */
class ReminderBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED && intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val pending = goAsync()
        val app = context.applicationContext
        receiverScope.launch {
            try {
                val settings = ReminderStore(app).current()
                if (settings.enabled) ReminderScheduler.schedule(app, settings.hour, settings.minute)
            } finally {
                pending.finish()
            }
        }
    }
}
