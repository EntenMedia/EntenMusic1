# Temporäres Debug-Log: so wird es vor dem Release entfernt

Das Debug-Log (DEBUGLOG-TEMP) ist nur für die Entwicklung gedacht. Es schreibt in eine Datei im
App-Speicher (zwei Dateien zu je höchstens 1 MB), sendet nichts ins Netz und ist in den
Einstellungen unter „Debug-Log (temporär)“ zu lesen, zu teilen, zu kopieren und zu löschen.
Cookies, Kennwörter und Tokens werden nicht geschrieben (von Cookies nur die Namen), alles geht
zusätzlich durch `redact()`.

Es hat eine Sicherung: **Ein Release-Build (`assembleRelease`, `bundleRelease`) bricht ab, solange
noch eine Zeile mit `DEBUGLOG-TEMP` im Quelltext steht** (Gradle-Aufgabe `verifyNoDebugLog`).

## Merke: auch der Download-Punkt muss wieder raus

In den Einstellungen unter „Daten“ steht temporär „Debug-Log herunterladen (temporär)“ (speichert das Log
als Textdatei, z. B. in Downloads). Er liegt in `debuglog/DebugLogDownload.kt` (fällt mit dem Paket weg),
sein Aufruf in `SettingsScreen` und die drei Texte `debuglog_download*` in `strings.xml` sind mit
`DEBUGLOG-TEMP` markiert und gehören beim Entfernen mit weg.

## Entfernen

1. Das Paket `app/src/main/kotlin/de/entenmusic/debuglog/` löschen.
2. Alle übrigen Stellen finden und entfernen: `grep -rn "DEBUGLOG-TEMP" --include=*.kt --include=*.xml .`
   Jede Zeile ist so markiert, auch die Imports und der Eintrag in `strings.xml`. Betroffen sind
   unter anderem `EntenApplication`, `MainActivity`, `SettingsScreen`, `PlaybackService`,
   `PlayerConnection`, `StreamPicker`, `YouTubeSignInScreen`, `YouTubeAccountStore`,
   `RadioViewModel`, `SongDownloads`, `HomeViewModel`, `PlayerScreen`.
   Wo eine Markierung am Ende mehrerer Zeilen eines Aufrufs steht, die ganze Anweisung löschen.
   In `MainActivity` auch `DEBUGLOG` aus dem `Screen`-Enum nehmen, in `SettingsScreen` den Parameter
   `onOpenDebugLog`.
3. In `EntenApplication` bleibt `Logger.setMinSeverity(...)` wie davor (Debug nur im Debug-Build).
4. Prüfen: `./gradlew assembleRelease` läuft ohne Abbruch durch `verifyNoDebugLog`, die CI ist grün.
