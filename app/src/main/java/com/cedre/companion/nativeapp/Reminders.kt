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

sealed interface ReminderScheduleResult {
    data object Scheduled : ReminderScheduleResult
    data object NotificationPermissionRequired : ReminderScheduleResult
}

/** Inexact, battery-respecting local reminders. Android may defer delivery under system load. */
object ReminderScheduler {
    const val CHANNEL = "work_close"
    private const val ADVANCE_CODE = 7100
    private const val CLOSE_CODE = 7101
    private const val OPEN_CODE = 7200
    private const val ACTION_REMINDER = "com.cedre.companion.nativeapp.REMINDER"

    internal fun validatedReminderCode(intent: Intent): Int? {
        val code = intent.getIntExtra("code", -1)
        return code.takeIf {
            (it == ADVANCE_CODE || it == CLOSE_CODE) && intent.action == "$ACTION_REMINDER.$it"
        }
    }

    fun canPostNotifications(context: Context): Boolean = Build.VERSION.SDK_INT < 33 || context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(CHANNEL, "إغلاق الدوام", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "تذكيرات محلية لمراجعة نهاية الدوام"
                },
            )
        }
    }

    fun schedule(context: Context, workSchedule: WorkSchedule): ReminderScheduleResult {
        cancel(context)
        if (!canPostNotifications(context)) return ReminderScheduleResult.NotificationPermissionRequired
        ensureChannel(context)
        scheduleOne(context, CLOSE_CODE, workSchedule, 0, "انتهى وقت العمل", "احفظ نقطة التوقف وأغلق بيئة العمل. ستجد مهامك غدًا.")
        if (workSchedule.beforeMinutes > 0) {
            scheduleOne(context, ADVANCE_CODE, workSchedule, workSchedule.beforeMinutes, "اقترب موعد الإغلاق", "بقيت ${workSchedule.beforeMinutes} دقيقة. دوّن أين توقفت وما أول خطوة عند العودة.")
        }
        return ReminderScheduleResult.Scheduled
    }

    fun cancel(context: Context) {
        val alarm = context.getSystemService(AlarmManager::class.java)
        listOf(ADVANCE_CODE, CLOSE_CODE).forEach { code ->
            val pending = reminderPendingIntent(context, code, PendingIntent.FLAG_NO_CREATE)
            if (pending != null) { alarm.cancel(pending); pending.cancel() }
        }
    }

    private fun scheduleOne(context: Context, code: Int, schedule: WorkSchedule, subtract: Int, title: String, body: String) {
        var target = LocalDateTime.now().withHour(schedule.hour).withMinute(schedule.minute).withSecond(0).withNano(0).minusMinutes(subtract.toLong())
        if (!target.isAfter(LocalDateTime.now())) target = target.plusDays(1)
        val intent = Intent(context, ReminderReceiver::class.java)
            .setAction("$ACTION_REMINDER.$code")
            .setPackage(context.packageName)
            .putExtra("title", title).putExtra("body", body).putExtra("code", code)
        val pending = PendingIntent.getBroadcast(context, code, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        // setAndAllowWhileIdle is intentionally inexact; no SCHEDULE_EXACT_ALARM permission is requested.
        context.getSystemService(AlarmManager::class.java).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, target.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(), pending)
    }

    private fun reminderPendingIntent(context: Context, code: Int, flags: Int): PendingIntent? = PendingIntent.getBroadcast(
        context, code, Intent(context, ReminderReceiver::class.java).setAction("$ACTION_REMINDER.$code").setPackage(context.packageName), flags or PendingIntent.FLAG_IMMUTABLE,
    )

    fun restoreIfEnabled(context: Context) {
        val database = CompanionDatabase(context)
        if (database.getSetting("reminders_enabled", "false") != "true") return
        val schedule = WorkSchedule.parse(database.getSetting("work_end", "15:30"), database.getSetting("remind_before", "15")).getOrNull() ?: return
        if (schedule(context, schedule) is ReminderScheduleResult.NotificationPermissionRequired) {
            database.setSetting("reminders_enabled", "false")
        }
    }

    fun openPendingIntent(context: Context): PendingIntent = PendingIntent.getActivity(
        context, OPEN_CODE, Intent(context, MainActivity::class.java).setAction("com.cedre.companion.nativeapp.OPEN_REMINDER"), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val code = ReminderScheduler.validatedReminderCode(intent) ?: return
        if (!ReminderScheduler.canPostNotifications(context)) return
        ReminderScheduler.ensureChannel(context)
        val notification = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(intent.getStringExtra("title") ?: "CÈDRE Companion")
            .setContentText(intent.getStringExtra("body") ?: "راجع يوم عملك")
            .setContentIntent(ReminderScheduler.openPendingIntent(context))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(code, notification)
        } catch (_: SecurityException) {
            // Notification permission may be revoked after the check and before notify().
            CompanionDatabase(context).setSetting("reminders_enabled", "false")
            return
        }
        // Recalculate with the current timezone and wall clock after every delivery.
        ReminderScheduler.restoreIfEnabled(context)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // Only reschedule for the system events declared in the manifest.
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED -> ReminderScheduler.restoreIfEnabled(context)
            else -> return
        }
    }
}
