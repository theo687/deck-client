---
name: pr-artifact
description: Erklärt die Änderungen eines Pull Requests verständlich als PR-Artifact "Was-ist-neu". Nutzen nach dem Öffnen jedes Pull Requests und nach neuen Commits darauf.
---

# PR-Artifact "Was-ist-neu"

Tab "Artifacts" eines Pull Requests (GitHub Public Preview). Es soll in unter einer Minute klar machen,
was sich ändert, ohne den Code zu lesen. Kein Testprotokoll, keine Dateiliste, kein Diff in Prosa.

## Aufbau (Deutsch, Alltagssprache)

1. **Kurz gesagt:** ein bis zwei Sätze, was man jetzt anders erlebt.
2. **Vorher / Nachher:** Tabelle aus Sicht der Person, die die App benutzt.
3. **So sieht es aus:** bei UI-Änderungen Screenshots. Ohne Screenshot eine einfache Skizze,
   ausdrücklich als Skizze bezeichnet.
4. **Warum:** das Problem dahinter. Vermutungen als Vermutung kennzeichnen.
5. **Bitte ausprobieren:** wenige konkrete Schritte am Gerät.

Fachbegriffe und Klassennamen weglassen. Bei reinen Umbauten ehrlich "Für dich ändert sich nichts Sichtbares" schreiben.

## Veröffentlichen

```sh
gh api -X PUT repos/theo687/deck-client/pulls/<PR>/artifacts/Was-ist-neu -F body=@was-ist-neu.md -f type=generic -f commit_oid=<voller Head-SHA>
```

Gleicher Name = neue Version. Mit Screenshots (einmalig `gh extension install github/gh-pr-artifact`):

```sh
gh pr-artifact publish <PR> was-ist-neu.md --name Was-ist-neu --commit <SHA> --attach vorher.png --attach nachher.png
```

Bilder im Markdown mit ihrem lokalen Pfad einbinden (`![Vorher](vorher.png)`).

## Regeln
- Das Repo ist öffentlich: keine Zugangsdaten, Server-Adressen oder echten Board-Inhalte.
- Schlägt das Veröffentlichen fehl, die Meldung nennen und nicht umgehen.
