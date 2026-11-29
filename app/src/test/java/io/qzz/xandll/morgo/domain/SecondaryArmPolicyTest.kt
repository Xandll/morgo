package io.qzz.xandll.morgo.domain

import io.qzz.xandll.morgo.domain.model.SecondaryArmPolicy
import io.qzz.xandll.morgo.domain.model.SecondaryArmPolicy.Decision
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Regel: Nur Zeiten in der Zukunft werden geplant. Alles andere wird übersprungen und im Log
 * vermerkt. Es gibt kein automatisches „+1 Tag“, weil Extra- und Nachwecker am Wecktag hängen.
 */
class SecondaryArmPolicyTest {
    private val now = LocalDateTime.of(2026, 11, 23, 6, 30, 0)

    @Test
    fun `future times are armed`() {
        assertEquals(Decision.ARM, SecondaryArmPolicy.decide(now.plusMinutes(5), now))
        assertEquals(Decision.ARM, SecondaryArmPolicy.decide(now.plusSeconds(1), now))
    }

    @Test
    fun `times a few seconds in the past are skipped and not fired late`() {
        assertEquals(Decision.SKIP_JUST_PASSED, SecondaryArmPolicy.decide(now, now))
        assertEquals(Decision.SKIP_JUST_PASSED, SecondaryArmPolicy.decide(now.minusSeconds(30), now))
    }

    @Test
    fun `times clearly in the past are skipped and never moved to the next day`() {
        assertEquals(Decision.SKIP_PAST, SecondaryArmPolicy.decide(now.minusMinutes(10), now))
        assertEquals(Decision.SKIP_PAST, SecondaryArmPolicy.decide(now.minusDays(1), now))
    }
}
