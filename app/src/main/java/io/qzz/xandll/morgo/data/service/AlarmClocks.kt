package io.qzz.xandll.morgo.data.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import io.qzz.xandll.morgo.presentation.MainActivity

/**
 * Gemeinsame Planung als echter Android-Wecker (`setAlarmClock`).
 *
 * Nur so liefert `AlarmManager.getNextAlarmClock()` den Eintrag, den Statusleiste,
 * Sperrbildschirm und die Pixel Watch als „nächster Wecker“ anzeigen.
 */
object AlarmClocks {
    /** Eigener Request-Code für das Antippen in Statusleiste/Uhr; nie gleich einem Auslöse-Code. */
    const val SHOW_REQUEST_CODE = 1003

    /** Öffnet beim Antippen die App, löst aber nichts aus. */
    fun showIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        return PendingIntent.getActivity(
            context,
            SHOW_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    /**
     * Plant [operation] als Systemwecker. Ohne Erlaubnis wird so exakt wie möglich
     * weitergeplant, damit der Wecker trotzdem klingelt (dann ohne Uhr/Statussymbol).
     */
    fun set(context: Context, alarmManager: AlarmManager, millis: Long, operation: PendingIntent) {
        try {
            alarmManager.setAlarmClock(AlarmManager.AlarmClockInfo(millis, showIntent(context)), operation)
        } catch (e: SecurityException) {
            try {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, operation)
            } catch (e: SecurityException) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, operation)
            }
        }
    }

    /** Ab Android 12 kann die Erlaubnis für exakte Wecker fehlen. */
    fun exactMissing(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return false
        val manager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
        return !manager.canScheduleExactAlarms()
    }

    fun settingsIntent(context: Context): Intent {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
        }
        return intent.setData(Uri.parse("package:${context.packageName}"))
    }
}
