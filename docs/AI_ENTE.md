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

## Rückblick (Slideshow)

Zu Woche, Monat und Jahr zeigt die Ente einen kleinen Rückblick als Slideshow (`ListeningRecap`,
`RecapScreen`): gehörte Minuten und Wiedergaben (mit Vergleich zum gleich langen Zeitraum davor),
verschiedene Songs und Künstler, meistgespielter Titel, Lieblingssongs und -künstler, neu entdeckte
Künstler, Tage mit Musik und der stärkste Tag. Er läuft alle 5 Sekunden von allein weiter, mit
Pause, Zurück und Weiter. Zu sehen ist er nach jeder angelegten Playlist über „Rückblick ansehen“ und
jederzeit über den Knopf „Rückblick“ neben dem Zeitraum. Gezählt wird nur das eigene Hören in dieser
App, übersprungene Songs und Radio zählen nicht. „Neu“ heißt: vorher nie gehört, soweit die
Hörhistorie reicht (bis zu 10 Jahre). Monat sind 30 und Jahr 365 Tage rückwärts ab jetzt, keine
Kalendermonate oder -jahre. Rechnung und Seitenauswahl sind getestet, das Aussehen nicht auf einem
Gerät. Kein Teilen als Bild, keine Musik zur Show.

## Online-Stufe (Stufe 3)

Hat das Gerät kein eigenes Modell (Gemini Nano), kann die Ente stattdessen Googles Gemini-API im
Internet fragen (`GeminiCloudModel`, `FallbackLanguageModel`). Regeln:
- **Standardmäßig aus.** Der Nutzer schaltet sie unter „Profil und Einstellungen › Online-KI (Gemini)“
  ein und trägt **seinen eigenen API-Schlüssel** ein (im Quelltext steht keiner). Der Schlüssel liegt
  nur auf dem Gerät und ist nicht im Backup.
- **Nur im WLAN** ist vorgewählt (Schalter), damit kein Mobilfunk-Datenvolumen verbraucht wird.
- **Reihenfolge:** erst das Gerätemodell, nur wenn das fehlt die Online-KI, sonst die festen Regeln.
- **Was das Gerät verlässt:** der Wunsch und die Titel der dazu gefundenen Songs gehen an Google.
  Die Hörhistorie selbst wird nicht gesendet. In der Ente steht dann ein Hinweis „läuft online“.
- **Modell:** Voreinstellung `gemini-3.5-flash-lite`; Google ersetzt Modelle alle paar Monate, deshalb
  ist der Name einstellbar. Ob und wie viel kostenlos nutzbar ist, bestimmt Google (AI Studio zeigt es).
- **Getestet:** Anfrage- und Antwortformat und die Reihenfolge der Modelle laufen als Tests in CI;
  **ein echter Aufruf bei Google ist nicht getestet** (kein Schlüssel hier), ebenso nichts auf einem Gerät.

## Avatar

Der Avatar der KI-Ente ist eine gelbe Gummiente mit Brille, Kopfhörern, Fliege und einem Buch
„Music: Rock, Pop, Techno, Eurodance“ (vom Nutzer geliefert). Die Datei liegt in
`app/src/main/res/drawable-nodpi/ente_avatar.jpg` und wird oben im KI-Ente-Bildschirm angezeigt (64 dp). Sie dient auch als Vorlage für das
Maskottchen, ein Launcher-Symbol daraus ist noch offen.
