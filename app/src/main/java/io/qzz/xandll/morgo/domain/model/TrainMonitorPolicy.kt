package io.qzz.xandll.morgo.domain.model

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** Wann der Zugmonitor läuft und wann ein Hinweis neu ist. Reine Funktionen. */
object TrainMonitorPolicy {
    private val EARLIEST_START: LocalTime = LocalTime.of(5, 0)
    private const val START_LEAD_MINUTES = 30L

    data class NoticeDecision(val notify: Boolean, val storedKey: String?)

    private fun alarmAt(wake: NextWake): LocalDateTime? =
        wake.plan?.takeIf { it.rings }?.let { LocalDateTime.of(wake.date, it.alarmTime) }

    /** Echtzeit-Verspätungen gibt es nur für heute und nur bis zur Weckzeit. */
    fun isLive(now: LocalDateTime, wake: NextWake): Boolean {
        val at = alarmAt(wake) ?: return false
        return wake.date == now.toLocalDate() && now.isBefore(at)
    }

    /** Start erst ab 05:00 und mindestens 30 Minuten vor dem Wecker. */
    fun mayStart(now: LocalDateTime, wake: NextWake): Boolean {
        if (!isLive(now, wake)) return false
        val at = alarmAt(wake) ?: return false
        return now.toLocalTime().isAfter(EARLIEST_START) && now.isBefore(at.minusMinutes(START_LEAD_MINUTES))
    }

    fun noticeKey(date: LocalDate, newWakeTime: LocalTime?, reason: String, message: String): String =
        listOf(date, newWakeTime ?: "-", reason, message).joinToString("|")

    /** [currentKey] = null heißt: Plan B entfällt, der Zustand wird zurückgesetzt. */
    fun decideNotice(previousKey: String?, currentKey: String?): NoticeDecision {
        if (currentKey == null) return NoticeDecision(false, null)
        return NoticeDecision(currentKey != previousKey, currentKey)
    }
}
