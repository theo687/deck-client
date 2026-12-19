# Release-APK bauen und signieren

Ein Release entsteht, wenn du ein Tag wie `v0.2.0` pushst (Workflow `release.yml`); Tags mit Bindestrich wie `v0.1.0-beta.1` werden automatisch als Pre-release markiert. Ohne Signatur-Secrets
bricht der Lauf mit einer Fehlermeldung ab, weil eine unsignierte APK nicht installierbar ist. Für ein installierbares Release brauchst du einmalig einen Keystore.

## 1. Keystore erzeugen (Windows)

Android Studio: **Build → Generate Signed Bundle / APK → APK → Create new…**
oder per PowerShell (`keytool` liegt im JDK von Android Studio und ist nicht im PATH, daher voller Pfad mit `&`):

```powershell
New-Item -ItemType Directory "$HOME\deck-keystore" -Force
& "C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe" -genkeypair -v -keystore "$HOME\deck-keystore\deck.jks" -alias deck -keyalg RSA -keysize 4096 -validity 10000
```

Bewahre `deck.jks` und die Passwörter sicher auf (z. B. Passwortmanager). Ohne sie sind spätere Updates nicht mehr möglich. Die Datei gehört nicht ins Repo (`*.jks` steht in der `.gitignore`).

## 2. Secrets in GitHub setzen

Repo → Settings → Secrets and variables → Actions:

| Secret | Inhalt |
| --- | --- |
| `DECK_KEYSTORE_BASE64` | Keystore als Base64, PowerShell: `[Convert]::ToBase64String([IO.File]::ReadAllBytes("$HOME\deck-keystore\deck.jks")) \| Set-Clipboard` |
| `DECK_KEYSTORE_PASSWORD` | Keystore-Passwort |
| `DECK_KEY_ALIAS` | `deck` |
| `DECK_KEY_PASSWORD` | Schlüssel-Passwort |

## 3. Release auslösen

```
git tag v0.1.0-beta.1   # Pre-release; für ein normales Release z. B. v0.2.0
git push origin v0.1.0-beta.1
```

Die signierte APK hängt danach am GitHub-Release und lässt sich auf dem Handy installieren.

## Lokal signiert bauen

Dieselben Werte als Umgebungsvariablen (`DECK_KEYSTORE_FILE`, `DECK_KEYSTORE_PASSWORD`, `DECK_KEY_ALIAS`, `DECK_KEY_PASSWORD`) setzen und `gradlew.bat assembleRelease` ausführen.

Hinweis: Die Application-ID `de.theo687.deck` bitte vor dem ersten verteilten Release endgültig festlegen, sie lässt sich danach nicht mehr ändern.
