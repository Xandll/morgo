package io.qzz.xandll.morgo.domain

import io.qzz.xandll.morgo.domain.model.AlarmPlan
import io.qzz.xandll.morgo.domain.model.NextWakeDate
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NextWakeDateTest {
    private val monday = LocalDate.of(2026, 11, 23)
    private val tuesday = monday.plusDays(1)

    private fun plan(rings: Boolean = true, time: LocalTime = LocalTime.of(6, 30)) = AlarmPlan(
        alarmTime = time,
        reason = "Beispiel",
        firstLesson = null,
        trainConnection = null,
        rings = rings
    )

    private fun at(h: Int, m: Int) = LocalDateTime.of(monday, LocalTime.of(h, m))

    @Test
    fun `half past midnight with a 06-30 alarm today means today`() = runTest {
        val wake = NextWakeDate.find(at(0, 30)) { plan() }
        assertEquals(monday, wake.date)
    }

    @Test
    fun `after the alarm time the next day is chosen`() = runTest {
        assertEquals(tuesday, NextWakeDate.find(at(8, 0)) { plan() }.date)
    }

    @Test
    fun `evening means tomorrow`() = runTest {
        assertEquals(tuesday, NextWakeDate.find(at(21, 0)) { plan() }.date)
    }

    @Test
    fun `exactly at the alarm time today is already over`() = runTest {
        assertEquals(tuesday, NextWakeDate.find(at(6, 30)) { plan() }.date)
    }

    @Test
    fun `no alarm today but tomorrow means tomorrow`() = runTest {
        val wake = NextWakeDate.find(at(0, 30)) { date -> if (date == monday) plan(rings = false) else plan() }
        assertEquals(tuesday, wake.date)
    }

    @Test
    fun `disabled alarm today is skipped`() = runTest {
        val wake = NextWakeDate.find(at(0, 30)) { date -> if (date == monday) null else plan() }
        assertEquals(tuesday, wake.date)
    }

    @Test
    fun `days without alarm are skipped`() = runTest {
        val wednesday = monday.plusDays(2)
        val wake = NextWakeDate.find(at(21, 0)) { date -> if (date == wednesday) plan() else plan(rings = false) }
        assertEquals(wednesday, wake.date)
    }

    @Test
    fun `nothing in the horizon falls back to tomorrow with its plan`() = runTest {
        val wake = NextWakeDate.find(at(21, 0)) { null }
        assertEquals(tuesday, wake.date)
        assertNull(wake.plan)
    }

    @Test
    fun `after a ring today is excluded even if the recalculated time is later`() = runTest {
        val wake = NextWakeDate.find(at(6, 31), includeToday = false) { plan(time = LocalTime.of(6, 45)) }
        assertEquals(tuesday, wake.date)
    }

    @Test
    fun `a pinned day override is kept although it does not ring`() = runTest {
        val wake = NextWakeDate.find(at(21, 0), pinned = { it == tuesday }) { date ->
            if (date == tuesday) plan(rings = false) else plan()
        }
        assertEquals(tuesday, wake.date)
        assertEquals(false, wake.plan?.rings)
    }
}
