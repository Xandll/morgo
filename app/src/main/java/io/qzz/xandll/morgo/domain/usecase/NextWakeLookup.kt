package io.qzz.xandll.morgo.domain.usecase

import io.qzz.xandll.morgo.domain.model.AppSettings
import io.qzz.xandll.morgo.domain.model.NextWake
import io.qzz.xandll.morgo.domain.model.NextWakeDate
import java.time.LocalDateTime

/**
 * Nächster Wecktag mit dem echten Use Case. Tage mit Tages-Override bleiben der Wecktag.
 * Die Zeit kommt aus der System-Zeitzone, solange der Aufrufer nichts anderes übergibt.
 */
suspend fun CalculateAlarmTimeUseCase.nextWake(
    settings: AppSettings,
    now: LocalDateTime = LocalDateTime.now(),
    includeToday: Boolean = true
): NextWake = NextWakeDate.find(
    now = now,
    includeToday = includeToday,
    pinned = { settings.alarm.overrideFor(it) != null }
) { date -> execute(date, settings).getOrNull() }
