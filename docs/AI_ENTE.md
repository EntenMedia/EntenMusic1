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
- **Ähnlichkeitseinstellung pro Konto:** Die Stufen sind da, das Speichern pro Konto fehlt noch
  (kommt in die Einstellungen, Schritt 3).

## Offen

Anbindung an die Oberfläche, Speicherung der Einstellung, Gleicher-Künstler-Quelle mit Künstlerseite
statt Suche, Radio-Ausschluss (Radio wird noch nicht aufgezeichnet), Stufe 2 und 3.

## Avatar

Der Avatar der KI-Ente ist eine gelbe Gummiente mit Brille, Kopfhörern, Fliege und einem Buch
„Music: Rock, Pop, Techno, Eurodance“ (vom Nutzer geliefert). Die Datei liegt in
`app/src/main/res/drawable-nodpi/ente_avatar.jpg` und wird eingebunden, sobald die Oberfläche der
KI-Ente gebaut wird. Bisher wird sie noch nirgends angezeigt. Sie dient auch als Vorlage für das
Maskottchen, ein Launcher-Symbol daraus ist noch offen.
