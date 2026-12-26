#!/usr/bin/env python3
"""Baut aus den CI-Ergebnissen den Markdown-Text für das PR-Artifact "CI-Bericht".

Aufruf: pr_bericht.py <Ordner mit den heruntergeladenen CI-Dateien>
Liest BUILD_ERGEBNIS, IOS_ERGEBNIS, COMMIT_SHA, LAUF_URL und DOWNLOAD_URL aus der Umgebung.
"""
import os
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

ERGEBNIS = {"success": "✅ erfolgreich", "failure": "❌ fehlgeschlagen", "cancelled": "⚪ abgebrochen", "skipped": "⚪ übersprungen"}
MAX_ZEILEN = 30


def zeile(text):
    """Macht Fremdtext (Testnamen, Lint-Meldungen) tabellen- und HTML-sicher."""
    text = " ".join(text.split())[:200]
    return text.replace("&", "&amp;").replace("<", "&lt;").replace("|", "\\|").replace("`", "'").replace("@", "&#64;")


def tests(ordner):
    summen = {}
    fehler = []
    for datei in sorted(ordner.rglob("TEST-*.xml")):
        suite = ET.parse(datei).getroot()
        modul = "shared" if "shared" in datei.parts else "androidApp" if "androidApp" in datei.parts else "gesamt"
        s = summen.setdefault(modul, [0, 0, 0])
        kaputt = int(suite.get("failures", 0)) + int(suite.get("errors", 0))
        s[0] += int(suite.get("tests", 0))
        s[1] += kaputt
        s[2] += int(suite.get("skipped", 0))
        for fall in suite.findall("testcase"):
            problem = fall.find("failure")
            if problem is None:
                problem = fall.find("error")
            if problem is not None:
                fehler.append((f"{fall.get('classname', '').split('.')[-1]}.{fall.get('name', '')}", problem.get("message", "")))
    return summen, fehler


def lint(ordner):
    funde = []
    berichte = list(ordner.rglob("lint-results*.xml"))
    for datei in berichte:
        for issue in ET.parse(datei).getroot().findall("issue"):
            ort = issue.find("location")
            pfad = ""
            if ort is not None:
                pfad = f"{Path(ort.get('file', '')).name}:{ort.get('line', '?')}"
            funde.append((issue.get("severity", ""), issue.get("id", ""), pfad, issue.get("message", "")))
    # Dieselbe Meldung kommt mehrfach vor (je Bibliothek und je Modul).
    return len(berichte), list(dict.fromkeys(funde))


def bericht(ordner, env):
    out = [
        "# CI-Bericht",
        "",
        "| Prüfung | Ergebnis |",
        "| --- | --- |",
        f"| Lint, Tests, APKs | {ERGEBNIS.get(env.get('BUILD_ERGEBNIS', ''), 'unbekannt')} |",
        f"| iOS-Kompilierung | {ERGEBNIS.get(env.get('IOS_ERGEBNIS', ''), 'unbekannt')} |",
        "",
        f"Commit `{env.get('COMMIT_SHA', '')[:7]}` · [CI-Lauf mit Logs]({env.get('LAUF_URL', '')})",
    ]
    if env.get("DOWNLOAD_URL"):
        out.append(f"· [APKs und Reports herunterladen]({env['DOWNLOAD_URL']})")

    summen, fehler = tests(ordner)
    out += ["", "## Unit-Tests", ""]
    if summen:
        out += ["| Modul | Tests | Fehler | Übersprungen |", "| --- | ---: | ---: | ---: |"]
        out += [f"| {m} | {s[0]} | {s[1]} | {s[2]} |" for m, s in sorted(summen.items())]
    else:
        out.append("Keine Testergebnisse vorhanden. Der Build ist vermutlich vor den Tests abgebrochen.")
    if fehler:
        out += ["", "| Test | Meldung |", "| --- | --- |"]
        out += [f"| {zeile(n)} | {zeile(m)} |" for n, m in fehler[:MAX_ZEILEN]]

    anzahl, funde = lint(ordner)
    out += ["", "## Android Lint", ""]
    if not anzahl:
        out.append("Kein Lint-Bericht vorhanden.")
    else:
        schwer = [f for f in funde if f[0] in ("Error", "Fatal")]
        out.append(f"{len(schwer)} Fehler, {len(funde) - len(schwer)} Hinweise/Warnungen.")
        if funde:
            funde.sort(key=lambda f: f[0] not in ("Error", "Fatal"))
            out += ["", "| Stufe | Regel | Ort | Meldung |", "| --- | --- | --- | --- |"]
            out += [f"| {zeile(a)} | {zeile(b)} | {zeile(c)} | {zeile(d)} |" for a, b, c, d in funde[:MAX_ZEILEN]]
            if len(funde) > MAX_ZEILEN:
                out.append(f"\nWeitere {len(funde) - MAX_ZEILEN} Einträge stehen im Lint-Report des Downloads.")

    apks = sorted(ordner.rglob("*.apk"))
    if apks:
        out += ["", "## APKs", "", "| Datei | Größe |", "| --- | ---: |"]
        out += [f"| {a.name} | {a.stat().st_size / 1_000_000:.1f} MB |" for a in apks]
        out += ["", "Zum Testen auf dem Handy die Debug-APK nehmen (vorher eine ältere Debug-Version deinstallieren). Die Release-APK ist hier unsigniert."]
    return "\n".join(out) + "\n"


if __name__ == "__main__":
    sys.stdout.write(bericht(Path(sys.argv[1]), os.environ))
