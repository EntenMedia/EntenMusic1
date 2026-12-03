# AI Ente

Stufe 1 ist der Regelmotor im Modul `:ai`. Er läuft ohne Sprachmodell und ohne Netz, wenn die
Songkandidaten da sind. Stufe 2 (lokales Sprachmodell) und Stufe 3 (Online-Modus) sind
**noch nicht begonnen**.

## Prinzip

Die KI erfindet keine Songs. Sie wählt nur unter Songs, die eine Quelle (`CandidateSource`)
liefert, und schreibt nichts ins Konto. Reine Regeln, gleiche Eingabe gibt gleiches Ergebnis.

## Was Stufe 1 kann (Code und Tests im Repo)

| Baustein | Inhalt |
|---|---|
| `TasteProfile` | Geschmack nur aus den eigenen Hördaten; ältere Hörvorgänge zählen weniger (Halbwertszeit 30 Tage); übersprungene Songs zählen nicht |
| `SimilarityLevel` | Sehr ähnlich, Gleicher Künstler, Ausgewogen (Standard), Mehr entdecken |
| `Recommender` | Auswahl mit Anteil unbekannter Künstler, Obergrenze je Künstler, Ausschluss von Duplikaten, abgelehnten und gehörten Songs (je nach Stufe), ehrliche Fehlmenge |
| `PlaylistSuggester` | 8 Vorschläge am Playlist-Ende (Standard), Ablehnen und Ersetzen, nichts wird automatisch übernommen, Duplikatregel mit der Meldung „Dieser Song ist bereits in deiner Playlist.“ |
| `AutoPlaylistBuilder` | Woche (min. 25, bis 50), Monat (100), Jahr (150), jeweils „eigene“ und „Alternative“ |

Auto-Playlists werden nie aufgefüllt. Fehlen Titel, zeigt `AutoPlaylist.shortfall` die Lücke,
und die App muss sie anzeigen.

## Annahmen

- **„Alternative“** heißt hier: Songs, die zu den Favoriten des Zeitraums passen und die der Nutzer
  noch nie gehört hat. Die Bedeutung stand nicht im Auftrag, bitte korrigieren, falls anders gemeint.
- **Hörvorgänge:** Die Datenbank liefert pro Wiedergabe in der Listenansicht keine Spielzeit. Der
  Adapter (`AiMappers.kt`) zählt jede als vollständig gehört. Überspringen wird erst erkannt, wenn
  die Spielzeit angebunden ist.
- **Genres:** YouTube Music liefert für einen Song kein Genre. Genre-Auswahl kommt später über die
  Stimmungs- und Genre-Seiten von YouTube Music, nicht aus dem Hörprofil.
- **Ähnlichkeitseinstellung pro Konto:** Gespeichert in `EnteSettings` je Konto-ID. Ohne Konto gilt
  ein gemeinsamer Eintrag „none“. Nicht auf einem Gerät geprüft.

## Offen

Gleicher-Künstler-Quelle mit Künstlerseite statt Suche, Stufe 3 (Online). Die Oberfläche
(`EnteScreen`) ist gebaut, aber nur kompiliert und nicht auf einem Gerät gesehen. Radio wird nicht
aufgezeichnet und fließt deshalb nicht in Statistik und Empfehlungen ein.

## Gerätemodell (ersetzt Stufe 2)

„Frag die Ente“ nutzt das Modell, das Android selbst mitbringt (Gemini Nano über AICore, ML Kit GenAI
Prompt API `genai-prompt:1.0.0-beta4`). Die App erkennt per `checkStatus()`, ob es da ist, lädt es bei
Bedarf und zeigt den Bereich sonst gar nicht. Ein Wunsch wird zu Suchanfragen bei YouTube Music, die
Ente antwortet kurz dazu. Grenzen: Beta-Bibliothek, nur Geräte mit AICore (vor allem neuere
Pixel- und Galaxy-Modelle), etwa 4000 Token Eingabe, Kontingent pro App, **minSdk 26**. Das Modell
ist nicht auf einem Gerät ausprobiert, nur Prompt-Bau und Aufbereitung der Antwort laufen als Tests in CI.
Ohne Modell fällt die Antwort auf einen festen Text zurück (`fallbackReply`).

## Avatar

Der Avatar der KI-Ente ist eine gelbe Gummiente mit Brille, Kopfhörern, Fliege und einem Buch
„Music: Rock, Pop, Techno, Eurodance“ (vom Nutzer geliefert). Die Datei liegt in
`app/src/main/res/drawable-nodpi/ente_avatar.jpg` und wird oben im KI-Ente-Bildschirm angezeigt (64 dp). Sie dient auch als Vorlage für das
Maskottchen, ein Launcher-Symbol daraus ist noch offen.
