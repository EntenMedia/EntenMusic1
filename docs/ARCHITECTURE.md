# Architektur

```
app            EntenMusic: Oberfläche, Player, Radio, KI, Android Auto/TV (de.entenmusic.*)
 ├─ provider   Quellen: YouTube/YT Music, lokal, OpenSubsonic        (aus Kreate)
 ├─ database   Room, Repositories, Nutzer/Profile, Statistik         (aus Kreate)
 ├─ preferences Einstellungen und Secrets pro Profil                 (aus Kreate)
 └─ model      gemeinsame Begriffe                                   (aus Kreate)
```

## Entscheidungen

| Thema | Entscheidung | Grund |
|---|---|---|
| Sprache/UI | Kotlin, Jetpack Compose, Material 3 | Vorgabe |
| DI | Koin | von den übernommenen Modulen vorausgesetzt |
| Daten | Room (gebündelter SQLite-Treiber) | übernommen, mit Migrationen |
| Profile | ein Profil = eine ID in Einstellungen **und** Datenbank (`ProfileUserSync`) | getrennte Nutzerdaten, wie verlangt |
| Secrets | `Preferences` und `Secrets` getrennt, `Secrets` über `SecretStore` | Cookies und Proxy-Passwörter nicht im Klartext |
| Wiedergabe | AndroidX Media3 (ExoPlayer, MediaSession), Schritt 3 | Vorgabe, Grundlage für Auto, TV, Benachrichtigung |
| Backup | `allowBackup=false`, eigenes verschlüsseltes Backup (Schritt 7) | Sitzungen sind gerätegebunden |
| Theme | nur dunkel, Blau/Gold/Orange (`EntenTheme`) | Vorgabe, spart Strom auf OLED |
| Build | Gradle Kotlin DSL, Versionskatalog, Java 21, minSdk 26 | von Kreate übernommen |
| Signierung | Schlüssel nur über Umgebungsvariablen/GitHub Secrets | nichts im Repository |

## Geplante Module (ab Schritt 3)

`:player` (Media3, Warteschlange, Crossfade, EQ), `:radio` (M3U, Metadaten), `:ai` (Empfehlungen,
Playlists, Statistik), `:auto`, `:tv`. Sie hängen an `:provider` und `:database`.

## Strom

Keine Dienste im Leerlauf, kein Polling. Netzwerk nur auf Nutzeraktion oder explizit
geplante, einstellbare Aktualisierung. Bilder über einen Cache mit festem Limit.
