# Changelog

## 1.7.0 (2026-11-30)

- Home Screen überarbeitet: große Weckzeit mit Countdown im Hero-Bereich, Hinweise mit Icons, Zugkarte mit klarer Statusfarbe (pünktlich, verspätet, fällt aus) in Hell und Dunkel, abgerundete Karten. Bei Dynamic Color folgt der Hero den Systemfarben.
- Der Hero auf Home ist einfarbig, ohne Sonnenaufgang-Verlauf (Surface-Fläche, bei Dynamic Color primaryContainer).
- Statt pauschal „morgen“ steht der tatsächliche Wecktag (z. B. „Montag“), wenn er nicht der nächste Kalendertag ist.
- Der Countdown zeigt nach der Weckzeit „Weckzeit vorbei“ statt dauerhaft „Gleich“.

## 1.6.9

- Der Stundenplan-Cache überschreibt den Wochentags-Ersatz nicht mehr mit einem freien Tag (Ferien, Feiertag). Sonst blieb der Wecker offline an einem späteren Montag aus.
- WebUntis-Anmeldungen laufen nacheinander. Parallele Abfragen (Home, Einstellungen, Hintergrund) meldeten sich gegenseitig ab.
- Netzwerk-Abfragen reichen einen Abbruch weiter, statt ihn als Fehler zurückzugeben.
- Home lädt die Morgenkarte beim Zurückkehren neu (Einstellungen, App im Hintergrund, nach Mitternacht). Ein älterer Ladevorgang überschreibt keinen neueren mehr.
- Vorbereitung, Fußweg und Stationen berechnen den Wecker für morgen neu.
- Das Statusleisten-Icon der Benachrichtigungen ist größer: eigenes 24-dp-Icon statt des 108-dp-Launcher-Layers, der nur als winziger Klecks erschien.
- Der Update-Dialog verschwindet, sobald die angebotene Version installiert ist.
- Extra-Wecker: Ein Backslash im Namen verdoppelte sich bei jedem Speichern.
- Der Abend-Check plant den nächsten Abend vor den Netzwerkabfragen, damit die Kette nicht abreißt.
- Der Wecker-Bildschirm schließt auch dann, wenn der Bildschirm zwischendurch aus war.
- Nach Stopp oder „Ich bin wach“ und im Abend-Check wird der nächste Wecktag neu geplant. Bisher fehlte der Wecker bis zum nächsten Neustart oder Einstellungswechsel.
- Der Wecktag ist der nächste fällige Tag, nicht stur morgen. Ein Neuplanen nach Mitternacht überschreibt den Wecker von heute nicht mehr; Tage ohne Wecker werden übersprungen.
- Der Zug-Monitor prüft nur am Wecktag selbst, endet bei der Weckzeit und meldet denselben Plan B nicht alle 15 Minuten neu.
- Nach- und Extra-Wecker mit Zeit in der Vergangenheit werden nicht mehr stillschweigend verworfen, sondern ins Log geschrieben (und nie auf den Folgetag verschoben).
- Der Wecker erscheint als Android-Wecker: „Nächster Wecker“ in Statusleiste, Sperrbildschirm und auf der Uhr.

## 1.6.8

- Der Abstand zwischen den Licht-Schritten kann unter einer Sekunde liegen. In den Sekunden geht es in Zehntelschritten bis 0, zum Beispiel 0,3 s. 0 lässt die Schritte direkt nacheinander laufen. Gespeicherte Sekunden und Minuten bleiben gleich lang.

## 1.6.7

- Zugwahl: Ein bevorzugter Zug der Stunde (z. B. 07:04 R 3) gilt jetzt auch für die Zugkarte und den Live-Check. Bisher wurde er ignoriert, die Suche startete zwei Stunden vor der Stunde und las nur drei Verbindungen – so erschien ein Zug, der vor dem Wecken abfuhr. Es wird ab dem bevorzugten Zug gesucht und bei Bedarf nachgeladen; Züge vor Weckzeit plus Vorbereitung zählen nie. Ohne Wunschzug gilt der letzte Zug, der noch rechtzeitig ankommt.
- Licht aus beim Losgehen erscheint nur, wenn es nach der Weckzeit liegt.
- Die Smarthome-Karte listet genau die Aktionen beim Wecken, ohne Doppelte.
- Der Offline-Stundenplan-Cache stürzte auf Android 10 bis 13 ab (LocalDate.EPOCH).
- Sonara startet bei einem Verbindungs-Timeout nicht mehr doppelt.

## 1.6.6

