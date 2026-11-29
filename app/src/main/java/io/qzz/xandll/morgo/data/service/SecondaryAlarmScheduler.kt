package io.qzz.xandll.morgo.data.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import io.qzz.xandll.morgo.data.receiver.AlarmReceiver
import io.qzz.xandll.morgo.domain.model.AlarmSettings
import io.qzz.xandll.morgo.domain.model.ExtraAlarmPlan
import io.qzz.xandll.morgo.domain.model.FollowUpPlan
import io.qzz.xandll.morgo.domain.model.SecondaryArmPolicy
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SecondaryAlarmScheduler @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun schedule(
        date: LocalDate,
        wake: LocalTime,
        alarm: AlarmSettings,
        subjects: List<String>,
        now: LocalDateTime = LocalDateTime.now()
    ) {
        val wakeAt = LocalDateTime.of(date, wake)
        if (FollowUpPlan.shouldSchedule(rings = true, alarm)) {
            arm(
                FollowUpPlan.at(wakeAt, alarm.followUpMinutes),
                FOLLOW_UP_CODE,
                KIND_FOLLOW_UP,
                "Zweiter Wecker",
                withSound = true,
                now = now
            )
        } else {
            cancelFollowUp()
        }
        cancelExtras()
        val due = ExtraAlarmPlan.due(wakeAt, subjects, alarm.extraAlarms).take(MAX_EXTRAS)
        due.forEachIndexed { index, item ->
            arm(
                item.at,
                EXTRA_BASE + index,
                KIND_EXTRA,
                item.alarm.label,
                item.alarm.withSound,
                // Stumme Extra-Wecker klingeln nicht und gehören nicht in die Systemwecker-Anzeige.
                alarmClock = item.alarm.withSound,
                now = now
            )
        }
    }

    fun cancelAll() {
        cancelFollowUp()
        cancelExtras()
    }

    fun onAwakeConfirmed(alarm: AlarmSettings) {
        if (FollowUpPlan.cancelWhenConfirmedAwake(alarm)) {
            cancelFollowUp()
        }
    }

    fun cancelFollowUp() {
        cancel(FOLLOW_UP_CODE, KIND_FOLLOW_UP, "", true)
    }

    private fun cancelExtras() {
        repeat(MAX_EXTRAS) { index ->
            cancel(EXTRA_BASE + index, KIND_EXTRA, "", true)
        }
    }

    private fun arm(
        at: LocalDateTime,
        requestCode: Int,
        kind: String,
        label: String,
        withSound: Boolean,
        alarmClock: Boolean = true,
        now: LocalDateTime = LocalDateTime.now()
    ) {
        val pending = pending(requestCode, kind, label, withSound)
        val decision = SecondaryArmPolicy.decide(at, now)
        if (decision != SecondaryArmPolicy.Decision.ARM) {
            // Nicht still verschlucken: ein alter Eintrag fällt weg, der Grund steht im Log.
            alarmManager.cancel(pending)
            Log.w(TAG, "Wecker $kind (Code $requestCode) übersprungen: Zeit liegt in der Vergangenheit ($decision)")
            return
        }
        val millis = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        if (alarmClock) {
            AlarmClocks.set(context, alarmManager, millis, pending)
        } else {
            try {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pending)
            } catch (e: SecurityException) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pending)
            }
        }
    }

    private fun cancel(requestCode: Int, kind: String, label: String, withSound: Boolean) {
        val pending = pending(requestCode, kind, label, withSound)
        alarmManager.cancel(pending)
    }

    private fun pending(requestCode: Int, kind: String, label: String, withSound: Boolean): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra(EXTRA_KIND, kind)
            putExtra(EXTRA_LABEL, label)
            putExtra(EXTRA_SOUND, withSound)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        const val TAG = "SecondaryAlarm"
        const val EXTRA_KIND = "alarm_kind"
        const val EXTRA_LABEL = "alarm_label"
        const val EXTRA_SOUND = "alarm_sound"
        const val KIND_MAIN = "main"
        const val KIND_FOLLOW_UP = "follow_up"
        const val KIND_EXTRA = "extra"
        private const val FOLLOW_UP_CODE = 1002
        private const val EXTRA_BASE = 4100
        private const val MAX_EXTRAS = 16
    }
}
