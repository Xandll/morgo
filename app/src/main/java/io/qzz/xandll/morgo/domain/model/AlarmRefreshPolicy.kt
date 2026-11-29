package io.qzz.xandll.morgo.domain.model

/**
 * Wann der Wecker für morgen neu berechnet werden muss.
 * Die Weckzeit hängt auch von Vorbereitung, Fußweg und Stationen ab.
 * Zugangsdaten zählen nicht: Beim Tippen würde sonst jede Eingabe eine Anmeldung auslösen.
 */
object AlarmRefreshPolicy {
    fun needed(previous: AppSettings, next: AppSettings): Boolean {
        return previous.alarm != next.alarm ||
            previous.train != next.train ||
            previous.homeAssistant.preWake != next.homeAssistant.preWake
    }
}
