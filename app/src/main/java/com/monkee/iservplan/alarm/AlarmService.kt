package com.monkee.iservplan.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.monkee.iservplan.R
import com.monkee.iservplan.data.PrefsManager

/**
 * Foreground alarm service playing alarm audio/vibration and presenting the full-screen alarm UI.
 */
class AlarmService : Service() {

    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: ACTION_START
        val schoolStart = intent?.getStringExtra(SchoolAlarmScheduler.EXTRA_SCHOOL_START).orEmpty()
        val course = intent?.getStringExtra(SchoolAlarmScheduler.EXTRA_COURSE).orEmpty()
        val room = intent?.getStringExtra(SchoolAlarmScheduler.EXTRA_ROOM).orEmpty()
        val dayName = intent?.getStringExtra(SchoolAlarmScheduler.EXTRA_DAY_NAME).orEmpty()
        val wakeTime = intent?.getStringExtra(SchoolAlarmScheduler.EXTRA_WAKE_TIME).orEmpty()

        when (action) {
            ACTION_STOP -> {
                stopPlaybackAndNotifyUi()
                SchoolAlarmScheduler.syncAlarm(applicationContext, PrefsManager(applicationContext))
                stopSelf()
                return START_NOT_STICKY
            }

            ACTION_SNOOZE -> {
                stopPlaybackAndNotifyUi()
                SchoolAlarmScheduler.scheduleSnooze(
                    context = applicationContext,
                    minutes = SNOOZE_MINUTES,
                    schoolStartTime = schoolStart,
                    firstCourse = course,
                    room = room,
                    dayName = dayName
                )
                stopSelf()
                return START_NOT_STICKY
            }

            else -> {
                ensureNotificationChannel()
                acquireWakeLock()
                val notification = buildAlarmNotification(
                    wakeTime = wakeTime,
                    schoolStart = schoolStart,
                    course = course,
                    room = room,
                    dayName = dayName
                )
                ServiceCompat.startForeground(
                    this,
                    NOTIFICATION_ID,
                    notification,
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                    } else {
                        0
                    }
                )
                startSoundAndVibration()

                // Ensure ringing screen appears even when already unlocked
                val ringIntent = Intent(this, AlarmRingingActivity::class.java).apply {
                    addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_SINGLE_TOP or
                            Intent.FLAG_ACTIVITY_CLEAR_TOP
                    )
                    putExtra(SchoolAlarmScheduler.EXTRA_WAKE_TIME, wakeTime)
                    putExtra(SchoolAlarmScheduler.EXTRA_SCHOOL_START, schoolStart)
                    putExtra(SchoolAlarmScheduler.EXTRA_COURSE, course)
                    putExtra(SchoolAlarmScheduler.EXTRA_ROOM, room)
                    putExtra(SchoolAlarmScheduler.EXTRA_DAY_NAME, dayName)
                }
                try {
                    startActivity(ringIntent)
                } catch (e: Exception) {
                    Log.w(TAG, "Direct startActivity blocked; relying on fullScreenIntent", e)
                }
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        stopPlaybackAndCleanup()
        super.onDestroy()
    }

    private fun buildAlarmNotification(
        wakeTime: String,
        schoolStart: String,
        course: String,
        room: String,
        dayName: String
    ): Notification {
        val fullScreenIntent = Intent(this, AlarmRingingActivity::class.java).apply {
            putExtra(SchoolAlarmScheduler.EXTRA_WAKE_TIME, wakeTime)
            putExtra(SchoolAlarmScheduler.EXTRA_SCHOOL_START, schoolStart)
            putExtra(SchoolAlarmScheduler.EXTRA_COURSE, course)
            putExtra(SchoolAlarmScheduler.EXTRA_ROOM, room)
            putExtra(SchoolAlarmScheduler.EXTRA_DAY_NAME, dayName)
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            this,
            5101,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, AlarmService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            5102,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(this, AlarmService::class.java).apply {
            action = ACTION_SNOOZE
            putExtra(SchoolAlarmScheduler.EXTRA_SCHOOL_START, schoolStart)
            putExtra(SchoolAlarmScheduler.EXTRA_COURSE, course)
            putExtra(SchoolAlarmScheduler.EXTRA_ROOM, room)
            putExtra(SchoolAlarmScheduler.EXTRA_DAY_NAME, dayName)
        }
        val snoozePendingIntent = PendingIntent.getService(
            this,
            5103,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (schoolStart.isNotBlank()) {
            "Schul-Wecker · Beginn $schoolStart Uhr"
        } else {
            "Schul-Wecker"
        }
        val detail = buildString {
            if (course.isNotBlank()) append(course)
            if (room.isNotBlank()) append(" · Raum $room")
        }.ifBlank { "IServPlan Wecker" }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(detail)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setContentIntent(fullScreenPendingIntent)
            .addAction(0, "Stoppen", stopPendingIntent)
            .addAction(0, "Schlummern (10m)", snoozePendingIntent)
            .build()
    }

    private fun ensureNotificationChannel() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Schul-Wecker",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Klingel-Benachrichtigungen für deinen stundenplanbasierten Wecker"
            setSound(null, null) // MediaPlayer plays via USAGE_ALARM
            enableVibration(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        manager.createNotificationChannel(channel)
    }

    private fun startSoundAndVibration() {
        if (mediaPlayer == null) {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            if (uri != null) {
                try {
                    mediaPlayer = MediaPlayer().apply {
                        setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_ALARM)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                .build()
                        )
                        setDataSource(applicationContext, uri)
                        isLooping = true
                        prepare()
                        start()
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to start alarm MediaPlayer", e)
                }
            }
        }

        val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vm.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        vibrator = vib
        if (vib.hasVibrator()) {
            vib.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 600, 400), 0))
        }
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "IServPlan:AlarmWakeLock").apply {
            acquire(10 * 60 * 1000L)
        }
    }

    private fun stopPlaybackAndNotifyUi() {
        stopPlaybackAndCleanup()
        sendBroadcast(Intent(ACTION_ALARM_DISMISSED).setPackage(packageName))
    }

    private fun stopPlaybackAndCleanup() {
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {
        }
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null

        try {
            vibrator?.cancel()
        } catch (_: Exception) {
        }
        vibrator = null

        try {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        } catch (_: Exception) {
        }
        wakeLock = null
    }

    companion object {
        private const val TAG = "IServPlanAlarm"
        private const val CHANNEL_ID = "iservplan_alarm_channel"
        private const val NOTIFICATION_ID = 4109
        private const val SNOOZE_MINUTES = 10

        const val ACTION_START = "com.monkee.iservplan.alarm.START"
        const val ACTION_STOP = "com.monkee.iservplan.alarm.STOP"
        const val ACTION_SNOOZE = "com.monkee.iservplan.alarm.SNOOZE"
        const val ACTION_ALARM_DISMISSED = "com.monkee.iservplan.alarm.DISMISSED"
    }
}
