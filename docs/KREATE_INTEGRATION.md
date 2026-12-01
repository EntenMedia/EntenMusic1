# Integration des Kreate-Moduls

Quelle: Kreate, Branch `kreate3` (ZIP vom Nutzer bereitgestellt). Das Projekt ist ein
Multi-Modul-Gradle-Build. Die YouTube-/YouTube-Music-Integration liegt gebündelt in `:provider`
(Paket `provider.youtube`, rund 4.700 Zeilen) und hängt nur an drei weiteren Modulen.

## Was übernommen wurde

| Modul | Rolle | Dateien |
|---|---|---|
| `:model` | gemeinsame Begriffe (`Origin`, `LyricsSync`) | 3 |
| `:preferences` | Einstellungen pro Profil, `Secrets` (Cookies, Page-ID, Proxy-Zugang), `ProfileManager`, Backup der Einstellungen | 40 |
| `:database` | Room-Datenbank (Schema 6, mit Migrationen und exportierten Schemas), Repositories, Nutzer/Profile, Statistik, Verlauf, Warteschlange | 120 |
| `:provider` | `YouTubeProvider`, `InnerTube`, `YouTubeLibrary`, `YouTubeAccountStore`, Streams, PO-Token (BotGuard im WebView), Proxy, dazu `LocalProvider` und `OpenSubsonicProvider` | 55 |

Mit den Modulen kamen auch ihre Unit-Tests (u. a. `YouTubeSignInTest`, `YouTubeLibraryTest`,
`YouTubeStreamsTest`, `BotGuardTest`, Room-Tests über Robolectric).

## Was bewusst nicht übernommen wurde

- `:lyrics`, `:discord`, `:shazam`, `:api` (Patreon): nicht Teil des Auftrags.
- Die Kreate-`app`: Oberfläche, Player, Download, Backup, Updater. EntenMusic bekommt eine eigene
  App-Schicht, wie im Auftrag verlangt (keine umbenannte Kreate-App).

## Entscheidung: Pakete bleiben `me.knighthat.kreate3.*`

Die übernommenen Module behalten ihre Paketnamen. Gründe: (1) Ohne Compiler hier ist ein
Massen-Umbenennen von über 200 Dateien das größte vermeidbare Risiko. (2) Spätere Kreate-Updates
(YouTube ändert seine Schnittstelle oft) lassen sich als Diff einspielen. (3) Die Herkunft bleibt
sichtbar. Eigener Code liegt in `de.entenmusic.*`. Die Grenze ist klar: `app` darf die Module
benutzen, die Module kennen `app` nicht.

## Was die App-Schicht bereitstellen muss

Das Kreate-Provider-Modul erwartet im Koin-Container (siehe `CoreModule.kt`, `NetworkModule.kt`):

1. einen langlebigen `CoroutineScope`
2. `OkHttpClient`, `Json`, `HttpClientFactory`, `HttpClient`
3. einen `ActiveUser` (hier `ProfileUserSync`: Profil und Datenbank-Nutzer teilen sich eine ID)

## Noch nicht übernommen (Schritt 3)

Aus der Kreate-`app` fehlen noch die Oberflächen, die auf dem Modul aufsetzen, vor allem die
**YouTube-Anmeldung** (`YouTubeSignInScreen`, WebView), die Kanalauswahl, die
Playlist-Bearbeitung und die Bibliotheksansichten. Das Modul selbst kann Konten lesen
(`YouTubeAccountStore`), aber ein Konto anlegen lässt sich erst, wenn die Anmeldeseite portiert
ist. Das ist der nächste Schritt.

## Zu beachten

- **Nicht offizielle Schnittstelle.** InnerTube ist YouTubes interne API. Das verstößt gegen die
  YouTube-Nutzungsbedingungen, und YouTube kann sie jederzeit ändern. Folgen: Wiedergabe kann
  ohne Vorwarnung ausfallen, `innertubex` muss dann aktualisiert werden. Ein Play-Store-Release
  ist damit unrealistisch, GitHub-Releases und F-Droid/IzzyOnDroid sind der Weg.
- **Altersbeschränkte Inhalte.** Das Modul fragt nur erneut in der eigenen angemeldeten Sitzung
  an (`PlaybackLogin`). Es gibt keine Umgehung. Das entspricht deiner Vorgabe.
- **PO-Token (BotGuard).** Für Streams führt das Modul YouTubes eigenes BotGuard-Skript im
  System-WebView aus (`PoTokenWebView`, `BotGuard`, `po_token.html`). Das ist der übliche Weg
  inoffizieller Clients, aber es geht über „reguläre, unterstützte Zugriffsmöglichkeiten"
  hinaus. **Das ist eine Entscheidung für dich:** Ich habe es unverändert gelassen, weil ohne
  PO-Token die Wiedergabe vieler Titel scheitert. Wenn du es nicht willst, schalte ich es per
  Einstellung ab oder entferne es, mit den genannten Folgen.
