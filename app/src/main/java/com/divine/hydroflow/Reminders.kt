package com.divine.hydroflow

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

object Reminders {
    fun inSleep(c: Context, t: Long): Boolean {
        val h = Instant.ofEpochMilli(t).atZone(ZoneId.systemDefault()).hour
        val s = Prefs.sleepStart(c)
        val e = Prefs.sleepEnd(c)
        return if (s > e) h >= s || h < e else h in s until e
    }

    /** If t falls in sleep hours, push it to the next wake-up time. */
    fun afterSleep(c: Context, t: Long): Long {
        if (!inSleep(c, t)) return t
        val zone = ZoneId.systemDefault()
        var target = ZonedDateTime.of(
            Instant.ofEpochMilli(t).atZone(zone).toLocalDate(),
            LocalTime.of(Prefs.sleepEnd(c), 0), zone)
        if (!target.toInstant().isAfter(Instant.ofEpochMilli(t))) target = target.plusDays(1)
        return target.toInstant().toEpochMilli()
    }

    fun pi(c: Context, id: Long): PendingIntent = PendingIntent.getBroadcast(
        c, id.toInt(),
        Intent(c, ReminderReceiver::class.java).putExtra("id", id),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    fun arm(c: Context, id: Long, at: Long) {
        val am = c.getSystemService(AlarmManager::class.java)
        if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms())
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi(c, id))
        else
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi(c, id))
    }

    fun cancel(c: Context, id: Long) {
        c.getSystemService(AlarmManager::class.java).cancel(pi(c, id))
    }

    /** Creates or re-enables a schedule. First reminder fires after one full interval. */
    fun enable(c: Context, db: Db, id: Long?, label: String, interval: Int, preset: Boolean): Long {
        val t = afterSleep(c, System.currentTimeMillis() + interval * 60_000L)
        val sid = if (id == null) db.insertSchedule(label, interval, preset, t)
                  else { db.updateSchedule(id, true, t); id }
        arm(c, sid, t)
        return sid
    }

    fun disable(c: Context, db: Db, id: Long) {
        db.updateSchedule(id, false, 0L)
        cancel(c, id)
    }

    /** Re-arms every enabled schedule. Called on app open and after reboot. */
    fun armAll(c: Context) {
        val db = Db(c)
        val now = System.currentTimeMillis()
        for (s in db.schedules()) {
            if (!s.enabled) continue
            val t = if (s.nextAt > now) s.nextAt else afterSleep(c, now + s.interval * 60_000L)
            if (t != s.nextAt) db.updateSchedule(s.id, true, t)
            arm(c, s.id, t)
        }
        db.close()
    }
}

object Notifier {
    private const val CH = "hydro_alarm_v3"

    fun show(c: Context, label: String, id: Long) {
        val nm = c.getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CH) == null) {
            val ch = NotificationChannel(CH, "Water reminders", NotificationManager.IMPORTANCE_HIGH)
            ch.enableVibration(true)
            ch.vibrationPattern = longArrayOf(0, 500, 250, 500)
            ch.setSound(
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build())
            nm.createNotificationChannel(ch)
        }
        val open = Intent(c, PopupActivity::class.java)
            .putExtra("id", id).putExtra("label", label)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val pi = PendingIntent.getActivity(c, id.toInt(), open,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val n = Notification.Builder(c, CH)
            .setSmallIcon(R.drawable.ic_drop)
            .setContentTitle("Pani peene ka time")
            .setContentText(label)
            .setCategory(Notification.CATEGORY_ALARM)
            .setContentIntent(pi)
            .setFullScreenIntent(pi, true)
            .setAutoCancel(true)
            .build()
        nm.notify(id.toInt(), n)
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val id = i.getLongExtra("id", -1L)
        if (id < 0) return
        val db = Db(c)
        val s = db.schedule(id)
        if (s != null && s.enabled) {
            val now = System.currentTimeMillis()
            if (!Reminders.inSleep(c, now)) Notifier.show(c, s.label, id)
            val next = Reminders.afterSleep(c, now + s.interval * 60_000L)
            db.updateSchedule(id, true, next)
            Reminders.arm(c, id, next)
        }
        db.close()
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) = Reminders.armAll(c)
}
