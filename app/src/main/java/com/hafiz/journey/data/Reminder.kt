package com.hafiz.journey.data

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.hafiz.journey.MainActivity
import com.hafiz.journey.R
import java.util.Calendar

/** تذكير يومي بوقت الحفظ */
object Reminder {
    private const val CHANNEL = "daily_reminder"
    private const val REQ = 1001

    private fun pending(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context, REQ, Intent(context, ReminderReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    fun schedule(context: Context, hour: Int) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
        }
        am.setInexactRepeating(AlarmManager.RTC_WAKEUP, cal.timeInMillis, AlarmManager.INTERVAL_DAY, pending(context))
    }

    fun cancel(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.cancel(pending(context))
    }

    /** يُستدعى عند فتح التطبيق وبعد إعادة تشغيل الهاتف */
    fun restore(context: Context) {
        val prefs = context.getSharedPreferences("hafiz", Context.MODE_PRIVATE)
        if (prefs.getBoolean("reminderOn", false)) schedule(context, prefs.getInt("reminderHour", 17))
    }

    fun show(context: Context) {
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "تذكير الحفظ", NotificationManager.IMPORTANCE_DEFAULT)
        )
        val prefs = context.getSharedPreferences("hafiz", Context.MODE_PRIVATE)
        val name = prefs.getString("childName", "")?.trim().orEmpty()
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val n = android.app.Notification.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notify)
            .setContentTitle(if (name.isEmpty()) "وقت الحفظ يا بطل!" else "وقت الحفظ يا $name!")
            .setContentText("وردك اليوم ينتظرك في رحلة الحافظ")
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        nm.notify(REQ, n)
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Reminder.show(context)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) Reminder.restore(context)
    }
}
