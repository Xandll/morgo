package io.qzz.xandll.morgo.domain

import io.qzz.xandll.morgo.domain.model.CountdownText
import io.qzz.xandll.morgo.domain.model.DayLabel
import java.time.LocalDate
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class DayLabelTest {
    private val friday = LocalDate.of(2026, 11, 27)

    @Test fun `next calendar day is morgen`() {
        assertEquals("morgen", DayLabel.short(friday.plusDays(1), friday))
        assertEquals("Morgen", DayLabel.capitalized(friday.plusDays(1), friday))
        assertEquals("morgen", DayLabel.at(friday.plusDays(1), friday))
    }

    @Test fun `same day is heute`() {
        assertEquals("heute", DayLabel.short(friday, friday))
    }

    @Test fun `later day names the weekday`() {
        val monday = friday.plusDays(3)
        assertEquals("Montag", DayLabel.short(monday, friday))
        assertEquals("Montag", DayLabel.capitalized(monday, friday))
        assertEquals("am Montag", DayLabel.at(monday, friday))
    }

    private val alarm = LocalDateTime.of(2026, 11, 30, 6, 30)

    @Test fun `countdown before alarm`() {
        assertEquals("in 30 Minuten", CountdownText.label(alarm.minusMinutes(30), alarm))
        assertEquals("in 2 Std. 5 Min.", CountdownText.label(alarm.minusMinutes(125), alarm))
        assertEquals("in weniger als einer Minute", CountdownText.label(alarm.minusSeconds(20), alarm))
    }

    @Test fun `countdown after alarm never says Gleich`() {
        val late = listOf(
            CountdownText.label(alarm.plusSeconds(10), alarm),
            CountdownText.label(alarm.plusMinutes(5), alarm),
            CountdownText.label(alarm.plusHours(3), alarm)
        )
        late.forEach { assertFalse(it, it.contains("Gleich")) }
        assertEquals("Weckzeit vor 5 Min. vorbei", late[1])
        assertEquals("Weckzeit vorbei", late[2])
    }
}
