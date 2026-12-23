# Deck for Android

Eine native Android-App für [Nextcloud Deck](https://apps.nextcloud.com/apps/deck): Boards, Stapel und Karten in einer ruhigen, dunklen Oberfläche, dazu eine Aufgabenübersicht über alle Boards und Benachrichtigungen bei Änderungen.

Gebaut mit Kotlin, Jetpack Compose und Material 3.

> **Status:** frühe Beta (Version 0.1.0). Der Funktionsumfang ist nutzbar, die API und das Datenbankschema können sich noch ändern.

## Funktionen

- **Anmeldung per Login Flow v2:** Anmeldung im Browser deiner Nextcloud, ohne Passworteingabe in der App.
- **Boards, Stapel und Karten:** Stapel als Wisch-Seiten, Karten per Langdruck nach oben oder unten sortieren oder in einen anderen Stapel verschieben.
- **Aufgaben über alle Boards:** nach Frist gruppiert, standardmäßig nur deine eigenen, weitere Personen sind per Filter zuschaltbar (nur Boards, auf die du Zugriff hast).
- **Abhaken mit Logik:** Eine erledigte Karte wandert in den Stapel „Erledigt“, beim Wiederöffnen zurück in den vorherigen Stapel. „Rückgängig“ steht jeweils bereit.
- **Checklisten als Untertasks**, Labels, Zuständigkeiten, Kommentare und Anhänge (anzeigen und öffnen).
- **Offline-Cache** mit Room und eine Warteschlange für Änderungen ohne Verbindung.
- **Benachrichtigungen:** Die App prüft im Hintergrund per Polling auf Änderungen und meldet sie. Intervall und Schalter liegen in den Einstellungen.
- **Homescreen-Widget** mit deinen Aufgaben.
- **Theme „Graphit“:** Dunkelmodus als Standard, Akzent Himmelblau, helle Variante auswählbar. Schriften Fraunces und DM Sans sind eingebettet.

## Voraussetzungen

- Eine Nextcloud-Instanz mit installierter App **Deck** (erreichbar per HTTPS).
- Android 8.0 (API 26) oder neuer.

## Installation

Signierte APKs liegen unter [Releases](../../releases). APK herunterladen, auf dem Gerät öffnen und die Installation aus unbekannten Quellen für den Browser oder Dateimanager erlauben. Versionen mit Bindestrich im Tag (z. B. `v0.1.0-beta.1`) sind Pre-releases.

## Erste Schritte

1. App öffnen und die Adresse deiner Nextcloud eingeben, z. B. `https://cloud.example.org`.
2. Im Browser den Zugriff bestätigen. Die App erhält ein eigenes App-Passwort, das verschlüsselt auf dem Gerät liegt.
3. Unter **Einstellungen** Benachrichtigungen aktivieren und das Intervall wählen. Android fragt dabei einmalig nach der Berechtigung.

Hinweis zum Intervall: Android erlaubt periodische Hintergrundaufgaben frühestens alle 15 Minuten, ein kürzerer Wert wird auf 15 angehoben.

## Entwickeln

Voraussetzung ist Android Studio (enthält JDK 17). Als Entwicklungssystem ist Windows vorgesehen, der Build läuft aber auf allen Plattformen.

1. Repository klonen und in Android Studio öffnen, Gradle-Sync abwarten.
2. Run-Konfiguration `androidApp` auf Emulator oder Gerät starten. Debug-Builds haben die Application-ID `de.theo687.deck.debug` und lassen sich parallel zur Release-Version installieren.
3. Auf der Kommandozeile (unter Windows `gradlew.bat`):

```
./gradlew lintDebug testDebugUnitTest assembleDebug
```

Dieselben Schritte plus ein minifizierter Release-Build laufen in der CI (`.github/workflows/ci.yml`) bei jedem Pull Request.

### Projektstruktur

```
shared/src/commonMain/          Gemeinsamer Code für Android und iOS
├── kotlin/de/theo687/deck/
│   ├── DeckRoot.kt             App-Gerüst (Navigation), MainViewModel, DeckPlatform (Plattform-Schnittstelle)
│   ├── data/                   Deck-API (Ktor), Room-Datenbank, Repository, Login Flow v2, Änderungserkennung
│   └── ui/                     Compose-Oberfläche: login, boards, tasks, changes, settings, theme
└── composeResources/           Schriften und Icons
iosApp/                         Swift-Hülle: Schlüsselbund, Browser, Vorschau (XcodeGen)
androidApp/src/main/java/de/theo687/deck/
├── data/                       Hintergrund-Sync, Benachrichtigungen, Updater, Schlüsselspeicher
├── ui/settings/                Android-spezifische Einstellungen
└── widget/                     Homescreen-Widgets (Glance)
docs/                           Release-Anleitung und Schrift-Lizenzen
```

Technik: Kotlin Multiplatform, Compose Multiplatform + Material 3, Room, Ktor, WorkManager, Glance, kotlinx.serialization und Coroutines.

## iOS

Die iOS-App teilt Logik und Oberfläche mit Android; `iosApp/` enthält nur die Swift-Hülle. Ein Mac ist nicht nötig: **Actions → iOS (macOS) → Run workflow** baut die App und legt `Deck-unsigned.ipa` als Artefakt `deck-ios` ab. Die IPA wird auf dem iPhone mit SideStore signiert und installiert. Releases hängen die IPA automatisch an und pflegen eine SideStore-Quelle, siehe [docs/RELEASE.md](docs/RELEASE.md). Auf einem Mac: `xcodegen generate --spec iosApp/project.yml`, dann `iosApp/Deck.xcodeproj` öffnen.

## Release

Ein Release entsteht durch Pushen eines Tags wie `v0.2.0`. Die Einrichtung des Keystores und der GitHub-Secrets steht in [docs/RELEASE.md](docs/RELEASE.md).

## Mitwirken

Issues und Pull Requests sind willkommen. Bitte vor einem Pull Request lokal `lintDebug testDebugUnitTest` ausführen, die CI prüft dasselbe.

## Lizenz

GPL-3.0. Die eingebetteten Schriften Fraunces und DM Sans stehen unter der SIL Open Font License 1.1 (siehe [docs/licenses](docs/licenses)).

## Hinweis

Dieses Projekt ist ein inoffizieller Client und steht in keiner Verbindung zu Nextcloud GmbH.
