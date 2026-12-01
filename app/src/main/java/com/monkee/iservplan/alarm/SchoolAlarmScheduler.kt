package com.monkee.iservplan.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.AlarmClock
import android.provider.Settings
import android.util.Log
import com.monkee.iservplan.MainActivity
import com.monkee.iservplan.data.PlanParser
import com.monkee.iservplan.data.PrefsManager
import com.monkee.iservplan.model.Lesson
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Schedules, updates, and cancels the single dynamic IServPlan school alarm via AlarmManager.setAlarmClock.
 */
object SchoolAlarmScheduler {

    private const val TAG = "IServPlanAlarm"
    private const val REQUEST_CODE_ALARM = 4101
    private const val REQUEST_CODE_SHOW = 4102

    const val ACTION_ALARM_TRIGGER = "com.monkee.iservplan.alarm.TRIGGER"
    const val EXTRA_SCHOOL_START = "extra_school_start"
    const val EXTRA_COURSE = "extra_course"
    const val EXTRA_ROOM = "extra_room"
    const val EXTRA_DAY_NAME = "extra_day_name"
    const val EXTRA_WAKE_TIME = "extra_wake_time"

    sealed interface AlarmSyncState {
        data object Disabled : AlarmSyncState
        data object NoUpcomingLesson : AlarmSyncState
        data class NeedsExactAlarmPermission(val plan: PlanParser.WakeAlarmPlan) : AlarmSyncState
        data class Scheduled(val plan: PlanParser.WakeAlarmPlan) : AlarmSyncState
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return alarmManager.canScheduleExactAlarms()
    }

    fun buildExactAlarmSettingsIntent(context: Context): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:${context.packageName}")
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
            }
        }
    }

    /**
     * Re-evaluates the cached or supplied schedule and keeps a single exact alarm up to date.
     */
    fun syncAlarm(
        context: Context,
        prefsManager: PrefsManager,
        lessonsOverride: List<Lesson>? = null,
        now: LocalDateTime = LocalDateTime.now()
    ): AlarmSyncState {
        val lessons = lessonsOverride ?: prefsManager.getCachedWeeklyLessons()
        if (!prefsManager.alarmEnabled) {
            cancelAlarm(context)
            return AlarmSyncState.Disabled
        }

        val plan = PlanParser.calculateNextWakeAlarm(
            lessons = lessons,
            leadMinutes = prefsManager.alarmLeadMinutes,
            now = now
        )
        if (plan == null) {
            cancelAlarm(context)
            return AlarmSyncState.NoUpcomingLesson
        }

        if (!canScheduleExactAlarms(context)) {
            cancelAlarm(context)
            return AlarmSyncState.NeedsExactAlarmPermission(plan)
        }

        scheduleExactAlarmClock(
            context = context,
            triggerAtMillis = plan.wakeEpochMillis,
            wakeTimeText = plan.wakeTimeText,
            schoolStartTime = plan.schoolStartTime,
            firstCourse = plan.firstCourse,
            room = plan.room,
            dayName = plan.dayName
        )

        Log.i(
            TAG,
            "Scheduled school alarm for ${plan.dayName} ${plan.wakeTimeText} " +
                "(school start ${plan.schoolStartTime}, course=${plan.firstCourse})"
        )
        return AlarmSyncState.Scheduled(plan)
    }

    fun scheduleSnooze(
        context: Context,
        minutes: Int,
        schoolStartTime: String,
        firstCourse: String,
        room: String,
        dayName: String
    ) {
        if (!canScheduleExactAlarms(context)) return
        val triggerMillis = System.currentTimeMillis() + minutes * 60_000L
        val wakeTime = LocalDateTime.ofInstant(
            Instant.ofEpochMilli(triggerMillis),
            ZoneId.systemDefault()
        ).format(DateTimeFormatter.ofPattern("HH:mm"))

        scheduleExactAlarmClock(
            context = context,
            triggerAtMillis = triggerMillis,
            wakeTimeText = wakeTime,
            schoolStartTime = schoolStartTime,
            firstCourse = firstCourse,
            room = room,
            dayName = dayName
        )
        Log.i(TAG, "Scheduled snooze alarm for $wakeTime (+$minutes min)")
    }

    fun cancelAlarm(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val triggerIntent = buildTriggerPendingIntent(
            context = context,
            wakeTimeText = "",
            schoolStartTime = "",
            firstCourse = "",
            room = "",
            dayName = "",
            flags = PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (triggerIntent != null) {
            alarmManager.cancel(triggerIntent)
            triggerIntent.cancel()
            Log.i(TAG, "Cancelled scheduled school alarm")
        }
    }

    fun buildSystemClockIntent(plan: PlanParser.WakeAlarmPlan): Intent {
        return Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, plan.wakeDateTime.hour)
            putExtra(AlarmClock.EXTRA_MINUTES, plan.wakeDateTime.minute)
            putExtra(
                AlarmClock.EXTRA_MESSAGE,
                "Schulbeginn ${plan.schoolStartTime} (${plan.firstCourse})"
            )
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
        }
    }

    private fun scheduleExactAlarmClock(
        context: Context,
        triggerAtMillis: Long,
        wakeTimeText: String,
        schoolStartTime: String,
        firstCourse: String,
        room: String,
        dayName: String
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val showIntent = PendingIntent.getActivity(
            context,
            REQUEST_CODE_SHOW,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val triggerIntent = buildTriggerPendingIntent(
            context = context,
            wakeTimeText = wakeTimeText,
            schoolStartTime = schoolStartTime,
            firstCourse = firstCourse,
            room = room,
            dayName = dayName,
            flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        ) ?: return

        alarmManager.setAlarmClock(
            AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent),
            triggerIntent
        )
    }

    private fun buildTriggerPendingIntent(
        context: Context,
        wakeTimeText: String,
        schoolStartTime: String,
        firstCourse: String,
        room: String,
        dayName: String,
        flags: Int
    ): PendingIntent? {
        val intent = Intent(context, SchoolAlarmReceiver::class.java).apply {
            action = ACTION_ALARM_TRIGGER
            putExtra(EXTRA_WAKE_TIME, wakeTimeText)
            putExtra(EXTRA_SCHOOL_START, schoolStartTime)
            putExtra(EXTRA_COURSE, firstCourse)
            putExtra(EXTRA_ROOM, room)
            putExtra(EXTRA_DAY_NAME, dayName)
        }
        return PendingIntent.getBroadcast(context, REQUEST_CODE_ALARM, intent, flags)
    }
}
