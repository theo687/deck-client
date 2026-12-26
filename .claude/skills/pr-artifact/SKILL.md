---
name: pr-artifact
description: Veröffentlicht Screenshots, Vorher/Nachher-Vergleiche oder Berichte als PR-Artifact. Nutzen bei Pull Requests mit sichtbaren UI-Änderungen oder wenn nach Belegen für einen PR gefragt wird.
---

# PR-Artifacts

Tab "Artifacts" eines Pull Requests (GitHub Public Preview). Den Bericht zu Tests, Lint und APKs
legt die CI selbst unter `CI-Bericht` ab; diesen Namen nicht überschreiben.

## Wann
- Sichtbare UI-Änderung: Artifact `UI-Vergleich` mit Vorher/Nachher-Screenshots.
- Gleicher Name = neue Version desselben Artifacts. Nach neuen Commits neu veröffentlichen.

## Veröffentlichen (mit Bildern)
Einmalig: `gh extension install github/gh-pr-artifact`

```sh
gh pr-artifact publish <PR> ui-vergleich.md --name "UI-Vergleich" --commit <voller Head-SHA> --attach vorher.png --attach nachher.png
```

Bilder im Markdown mit ihrem lokalen Pfad einbinden (`![Vorher](vorher.png)`). Grenzen: Bilder 10 MB, Videos 100 MB.

## Ohne Extension (nur Text oder HTML)
```sh
gh api -X PUT repos/theo687/deck-client/pulls/<PR>/artifacts/<Name> -F body=@datei.md -f type=generic -f commit_oid=<SHA>
```
`type=embedded_html` für interaktives HTML: alles inline, keine externen Dateien, Bilder als data-URI.

## Regeln
- Keine Zugangsdaten, Server-Adressen oder echten Board-Inhalte: das Repo ist öffentlich. Nur Testdaten.
- Schlägt das Veröffentlichen fehl (fehlendes Token-Recht, Preview), die Meldung nennen und nicht umgehen.
