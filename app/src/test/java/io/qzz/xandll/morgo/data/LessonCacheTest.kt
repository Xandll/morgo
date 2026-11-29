package io.qzz.xandll.morgo.data

import io.qzz.xandll.morgo.data.repository.LessonCache
import io.qzz.xandll.morgo.domain.model.Lesson
import io.qzz.xandll.morgo.domain.model.LessonStatus
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LessonCacheTest {

    private fun lesson(date: LocalDate) = Lesson(
        date = date,
        startTime = LocalTime.of(8, 0),
        endTime = LocalTime.of(8, 50),
        subject = "Mathe",
        teacher = "Frau Beispiel",
        room = "101",
        status = LessonStatus.REGULAR
    )

    @Test
    fun `a holiday monday does not wipe the monday fallback`() {
        val cache = LessonCache(MemoryPrefs())
        val normalMonday = LocalDate.of(2025, 3, 3)
        val holidayMonday = LocalDate.of(2025, 3, 10)
        val unknownMonday = LocalDate.of(2025, 3, 17)

        cache.save(normalMonday, listOf(lesson(normalMonday)))
        cache.save(holidayMonday, emptyList())

        assertEquals(emptyList<Lesson>(), cache.read(holidayMonday))
        val fallback = cache.read(unknownMonday)
        assertEquals(1, fallback?.size)
        assertEquals(unknownMonday, fallback?.first()?.date)
    }

    @Test
    fun `an empty day alone creates no weekday fallback`() {
        val cache = LessonCache(MemoryPrefs())
        cache.save(LocalDate.of(2025, 3, 10), emptyList())
        assertNull(cache.read(LocalDate.of(2025, 3, 17)))
    }
}
