package io.qzz.xandll.morgo.domain.model

import java.time.Duration
import java.time.LocalDateTime

/**
 * Regel für Nach- und Extra-Wecker: Nur Zeiten in der Zukunft werden geplant.
 * Alles andere wird übersprungen (der Aufrufer loggt es und löscht einen alten Eintrag).
 * Kein automatisches „+1 Tag“: Diese Wecker hängen am Wecktag und sollen am Folgetag
 * ohne Unterricht nicht plötzlich klingeln. Auch knapp Verpasstes wird nicht nachträglich ausgelöst.
 */
object SecondaryArmPolicy {
    private val JUST_PASSED: Duration = Duration.ofMinutes(1)

    enum class Decision { ARM, SKIP_JUST_PASSED, SKIP_PAST }

    fun decide(at: LocalDateTime, now: LocalDateTime): Decision = when {
        at.isAfter(now) -> Decision.ARM
        Duration.between(at, now) <= JUST_PASSED -> Decision.SKIP_JUST_PASSED
        else -> Decision.SKIP_PAST
    }
}
