# Funktionsstand

Legende: **Übernommen** = Code aus Kreate liegt im Projekt, **nicht gebaut und nicht getestet**
(hier gibt es kein Android-SDK und kein Netz für Gradle). **Offen** = noch nicht begonnen.
Nichts davon ist als „fertig" zu verstehen, bevor die CI grün ist und ein Gerät es gezeigt hat.

## Plattformen und Grundlagen

| Bereich | Stand |
|---|---|
| Projekt, Gradle, Compose, Koin | Geschrieben, nicht gebaut |
| CI (Build, Tests, Lint, Debug-APK) | Geschrieben, nie gelaufen |
| Signierte Release-APK mit SHA-256 | Geschrieben, nie gelaufen, braucht 4 GitHub Secrets |
| Smartphone | Offen (nur Statusbildschirm) |
| Tablet (adaptive Layouts) | Offen |
| Android TV / Google TV | Offen |
| Android Auto | Offen, nur Medien-App-Vorlagen möglich |

## YouTube und YouTube Music (Abschnitt 6)

| Funktion | Stand |
|---|---|
| Suche (Songs, Alben, Künstler) | Übernommen, im Statusbildschirm angebunden |
| Playlists, Künstler, Alben, Songdetails | Übernommen (Provider), keine Oberfläche |
| Konten lesen, Mehrfachprofile, Secrets | Übernommen (`YouTubeAccountStore`, `ProfileManager`) |
| **Anmeldung** (WebView) | **Offen, nächster Schritt**, ohne sie kein Konto |
| Bibliothek des Kontos (Playlists, Gespeichert, Verlauf) | Übernommen (`YouTubeLibrary`), keine Oberfläche |
| Streams, Wiedergabe-URLs | Übernommen, braucht PO-Token, siehe `KREATE_INTEGRATION.md` |
| Videosuche, Shorts | Prüfen, bisher nicht belegt |

## Player (Abschnitt 8)

Offen: Media3-Player, Warteschlange, Zufall/Wiederholen, Crossfade, Gapless, Loudness,
Equalizer, Ausgabegeräte, Texte, Benachrichtigung, Sperrbildschirm, Widgets, Sleep-Timer.

## Weitere Bereiche

| Bereich | Stand | Hinweis |
|---|---|---|
| Playlists (Abschnitt 9) | Datenbank übernommen, Rest offen | Duplikat-Meldung, Drag-and-drop, KI-Vorschläge offen |
| AI Ente, Empfehlungen, Statistik (10) | Statistik-Repository übernommen, Rest offen | Vorschläge: Wir haben keinen eigenen Server, siehe unten |
| Charts (11) | Offen | Keine freie offizielle Quelle für deutsche Charts, Alternativen prüfen |
| Webradio (12) | Offen | |
| Smart Home (13) | Offen | Braucht Server-Komponenten und Zertifizierung |
| Profile, Themes, Backup (14) | Profile und Einstellungen übernommen | Theme: Farben da, Maskottchen fehlt |
| Updates über GitHub (15) | Offen | |
| Spotify-Import (7) | Offen | Spotify schränkt den Playlist-Zugriff stark ein |
| Sicherheit (16) | Teilweise: Secrets getrennt, Logs redigiert, Backup aus | Keystore-Verschlüsselung der Secrets in `SecretStore` noch prüfen |

## Offene Annahmen

- **KI-Funktionen**: Ohne Server und ohne bezahlte API gibt es nur lokale Regeln (Hörverlauf,
  Genres, Ähnlichkeit über YouTube-Music-Radio). Ein Sprachmodell als „AI Ente" bräuchte einen
  API-Zugang. Das ist deine Entscheidung.
- **Maskottchen**: Es fehlt die Bildvorlage. Das Launcher-Icon ist ein Platzhalter.
