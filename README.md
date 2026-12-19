# Deck for Android

Eine native Android-App für Nextcloud Deck (Kotlin, Jetpack Compose, Material 3).

## Entwickeln (Android Studio, Windows)

1. Projekt in Android Studio öffnen (JDK 17 ist im Studio enthalten), Gradle-Sync abwarten.
2. Run-Konfiguration `app` auf Emulator oder Gerät starten.
3. Auf der Kommandozeile: `gradlew.bat lintDebug testDebugUnitTest assembleDebug`

## Theme

Palette „Graphit + Himmelblau“, Dunkelmodus ist Standard (`ui/theme`). Schriften Fraunces und DM Sans
liegen unter `res/font` (Lizenz: SIL OFL 1.1, siehe `docs/licenses`).

## Stand

- M0: Projektgerüst, Compose-Theme, CI
- M1: Login Flow v2, Deck-API, Room-Cache, Aufgaben-Ansicht mit Personenfilter
- M2: Board-Ansicht, Kartendetail, Erledigt-Logik, Kommentare, Offline-Queue
- M3: Hintergrund-Sync, Änderungserkennung, Benachrichtigungen, Einstellungen
- M4: Theme-Auswahl, Animationen, Homescreen-Widget, Release-Build (siehe docs/RELEASE.md)
