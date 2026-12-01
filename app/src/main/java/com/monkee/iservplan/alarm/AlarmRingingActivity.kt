package com.monkee.iservplan.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AlarmOff
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.monkee.iservplan.ui.components.AppStatusPill
import com.monkee.iservplan.ui.theme.*
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/**
 * Full-screen alarm activity shown over lockscreen when the scheduled school alarm rings.
 */
class AlarmRingingActivity : ComponentActivity() {

    private val dismissReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            finish()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureLockScreenDisplay()

        ContextCompat.registerReceiver(
            this,
            dismissReceiver,
            IntentFilter(AlarmService.ACTION_ALARM_DISMISSED),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )

        val wakeTime = intent.getStringExtra(SchoolAlarmScheduler.EXTRA_WAKE_TIME)
            ?.ifBlank { null }
            ?: LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))
        val schoolStart = intent.getStringExtra(SchoolAlarmScheduler.EXTRA_SCHOOL_START).orEmpty()
        val course = intent.getStringExtra(SchoolAlarmScheduler.EXTRA_COURSE).orEmpty()
        val room = intent.getStringExtra(SchoolAlarmScheduler.EXTRA_ROOM).orEmpty()
        val dayName = intent.getStringExtra(SchoolAlarmScheduler.EXTRA_DAY_NAME).orEmpty()

        setContent {
            IServPlanTheme(darkTheme = isSystemInDarkTheme()) {
                AlarmRingingScreen(
                    wakeTime = wakeTime,
                    schoolStart = schoolStart,
                    course = course,
                    room = room,
                    dayName = dayName,
                    onStop = {
                        startService(
                            Intent(this, AlarmService::class.java).apply {
                                action = AlarmService.ACTION_STOP
                            }
                        )
                        finish()
                    },
                    onSnooze = {
                        startService(
                            Intent(this, AlarmService::class.java).apply {
                                action = AlarmService.ACTION_SNOOZE
                                putExtra(SchoolAlarmScheduler.EXTRA_SCHOOL_START, schoolStart)
                                putExtra(SchoolAlarmScheduler.EXTRA_COURSE, course)
                                putExtra(SchoolAlarmScheduler.EXTRA_ROOM, room)
                                putExtra(SchoolAlarmScheduler.EXTRA_DAY_NAME, dayName)
                            }
                        )
                        finish()
                    }
                )
            }
        }
    }

    override fun onDestroy() {
        try {
            unregisterReceiver(dismissReceiver)
        } catch (_: Exception) {
        }
        super.onDestroy()
    }

    private fun configureLockScreenDisplay() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }
}

@Composable
private fun AlarmRingingScreen(
    wakeTime: String,
    schoolStart: String,
    course: String,
    room: String,
    dayName: String,
    onStop: () -> Unit,
    onSnooze: () -> Unit
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(AppSpacing.xxl),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier.widthIn(max = AppSizes.maxContentWidth).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Alarm,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(40.dp)
                    )
                }

                Spacer(modifier = Modifier.height(AppSpacing.xl))

                if (dayName.isNotBlank()) {
                    AppStatusPill(
                        label = "$dayName · Schul-Wecker",
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(AppSpacing.md))
                }

                Text(
                    text = "$wakeTime Uhr",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(AppSpacing.sm))

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(AppRadius.lg),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(AppSizes.borderThin, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(AppSpacing.lg),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.xxs)
                    ) {
                        Text(
                            text = if (schoolStart.isNotBlank()) {
                                "Unterrichtsbeginn um $schoolStart Uhr"
                            } else {
                                "Zeit für die Schule"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center
                        )
                        if (course.isNotBlank() || room.isNotBlank()) {
                            val sub = buildList {
                                if (course.isNotBlank()) add(course)
                                if (room.isNotBlank()) add("Raum $room")
                            }.joinToString(" · ")
                            Text(
                                text = sub,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(AppSpacing.xxl))

                Button(
                    onClick = onStop,
                    shape = RoundedCornerShape(AppRadius.md),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(AppSizes.buttonHeight)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AlarmOff,
                        contentDescription = null,
                        modifier = Modifier.size(AppSizes.iconMedium)
                    )
                    Spacer(modifier = Modifier.width(AppSpacing.sm))
                    Text(
                        text = "Wecker stoppen",
                        style = MaterialTheme.typography.titleSmall
                    )
                }

                Spacer(modifier = Modifier.height(AppSpacing.md))

                OutlinedButton(
                    onClick = onSnooze,
                    shape = RoundedCornerShape(AppRadius.md),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(AppSizes.buttonHeight)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Snooze,
                        contentDescription = null,
                        modifier = Modifier.size(AppSizes.iconMedium)
                    )
                    Spacer(modifier = Modifier.width(AppSpacing.sm))
                    Text(
                        text = "10 Min. schlummern",
                        style = MaterialTheme.typography.titleSmall
                    )
                }
            }
        }
    }
}
