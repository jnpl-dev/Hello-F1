package com.example.f1widget.work

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.example.f1widget.MainActivity
import com.example.f1widget.R
import com.example.f1widget.data.Race
import com.example.f1widget.data.Repository
import com.example.f1widget.domain.ScheduledSession
import com.example.f1widget.domain.SessionType
import com.example.f1widget.domain.formatDayTime
import com.example.f1widget.domain.scheduleFor
import com.example.f1widget.domain.shortRaceName
import java.time.Duration
import java.time.Instant
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

private const val CHANNEL = "sessions"
private val LEAD: Duration = Duration.ofHours(1)

/** The next qualifying or race (with a known time) that has not been reminded about yet. */
fun nextReminder(races: List<Race>, now: Instant, reminded: Instant?): ScheduledSession? =
    races.flatMap(::scheduleFor)
        .filter { it.type == SessionType.QUALIFYING || it.type == SessionType.RACE }
        .filter { it.start.isAfter(now) && (reminded == null || it.start.isAfter(reminded)) }
        .minByOrNull { it.start }

fun reminderTime(session: ScheduledSession, now: Instant): Instant = maxOf(session.start.minus(LEAD), now)

/** Keeps exactly one alarm set, for the next reminder. Safe to call often. */
suspend fun scheduleReminders(context: Context) {
    val app = context.applicationContext
    val alarms = app.getSystemService(AlarmManager::class.java)
    val alarm = PendingIntent.getBroadcast(
        app, 0, Intent(app, ReminderReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    val snapshot = Repository(app).snapshot()
    val now = Instant.now()
    val next = if (snapshot.reminders) nextReminder(snapshot.races, now, snapshot.remindedStart) else null
    if (next == null) {
        alarms.cancel(alarm)
    } else {
        // shortcut: inexact alarm, may arrive some minutes late; exact alarms need another permission.
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminderTime(next, now).toEpochMilli(), alarm)
    }
}

/** Fires for the alarm, and after a reboot or app update (both drop alarms). */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val repository = Repository(app)
                val snapshot = repository.snapshot()
                val now = Instant.now()
                val due = nextReminder(snapshot.races, now, snapshot.remindedStart)
                if (snapshot.reminders && due != null && reminderTime(due, now) == now) {
                    notify(app, due)
                    repository.setReminded(due.start)
                }
                scheduleReminders(app)
            } finally {
                pending.finish()
            }
        }
    }
}

private fun notify(context: Context, session: ScheduledSession) {
    if (Build.VERSION.SDK_INT >= 33 &&
        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
    ) return
    val manager = context.getSystemService(NotificationManager::class.java)
    manager.createNotificationChannel(
        NotificationChannel(CHANNEL, "Session reminders", NotificationManager.IMPORTANCE_DEFAULT)
    )
    val open = PendingIntent.getActivity(
        context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
    )
    manager.notify(
        session.start.epochSecond.toInt(),
        Notification.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("${session.type.label} · ${shortRaceName(session.grandPrixName)}")
            .setContentText("Starts ${formatDayTime(session.start)}")
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
    )
}
