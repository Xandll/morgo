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

    /** Nach Stopp/Wach des Hauptweckers den Folgetag planen. Snooze, Test und Nebenwecker nicht. */
    fun afterRing(action: String?, kind: String?, stopAction: String, awakeAction: String, mainKind: String): Boolean {
        val stopped = action == stopAction || action == awakeAction
        return stopped && (kind ?: mainKind) == mainKind
    }
}
