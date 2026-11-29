package io.qzz.xandll.morgo.domain

import io.qzz.xandll.morgo.domain.model.AlarmPlan
import io.qzz.xandll.morgo.domain.model.NextWake
import io.qzz.xandll.morgo.domain.model.TrainMonitorPolicy
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TrainMonitorPolicyTest {
    private val today = LocalDate.of(2026, 11, 23)

    private fun wake(date: LocalDate, rings: Boolean = true, time: LocalTime = LocalTime.of(7, 0)) =
        NextWake(date, AlarmPlan(time, "Beispiel", null, null, rings = rings))

    private fun now(h: Int, m: Int) = LocalDateTime.of(today, LocalTime.of(h, m))

    @Test
    fun `live only while the wake day is today and the alarm is still ahead`() {
        assertTrue(TrainMonitorPolicy.isLive(now(5, 30), wake(today)))
        assertFalse(TrainMonitorPolicy.isLive(now(21, 0), wake(today.plusDays(1))))
        assertFalse(TrainMonitorPolicy.isLive(now(7, 0), wake(today)))
        assertFalse(TrainMonitorPolicy.isLive(now(7, 5), wake(today)))
        assertFalse(TrainMonitorPolicy.isLive(now(5, 30), wake(today, rings = false)))
        assertFalse(TrainMonitorPolicy.isLive(now(5, 30), NextWake(today, null)))
    }

    @Test
    fun `start window is after 05-00 and 30 minutes before the alarm on the wake day`() {
        assertTrue(TrainMonitorPolicy.mayStart(now(5, 30), wake(today)))
        assertFalse(TrainMonitorPolicy.mayStart(now(4, 0), wake(today)))
        assertFalse(TrainMonitorPolicy.mayStart(now(6, 45), wake(today)))
        // Abends ist die Weckzeit von morgen kein Grund, schon jetzt zu überwachen.
        assertFalse(TrainMonitorPolicy.mayStart(now(21, 0), wake(today.plusDays(1), time = LocalTime.of(23, 0))))
        assertFalse(TrainMonitorPolicy.mayStart(now(5, 30), wake(today.plusDays(1))))
    }

    private fun key(time: LocalTime?, message: String = "Zug fällt aus") =
        TrainMonitorPolicy.noticeKey(today, time, "CANCELLED", message)

    @Test
    fun `same plan b is announced only once`() {
        val first = TrainMonitorPolicy.decideNotice(null, key(LocalTime.of(6, 0)))
        assertTrue(first.notify)
        val second = TrainMonitorPolicy.decideNotice(first.storedKey, key(LocalTime.of(6, 0)))
        assertFalse(second.notify)
        assertEquals(first.storedKey, second.storedKey)
    }

    @Test
    fun `a different plan b is announced again`() {
        val first = TrainMonitorPolicy.decideNotice(null, key(LocalTime.of(6, 0)))
        val changed = TrainMonitorPolicy.decideNotice(first.storedKey, key(LocalTime.of(5, 45)))
        assertTrue(changed.notify)
        assertNotEquals(first.storedKey, changed.storedKey)
    }

    @Test
    fun `state resets when plan b is gone`() {
        val first = TrainMonitorPolicy.decideNotice(null, key(LocalTime.of(6, 0)))
        val gone = TrainMonitorPolicy.decideNotice(first.storedKey, null)
        assertFalse(gone.notify)
        assertNull(gone.storedKey)
        assertTrue(TrainMonitorPolicy.decideNotice(gone.storedKey, key(LocalTime.of(6, 0))).notify)
    }
}
