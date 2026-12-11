# Vergleich mit Kreate (Stand 10.12.2026)

Zweck: nachschlagen, was Kreate hat und wir nicht, ohne Kreate neu zu durchsuchen. Quelle: Kreate,
Branch `kreate3` (GPL-3.0-or-later, `github.com/knighthat/Kreate`), Lesezugriff. Entscheidung des
Nutzers (10.12.2026): **alles unten übernehmen, außer dem Setup-Assistenten.**

Status: `offen`, `in Arbeit`, `gebaut` (CI grün, nicht am Gerät getestet), `getestet` (am Gerät bestätigt).
Pflegen: nach jedem Block den Status hier ändern und in `FEATURE_STATUS.md` ehrlich beschreiben.

## Wo man in Kreate nachsieht

| Thema | Ort in Kreate (`app/src/main/kotlin/me/knighthat/kreate3/...`) |
|---|---|
| Einstellungen | `ui/screen/settings/{general,network,player,ui,data,backup,about}` |
| Alle Einstellungswerte (108) | Modul `preferences`, `Preferences.kt` (Namen unten in Klammern) |
| Bildschirme | `ui/screen/{home,search,detail,details,player,recognition,account,update,settings}` |
| Android Auto | Paket `auto/` |
| Lyrics | Modul `lyrics` (BetterLyrics, LyricsPlus, LRCLIB, TTML/LRC-Parser) |
| Discord | Modul `discord/` |
| Songerkennung | Pakete `shazam/`, `recognition/` |
| Verlaufsaufzeichnung | `PlayedSongRecorder`, `PlaybackHistoryRecorder` |
| Playlist-Import/-Export | `playlist/PlaylistCsv`, `PlaylistImporter` |
| Bild-in-Bild | `PictureInPicture` |
| Texte | `app/src/crowdin/res/values*/…strings.xml` (nicht `values/` in main) |

Bei uns liegen die Kreate-Module (`model`, `preferences`, `database`, `provider`) schon im Repo. Der
OpenSubsonic-Provider, der LocalProvider und die Preferences dafür sind **fertig und in Koin
eingehängt**; es fehlte die Oberfläche der App.

## Zu übernehmen

### A. Quellen
| Punkt | Kreate-Einstellung | Status |
|---|---|---|
| OpenSubsonic-Einstellungen (Schalter, Adresse, Anmeldung, Zertifikat, Test) | `OPEN_SUBSONIC_*` | **gebaut** (Einstellungen → Quellen) |
| OpenSubsonic: Suche, Wiedergabe, Cover | – | **gebaut** (CI grün, ungetestet): Suche zeigt Songs des Servers vor denen von YouTube, Wiedergabe über `entenmusic://opensubsonic/<id>` mit Qualität WLAN/mobil aus den Einstellungswerten, Cover über `ServerCoverFetcher` (Anmeldung und vertraute Zertifikate). **Noch offen:** Alben, Interpreten, Playlists des Servers durchsuchen/öffnen, Downloads von Server-Songs, Lyrics-Abfrage mit Herkunft Server |
| Qualität im Einstellungsbild des Servers, Direct Play, Sync | – | offen (Werte existieren in den Preferences, nur der Bildschirm fehlt) |
| OpenSubsonic: Qualität WLAN/mobil, Direct Play, ReplayGain, Proxy, Sync | `OPEN_SUBSONIC_QUALITY_*`, `_DIRECT_PLAY`, `_REPLAY_GAIN_LUFS`, `_PROXY_*`, `_SYNC_*` | offen |
| Herkunftsfilter (Startseite, Suche, Listen) | `HOME_*_ORIGINS`, `SEARCH_ORIGIN` | Suche **gebaut** (Alle / YouTube Music / Eigener Server, nur sichtbar bei eingeschaltetem Server); Startseite und Listen offen |
| Lokale Songs: Scan, Intervall, Lautstärke | `LOCAL_SCAN`, `LOCAL_SCAN_INTERVAL`, `LOCAL_LOUDNESS` | offen (prüfen, was die App schon liest) |

### B. Wiedergabe
| Punkt | Kreate-Einstellung | Status |
|---|---|---|
| Bild-in-Bild, auch mit Songtext | `PICTURE_IN_PICTURE`, `PICTURE_IN_PICTURE_LYRICS_TEXT_SIZE` | offen |
| Persistente Warteschlange | `PERSISTENT_QUEUE_ENABLED`, `_SAVE_INTERVAL` | **gebaut** (CI grün; Schalter unter Einstellungen → Wiedergabe) |
| Warteschlangen-Seite, Auffüllen der Queue | `QUEUE_FETCH_AHEAD_SONGS` | offen (bei uns nur teilweise) |
| Verhalten bei Wiedergabefehlern, Buffer, Stall, „gespielte behalten“ | `PLAYBACK_FAILURE_ACTION`, `PLAYBACK_STALL_SECONDS`, `PLAYBACK_BUFFER_*`, `PLAYBACK_KEEP_PLAYED` | offen |
| Dislike (nicht gefallen) und Song-Reaktion | – | **gebaut** (lokal): Menüeintrag, Liste mit Zurücknehmen in den Favoriten, Endlos-Mix überspringt abgelehnte Songs. Senden der Reaktion an das YouTube-Konto folgt mit dem Konto-Abgleich (Block G) |
| Erneut abspielbare Fortsetzung | – | offen |
| Sleep-Timer-Schrittweiten | `SLEEP_TIMER_ADD_STEP`, `_REMOVE_STEP` | offen |
| Loudness-Ziel in LUFS | `LOUDNESS_TARGET_LUFS` | offen (Angleichung selbst vorhanden) |

