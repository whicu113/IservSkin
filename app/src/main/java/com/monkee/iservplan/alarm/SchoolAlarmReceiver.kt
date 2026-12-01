package com.monkee.iservplan.alarm

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.monkee.iservplan.data.PrefsManager

/**
 * Receives alarm fire broadcasts as well as boot/time-change events to keep the school alarm armed.
 */
class SchoolAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            SchoolAlarmScheduler.ACTION_ALARM_TRIGGER -> {
                val serviceIntent = Intent(context, AlarmService::class.java).apply {
                    action = AlarmService.ACTION_START
                    putExtra(
                        SchoolAlarmScheduler.EXTRA_WAKE_TIME,
                        intent.getStringExtra(SchoolAlarmScheduler.EXTRA_WAKE_TIME).orEmpty()
                    )
                    putExtra(
                        SchoolAlarmScheduler.EXTRA_SCHOOL_START,
                        intent.getStringExtra(SchoolAlarmScheduler.EXTRA_SCHOOL_START).orEmpty()
                    )
                    putExtra(
                        SchoolAlarmScheduler.EXTRA_COURSE,
                        intent.getStringExtra(SchoolAlarmScheduler.EXTRA_COURSE).orEmpty()
                    )
                    putExtra(
                        SchoolAlarmScheduler.EXTRA_ROOM,
                        intent.getStringExtra(SchoolAlarmScheduler.EXTRA_ROOM).orEmpty()
                    )
                    putExtra(
                        SchoolAlarmScheduler.EXTRA_DAY_NAME,
                        intent.getStringExtra(SchoolAlarmScheduler.EXTRA_DAY_NAME).orEmpty()
                    )
                }
                ContextCompat.startForegroundService(context, serviceIntent)
            }

            SchoolAlarmScheduler.ACTION_EVENING_CHECK -> {
                SchoolAlarmScheduler.postEveningConfirmationNotification(
                    context = context,
                    prefsManager = PrefsManager(context)
                )
            }

            SchoolAlarmScheduler.ACTION_BREAK_NOTIFY -> {
                SchoolAlarmScheduler.postBreakNotification(
                    context = context,
                    prefsManager = PrefsManager(context),
                    nextStart = intent.getStringExtra(SchoolAlarmScheduler.EXTRA_SCHOOL_START).orEmpty(),
                    nextCourse = intent.getStringExtra(SchoolAlarmScheduler.EXTRA_COURSE).orEmpty(),
                    nextRoom = intent.getStringExtra(SchoolAlarmScheduler.EXTRA_ROOM).orEmpty(),
                    statusName = intent.getStringExtra(SchoolAlarmScheduler.EXTRA_STATUS_NAME).orEmpty(),
                    cancelAtMillis = intent.getLongExtra(SchoolAlarmScheduler.EXTRA_CANCEL_AT_MILLIS, 0L)
                )
            }

            SchoolAlarmScheduler.ACTION_BREAK_EXPIRE -> {
                SchoolAlarmScheduler.handleBreakExpired(context, PrefsManager(context))
            }

            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED -> {
                val prefs = PrefsManager(context)
                SchoolAlarmScheduler.syncAlarm(context, prefs)
                SchoolAlarmScheduler.syncBreakReminder(context, prefs)
            }
        }
    }
}
