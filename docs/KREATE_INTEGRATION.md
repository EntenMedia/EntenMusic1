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

- `:discord`, `:shazam`, `:api` (Patreon): nicht Teil des Auftrags (Stand 5.12.2026). `:lyrics` ist seit 10.12.2026 übernommen, unverändert.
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

## Anmeldung (Schritt 3, portiert)

`YouTubeAccountViewModel`, `YouTubeSignInScreen` und `YouTubeChannelPicker` stammen aus Kreate
(Paket `de.entenmusic.account`). Die Anmeldung läuft auf Googles Seite in einem WebView, die App
sieht das Passwort nie. Nach dem Login liest sie die Cookies, speichert sie über `Secrets`
(verschlüsselt) und löscht die Daten des WebViews. Danach schaltet die App das Konto ein, denn
`YOUTUBE_ACCOUNT_ENABLED` ist standardmäßig aus.

Anders als in Kreate:
- Der Umweg der Anmeldeseite über einen eingestellten Proxy fehlt, weil es in EntenMusic noch
  keine Proxy-Einstellungen gibt. Das muss nachgezogen werden, bevor Proxys einstellbar sind.
- Keine Sync-Schalter für die Bibliothek in der Kontoseite, die Bibliothek kommt mit ihrer Oberfläche.
- Die Kanalauswahl zeigt keine Profilbilder (noch kein Bildlader in der App).

Noch offen aus Kreates `app`: Bibliotheksansichten, Playlist-Bearbeitung, Wiedergabe.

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
