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
| Konten lesen, Mehrfachprofile, Secrets | Übernommen (`YouTubeAccountStore`, `ProfileManager`). Ein Profil hat eine YouTube-Sitzung, mehrere Konten laufen über mehrere Profile. Es gibt noch keine Oberfläche zum Wechseln des Profils |
| **Anmeldung** (WebView), Kontoseite, Kanalwahl, Abmelden | Aus Kreate portiert, kompiliert in CI. **Auf einem Gerät nicht getestet**: ob Google die Anmeldung im WebView zulässt und die Sitzung erkannt wird, zeigt erst ein Test |
| Bibliothek des Kontos (Playlists, Gespeichert, Verlauf) | Übernommen (`YouTubeLibrary`), keine Oberfläche |
| Streams, Wiedergabe-URLs | Übernommen, braucht PO-Token, siehe `KREATE_INTEGRATION.md` |
| Videosuche, Shorts | Prüfen, bisher nicht belegt |

## Player (Abschnitt 8)

Umgesetzt (kompiliert, Unit-Tests der Regeln laufen in CI, **nicht auf einem Gerät getestet**):
Media3-`PlaybackService` mit MediaSession (Benachrichtigung, Sperrbildschirm), YouTube-Streams über
`StreamPicker`, Warteschlange, Mini-Player, Zufall, Wiederholen (aus, Playlist, Song 1×, Song endlos),
Schlaf-Timer (Mond, Warnung 3 Minuten vorher, Ausblenden in den letzten 15 s, Pause), Equalizer mit
Presets (Bass, Höhen, Rock, Pop, Techno, Eurodance, Klassik, Stimme), Lautstärke-Angleich nach den
Werten von YouTube (Absenken über die Lautstärke bis 12 dB, Anheben über `LoudnessEnhancer` bis 6 dB),
Wiedergaben im Verlauf (ab 10 s).

Offen:
- **Crossfade:** ExoPlayer kann das nicht von sich aus, es braucht zwei Player, die sich
  überblenden. Das ist ein eigener Umbau und noch nicht begonnen.
- **Gapless:** ExoPlayer spielt Songs ohne künstliche Pause hintereinander, die Lücke hängt aber vom
  Format ab. YouTubes Opus/WebM-Streams tragen keine Angaben für lückenloses Abspielen, ob eine
  kleine Lücke bleibt, ist nur auf einem Gerät zu prüfen. Nicht behauptet, bis es geprüft ist.
- Ausgabegeräte, Texte (Lyrics), Widgets, Android Auto (Browse-Baum), Datensparmodus.
- Der Equalizer kennt nur Presets, keine einzelnen Bänder. Ein Gerät kann Effekte ablehnen, dann
  spielt die Musik ohne sie.

## Weitere Bereiche

| Bereich | Stand | Hinweis |
|---|---|---|
| Playlists (Abschnitt 9) | Lokale Playlists mit Oberfläche: anlegen, löschen, Songs aus der Suche hinzufügen, Duplikat-Meldung, Reihenfolge per Pfeiltasten, 8 KI-Vorschläge am Ende mit Ersatz bei Ablehnung. Kompiliert, Repository-Test läuft in CI, **nicht auf einem Gerät getestet** | Drag-and-drop offen; Playlists werden nur lokal gespeichert (kein Abgleich mit YouTube Music); Vorschläge nutzen die Hörhistorie, die der Player noch nicht schreibt (siehe unten) |
| AI Ente, Empfehlungen, Statistik (10) | Stufe 1 (Regelmotor, Auto-Playlists, Vorschläge) im Code, in CI getestet, keine Oberfläche; Statistik-Repository übernommen | Stufe 2 und 3 offen, siehe `docs/AI_ENTE.md` |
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
