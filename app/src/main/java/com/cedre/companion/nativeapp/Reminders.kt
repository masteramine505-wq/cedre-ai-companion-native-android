package com.cedre.companion.nativeapp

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
import java.time.LocalDateTime
import java.time.ZoneId

object ReminderScheduler {
    const val CHANNEL = "work_close"
    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(CHANNEL, "إغلاق الدوام", NotificationManager.IMPORTANCE_HIGH))
    }
    fun schedule(context: Context, hour: Int, minute: Int, beforeMinutes: Int) {
        ensureChannel(context)
        scheduleOne(context, 7101, hour, minute, 0, "انتهى وقت العمل", "احفظ نقطة التوقف وأغلق بيئة العمل. ستجد مهامك غدًا.")
        scheduleOne(context, 7100, hour, minute, beforeMinutes, "اقترب موعد الإغلاق", "بقيت $beforeMinutes دقيقة. دوّن أين توقفت وما أول خطوة عند العودة.")
    }
    private fun scheduleOne(context: Context, code: Int, hour: Int, minute: Int, subtract: Int, title: String, body: String) {
        var target = LocalDateTime.now().withHour(hour).withMinute(minute).withSecond(0).withNano(0).minusMinutes(subtract.toLong())
        if (!target.isAfter(LocalDateTime.now())) target = target.plusDays(1)
        val intent = Intent(context, ReminderReceiver::class.java).putExtra("title", title).putExtra("body", body).putExtra("code", code)
        val pending = PendingIntent.getBroadcast(context, code, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val alarm = context.getSystemService(AlarmManager::class.java)
        alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, target.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(), pending)
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        ReminderScheduler.ensureChannel(context)
        if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val open = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(intent.getStringExtra("title") ?: "CÈDRE Companion")
            .setContentText(intent.getStringExtra("body") ?: "راجع يوم عملك")
            .setContentIntent(open).setAutoCancel(true).setPriority(NotificationCompat.PRIORITY_HIGH).build()
        NotificationManagerCompat.from(context).notify(intent.getIntExtra("code", 7100), notification)
        val db = CompanionDatabase(context)
        val parts = db.getSetting("work_end", "15:30").split(":")
        ReminderScheduler.schedule(
            context,
            parts.getOrNull(0)?.toIntOrNull() ?: 15,
            parts.getOrNull(1)?.toIntOrNull() ?: 30,
            db.getSetting("remind_before", "15").toIntOrNull() ?: 15,
        )
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val db = CompanionDatabase(context)
        val parts = db.getSetting("work_end", "15:30").split(":")
        ReminderScheduler.schedule(context, parts.getOrNull(0)?.toIntOrNull() ?: 15, parts.getOrNull(1)?.toIntOrNull() ?: 30, db.getSetting("remind_before", "15").toIntOrNull() ?: 15)
    }
}
