package io.qzz.xandll.morgo.domain.model

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.TextStyle
import java.util.Locale

/**
 * Bezeichnung des Wecktags für Texte. „morgen“ steht nur, wenn der Tag wirklich
 * der nächste Kalendertag ist; sonst der Wochentag.
 */
object DayLabel {
    /** „heute“, „morgen“ oder der Wochentag, z. B. „Montag“. */
    fun short(date: LocalDate, today: LocalDate = LocalDate.now()): String = when (date) {
        today -> "heute"
        today.plusDays(1) -> "morgen"
        else -> date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.GERMAN)
    }

    /** Wie [short], aber am Satzanfang bzw. auf Buttons groß geschrieben. */
    fun capitalized(date: LocalDate, today: LocalDate = LocalDate.now()): String =
        short(date, today).replaceFirstChar { it.uppercase() }

    /** „heute“, „morgen“ oder „am Montag“. */
    fun at(date: LocalDate, today: LocalDate = LocalDate.now()): String {
        val s = short(date, today)
        return if (date == today || date == today.plusDays(1)) s else "am $s"
    }
}

/** Text unter der Weckzeit. Ist die Zeit vorbei, steht das da, nicht dauerhaft „Gleich“. */
object CountdownText {
    fun label(now: LocalDateTime, alarm: LocalDateTime): String {
        val minutes = java.time.Duration.between(now, alarm).toMinutes()
        return when {
            minutes < -59 -> "Weckzeit vorbei"
            minutes < 0 -> "Weckzeit vor ${-minutes} Min. vorbei"
            minutes == 0L && now.isBefore(alarm) -> "in weniger als einer Minute"
            minutes == 0L -> "Jetzt"
            minutes < 60 -> "in $minutes Minuten"
            else -> "in ${minutes / 60} Std. ${minutes % 60} Min."
        }
    }
}