### C. Lyrics
| Punkt | Kreate-Einstellung | Status |
|---|---|---|
| Mehrere Quellen (BetterLyrics, LyricsPlus, LRCLIB, TTML) mit Auswahl | `LYRICS_SOURCE` | **gebaut** (CI grün): Modul `:lyrics` übernommen, Auswahl und Reihenfolge unter Einstellungen → Songtext; YouTube Music bleibt als letzter Notnagel |
| Songtext-Schriftgröße, eigene Lyrics-Schriftart | `LYRICS_TEXT_SIZE`, `LYRICS_FONT` | Größe und Schriftart **gebaut** (nur Systemschriften, ungetestet) |
| Lyrics immer live, Synchronisation, Import synchronisierter Lyrics | `LYRICS_ALWAYS_LIVE`, `LYRICS_SYNC` | **gebaut**: Schalter „immer live“, Import einer Datei im Player (Text, LRC, TTML), Wort-Hervorhebung bei Wort-genauen Texten |
| Lyrics beim Download mitspeichern, **nur optional (Schalter in den Einstellungen)** | `DOWNLOAD_LYRICS` | **gebaut** (Schalter standardmäßig aus; Texte werden beim Löschen des Downloads noch nicht mitgelöscht) |

### D. Cache und Downloads
| Punkt | Kreate-Einstellung | Status |
|---|---|---|
| Cache- und Downloadgröße einstellbar | `MEDIA3_CACHE_SIZE`, `MEDIA3_DOWNLOAD_SIZE` | offen |
| Bild-Cache (Speicher, Platte) | `IMAGE_MEMORY_CACHE_PERCENT`, `IMAGE_DISK_CACHE` | offen |
| Anzeige Speichernutzung, Song-Cache nach Qualität, offline nutzbar | – | offen |
| Parallelität, Wiederholungen, nur WLAN, nicht bei niedrigem Akku | `DOWNLOAD_PARALLEL_COUNT`, `_RETRY_COUNT`, `_WIFI_ONLY`, `_ON_LOW_BATTERY` | offen (WLAN-Schalter und Limit gibt es) |

### E. Bibliothek und Playlists
| Punkt | Kreate | Status |
|---|---|---|
| Online-Playlists bearbeiten | – | offen |
| Detailseiten Song/Album/Interpret nach Kreate-Vorbild | `ui/screen/detail`, `details` | offen |
| Playlist umkehren, konfigurierbare Playlist-Schaltflächen | `PLAYLIST_REVERSED`, `PLAYLIST_FIRST_BUTTON`, `_SECOND_BUTTON` | offen |
| „Mehr“-Seite für YouTube, Live-Einträge | – | offen |
| Interpretenbilder, MusicBrainz-Infos | – | offen |

### F. Integration
| Punkt | Kreate | Status |
|---|---|---|
| Songerkennung | `SHAZAM_ENABLED`, `shazam/`, `recognition/` | gebaut (Shazam-Modul aus Kreate, ungetestet am Gerät) |
| Discord Rich Presence | `DISCORD_*` | offen |
| Öffnen mit: Audiodateien, `music.youtube.com`-Links | Intent-Filter im Manifest | gebaut, **getestet** (Audiodatei; Links ungetestet) |

### G. Oberfläche und YouTube-Einstellungen
| Punkt | Kreate-Einstellung | Status |
|---|---|---|
| Schriftauswahl mit Vorschau | `APP_FONT` | offen |
| Kontraststufen | `CONTRAST_LEVEL` | gebaut (CI grün, ungetestet) |
| Nur-Icons-Modus | `ICON_ONLY` | offen |
| YouTube: Region, Suchen pro Sekunde | `YOUTUBE_REGION`, `YOUTUBE_SEARCHES_PER_SECOND` | offen |
| YouTube: Qualität getrennt nach Premium | `YOUTUBE_QUALITY_*_PREMIUM` | offen |
| YouTube-Bibliothek abgleichen (Songs, Alben, Interpreten, Playlists) | `YOUTUBE_SYNC_*` | offen |
| Timeouts, Wiederholungen je Netz, Proxy je Quelle | `NETWORK_*`, `YOUTUBE_PROXY_*` | offen |

## Bewusst nicht übernommen
- Setup-Assistent beim ersten Start (Entscheidung des Nutzers, 10.12.2026)
- Kreates Anwendungsschicht, `:api` (Patreon): siehe `KREATE_INTEGRATION.md`
- Crowdin-Übersetzungen (wir haben Deutsch und Englisch)

## Haben wir, Kreate nicht
Ente (KI), Endlos-Mix, Rückblick mit PNG-Export, Charts nach Land und Genre, Playlist-Kategorien,
Wecker, Smart-Home-Webhook, Webradio, Profile mit Theme, Android TV, Widget, verschlüsseltes Backup.

## Hinweise
- Android Auto ist bei beiden vorhanden; bei uns ungetestet.
- Eine Stichwortsuche in unserem Code ist kein Beweis für „fehlt“; vor dem Bauen jeweils nachsehen.
