package io.qzz.xandll.morgo.domain.model

import java.time.LocalDate
import java.time.LocalDateTime

/** Der nächste Wecktag samt Plan. [plan] ist null, wenn der Wecker ausgeschaltet ist. */
data class NextWake(val date: LocalDate, val plan: AlarmPlan?)

/**
 * Bestimmt den nächsten fälligen Wecktag.
 *
 * Heute zählt nur, wenn die Weckzeit noch in der Zukunft liegt. Danach wird Tag für Tag
 * der erste mit läutendem Wecker genommen (der Plan kommt vom Use Case, hier nur als Funktion).
 * Ohne Treffer im Horizont gilt morgen mit seinem Plan, damit „morgen läutet nichts“ sichtbar bleibt.
 */
object NextWakeDate {
    const val HORIZON_DAYS = 7

    /**
     * @param now aktuelle lokale Zeit; Aufrufer nutzen die System-Zeitzone.
     * @param includeToday false direkt nach dem Klingeln: eine neu berechnete, spätere
     *   Weckzeit von heute darf nicht noch einmal läuten.
     * @param pinned Tage mit ausdrücklicher Einstellung (Tages-Override). Sie bleiben der
     *   Wecktag, auch wenn dort nichts läutet.
     */
    suspend fun find(
        now: LocalDateTime,
        includeToday: Boolean = true,
        pinned: (LocalDate) -> Boolean = { false },
        planFor: suspend (LocalDate) -> AlarmPlan?
    ): NextWake {
        val today = now.toLocalDate()
        val first = if (includeToday) 0 else 1
        var tomorrowPlan: AlarmPlan? = null
        var tomorrowKnown = false
        for (offset in first..HORIZON_DAYS) {
            val date = today.plusDays(offset.toLong())
            val plan = planFor(date)
            if (offset == 1) {
                tomorrowPlan = plan
                tomorrowKnown = true
            }
            val relevant = plan?.rings == true || pinned(date)
            if (!relevant || plan == null) continue
            if (offset == 0 && !LocalDateTime.of(date, plan.alarmTime).isAfter(now)) continue
            return NextWake(date, plan)
        }
        val tomorrow = today.plusDays(1)
        return NextWake(tomorrow, if (tomorrowKnown) tomorrowPlan else planFor(tomorrow))
    }
}