- Der Test-Button öffnet den großen Wecker direkt, solange Morgo vorn ist. Sonst bleibt es beim Vollbild-Hinweis. Fehlt die Freigabe ab Android 14, führen die Einstellungen dorthin. Ein entsperrtes Handy in Benutzung zeigt, wie die Google Uhr, nur die Benachrichtigung oben.
- Die Uhr bekommt eine eigene Wecker-Meldung mit Schlummern und Stopp. Die Vordergrund-Meldung bleibt auf dem Telefon. Die Uhr hält Benachrichtigungen zurück, solange das Handy aktiv benutzt wird.
- Licht vor dem Wecken testet alle eingestellten Stufen für die gewählten Einträge, in derselben Reihenfolge wie beim Wecken. Der Abstand ist kürzer. Der Fortschritt zeigt den Schritt, Fehler stehen darunter, und der Lauf lässt sich abbrechen.

## 1.6.5

- Updates öffnen nur noch die GitHub-Release-Seite. Morgo lädt keine APK mehr und fordert die Installationsfreigabe nicht mehr an.
- Die Kamera für den WebUntis-QR-Code bleibt eine optionale Gerätefunktion. Der Scanner ist nicht exportiert.

## 1.6.4

- Die Einstellungen öffnen wieder. Der Stundenplan für die Extra-Wecker wurde gelesen, bevor sein Zustand angelegt war, und das hat die App sofort beendet. Fehlende neue Werte (Zufallswiedergabe, Sonara-Playlist, Licht beim Losgehen) bleiben bei den bisherigen Vorgaben. Ohne gespeicherten Stundenplan steht „Keine Stunden gefunden“.
- Ist Sonara nicht installiert oder antwortet nicht, bleibt die Playlist bei den Lieblingssongs. Die Verbindung kann die Einstellungen nicht mehr beenden.
- Nach einem Absturz zeigt der nächste Start den letzten Bericht. Er lässt sich kopieren oder teilen.

## 1.6.3

- Sonara 1.0.119 startet die gewählte Playlist gemischt. Die Liste kommt aus Sonara, sonst sind es die Lieblingssongs. Meldet Sonara einen Fehler, steht der Text in der Benachrichtigung und der Klingelton übernimmt.

## 1.6.2

- Der Radio-Stream im Musik-Wecker hält das WLAN wach und wartet die eingestellte Fallback-Zeit, auch wenn das Netz nach dem Wecken erst hochfährt. Eine stille Lautstärkerampe gilt nicht als Ausfall. Scheitert der Stream, stehen Fehlercode und Grund in der Benachrichtigung und beim Testen.
- Extra-Wecker zeigen, an welchen Tagen das Fach im gespeicherten Stundenplan vorkommt: Wochentage, der nächste Termin und die Stunden der kommenden zwei Wochen. Fehlt das Fach, steht dort „Keine Stunden gefunden“.
- Der Musik-Wecker bittet Spotify oder eine andere App beim Start um zufällige Wiedergabe. Der Schalter ist standardmäßig an. Klappt die Steuerung nicht, bleibt der Start wie bisher.
- Sonara startet über den MediaController. In den Einstellungen lässt sich eine Playlist wählen, sobald Sonara sie anbietet; sonst bleiben die Lieblingssongs. Beim Wecken geht PLAY_SHUFFLED nur raus, wenn die App den Befehl anbietet, sonst spielt sie einfach weiter. Ein blindes Umschalten gibt es nicht.

## 1.6.1

- Systemfarbe und die übrigen Darstellungseinstellungen gelten sofort, ohne die App neu zu starten.
- Die Radiosuche spricht `de1.api.radio-browser.info` an, probiert Umlaut-Varianten wie `oe3` und `ö3` und weicht bei einem Ausfall auf weitere Server aus. Ein Fehler erscheint als Hinweis statt als leere Liste. Gespeicherte Adressen des alten Standardservers werden umgestellt.
- Licht vor dem Wecken bietet Lampen, Schalter, Helfer, Skripte und Szenen an. Skripte und Szenen werden bei jedem Schritt aufgerufen, die anderen Einträge ein- und umgeschaltet.
- Der Wecker erscheint bei gesperrtem Bildschirm groß mit Uhrzeit, Grund, Schlummern und Stopp. Auf der Uhr gibt es dieselben Aktionen. Ist das Handy entsperrt in Benutzung, bleibt es bei einer Benachrichtigung. Fehlt die Vollbild-Freigabe ab Android 14, führen Onboarding und Einstellungen dorthin.
- Licht vor dem Wecken kann zum Losgehen ausgehen: Abfahrt minus Fußweg, optional ein paar Minuten später. Verspätung und Plan B verschieben den Zeitpunkt. Lampen, Schalter und Helfer werden ausgeschaltet, Skripte mehrfach aufgerufen oder durch ein Aus-Skript ersetzt. Auf dem Dashboard steht die Uhrzeit.

## 1.6.0

Erster öffentlicher Release.
