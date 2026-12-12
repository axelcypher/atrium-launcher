#!/usr/bin/env python3
"""Erzeugt die Lucide-Symbole von Atrium (Schritt 22, docs/architecture.md, „Symbole“, „Lucide“).

Holt lucide-static in der gepinnten Version VERSION aus der npm-Registry (oder nimmt mit --tarball eine schon
geladene Datei), prüft die Prüfsumme INTEGRITY und schreibt:

- app/src/main/assets/lucide/icons.txt: je Symbol eine Zeile „name<TAB>suchbegriffe<TAB>pfaddaten“; Suchbegriffe
  durch Kommas getrennt, Pfaddaten im 24er Raster mit allen Elementen (path, circle, rect, line, polyline, polygon,
  ellipse) als ein SVG-Pfad. Zeilen mit „#“ vorn sind Kommentare.
- app/src/main/assets/lucide/LICENSE.txt: der Lizenztext des Pakets (ISC, für die aus Feather übernommenen Symbole MIT).

Gelesen werden nur icon-nodes.json (die Elemente aller SVGs als JSON, ohne Aliasnamen), tags.json, package.json und
LICENSE aus dem Archiv, im Speicher; nichts aus dem Paket wird ausgeführt oder entpackt. Aufruf aus dem Repo:

    python3 -I tools/lucide/build_lucide.py [--tarball lucide-static-<VERSION>.tgz]
"""

import argparse
import base64
import hashlib
import io
import json
import re
import sys
import tarfile
import urllib.request
from pathlib import Path

VERSION = "1.91.0"
URL = f"https://registry.npmjs.org/lucide-static/-/lucide-static-{VERSION}.tgz"
# dist.integrity aus `npm view lucide-static@1.91.0 dist.integrity`
INTEGRITY = "sha512-yAqxh8H5ZiXzJunysLy+DlCrzblmbtZEd/B2dGhgE//LKKpv1DO7FmyOdypiDYoNQjlqao1fY781tFzZsiBIzg=="

ROOT = Path(__file__).resolve().parents[2]
OUT_DIR = ROOT / "app" / "src" / "main" / "assets" / "lucide"

NAME = re.compile(r"[a-z0-9]+(-[a-z0-9]+)*")
ARGS = {"M": 2, "L": 2, "T": 2, "H": 1, "V": 1, "C": 6, "S": 4, "Q": 4, "A": 7, "Z": 0}
NUMBER = re.compile(r"[+-]?(?:\d+\.?\d*|\.\d+)(?:[eE][+-]?\d+)?")


def fetch(tarball):
    if tarball:
        return Path(tarball).read_bytes()
    with urllib.request.urlopen(URL, timeout=60) as response:
        return response.read()


def check_integrity(data):
    algorithm, expected = INTEGRITY.split("-", 1)
    actual = base64.b64encode(hashlib.new(algorithm, data).digest()).decode()
    if actual != expected:
        sys.exit(f"Prüfsumme passt nicht: {algorithm}-{actual}")


def read_members(data):
    wanted = {"package/icon-nodes.json", "package/tags.json", "package/package.json", "package/LICENSE"}
    found = {}
    with tarfile.open(fileobj=io.BytesIO(data), mode="r:gz") as archive:
        for member in archive:
            if member.name in wanted and member.isfile():
                found[member.name] = archive.extractfile(member).read()
    missing = wanted - found.keys()
    if missing:
        sys.exit(f"Im Archiv fehlt: {sorted(missing)}")
    return found


def number(text):
    """Kürzeste Schreibweise einer Zahl aus der SVG, ohne den Wert zu ändern (nur Text, keine Gleitkommarechnung)."""
    if "e" in text.lower():
        raise ValueError(f"Exponent nicht vorgesehen: {text}")
    sign = ""
    if text[0] in "+-":
        sign = "-" if text[0] == "-" else ""
        text = text[1:]
    whole, _, frac = text.partition(".")
    whole = whole.lstrip("0")
    frac = frac.rstrip("0")
    result = whole + ("." + frac if frac else "")
    if not result:
        return "0"
    return sign + result


def fmt(value):
    """Zahl aus einer Rechnung (Kreise, Rechtecke) in kurzer Form, auf 4 Stellen gerundet."""
    text = f"{value:.4f}".rstrip("0").rstrip(".")
    if text in ("-0", ""):
        text = "0"
    return number(text)


def tokens(d):
    """Zerlegt Pfaddaten in Befehle mit Argumenten (Zahlen als Text); Flags von Bögen auch ohne Trennzeichen."""
    i = 0
    n = len(d)
    result = []
    command = None
    args = []

    def skip():
        nonlocal i
        while i < n and (d[i].isspace() or d[i] == ","):
            i += 1

    while True:
        skip()
        if i >= n:
            break
        c = d[i]
        if c.upper() in ARGS and c.isalpha():
            command = c
            i += 1
            if c.upper() == "Z":
                result.append((c, []))
            continue
        if command is None or command.upper() == "Z":
            raise ValueError(f"Zahl ohne Befehl in {d!r}")
        count = ARGS[command.upper()]
        args = []
        for k in range(count):
            skip()
            if command.upper() == "A" and k in (3, 4):
                if i >= n or d[i] not in "01":
                    raise ValueError(f"Flag erwartet in {d!r}")
                args.append(d[i])
                i += 1
                continue
            match = NUMBER.match(d, i)
            if not match:
                raise ValueError(f"Zahl erwartet bei {i} in {d!r}")
            args.append(number(match.group(0)))
            i = match.end()
        result.append((command, args))
        # Weitere Zahlenpaare nach einem Moveto sind Linien (SVG).
        if command == "M":
            command = "L"
        elif command == "m":
            command = "l"
    return result


def join(command, args):
    out = command
    for k, arg in enumerate(args):
        if k > 0 and not arg.startswith("-"):
            out += " "
        out += arg
    return out


def path_data(d):
    """Pfad eines Elements mit einem Befehl je Abschnitt; das erste Moveto absolut, damit Elemente aneinanderpassen."""
    parts = tokens(d)
    if not parts or parts[0][0] not in "Mm":
        raise ValueError(f"Pfad beginnt nicht mit Moveto: {d!r}")
    parts[0] = ("M", parts[0][1])
    return "".join(join(c, a) for c, a in parts)


def f(attrs, key, default=None):
    if key not in attrs:
        if default is None:
            raise ValueError(f"Attribut {key} fehlt: {attrs}")
        return default
    return float(attrs[key])


def ellipse(cx, cy, rx, ry):
    return (
        f"M{fmt(cx - rx)} {fmt(cy)}a{fmt(rx)} {fmt(ry)} 0 1 0 {fmt(2 * rx)} 0"
        f"a{fmt(rx)} {fmt(ry)} 0 1 0 {fmt(-2 * rx)} 0z"
    )


def rect(attrs):
    x, y = f(attrs, "x", 0.0), f(attrs, "y", 0.0)
    w, h = f(attrs, "width"), f(attrs, "height")
    rx = attrs.get("rx")
    ry = attrs.get("ry")
    rx = float(rx) if rx is not None else (float(ry) if ry is not None else 0.0)
    ry = float(ry) if ry is not None else rx
    rx, ry = min(rx, w / 2), min(ry, h / 2)
    if rx <= 0 or ry <= 0:
        return f"M{fmt(x)} {fmt(y)}h{fmt(w)}v{fmt(h)}h{fmt(-w)}z"
    iw, ih = w - 2 * rx, h - 2 * ry
    a = f"a{fmt(rx)} {fmt(ry)} 0 0 1 "
    return (
        f"M{fmt(x + rx)} {fmt(y)}h{fmt(iw)}{a}{fmt(rx)} {fmt(ry)}v{fmt(ih)}{a}{fmt(-rx)} {fmt(ry)}"
        f"h{fmt(-iw)}{a}{fmt(-rx)} {fmt(-ry)}v{fmt(-ih)}{a}{fmt(rx)} {fmt(-ry)}z"
    )


def points(attrs, close):
    values = [number(v) for v in NUMBER.findall(attrs["points"])]
    if len(values) < 4 or len(values) % 2:
        raise ValueError(f"Punkte passen nicht: {attrs}")
    pairs = [values[k : k + 2] for k in range(0, len(values), 2)]
    out = join("M", pairs[0]) + "".join(join("L", p) for p in pairs[1:])
    return out + ("z" if close else "")


def element(tag, attrs):
    # Gefüllt sind in Lucide nur kleine Punkte (Kreise bis r = 1): Ein Strich der Breite 2 deckt sie ganz, so reicht
    # ein Strich für alles. Größere Flächen wären ein neuer Fall, den das Zeichnen in Atrium nicht kennt.
    fill = attrs.get("fill")
    if fill not in (None, "none") and not (tag == "circle" and float(attrs["r"]) <= 1):
        raise ValueError(f"Gefülltes Element nicht vorgesehen: {tag} {attrs}")
    if tag == "path":
        return path_data(attrs["d"])
    if tag == "circle":
        r = f(attrs, "r")
        return ellipse(f(attrs, "cx", 0.0), f(attrs, "cy", 0.0), r, r)
    if tag == "ellipse":
        return ellipse(f(attrs, "cx", 0.0), f(attrs, "cy", 0.0), f(attrs, "rx"), f(attrs, "ry"))
    if tag == "rect":
        return rect(attrs)
    if tag == "line":
        start = [fmt(f(attrs, "x1", 0.0)), fmt(f(attrs, "y1", 0.0))]
        end = [fmt(f(attrs, "x2", 0.0)), fmt(f(attrs, "y2", 0.0))]
        return join("M", start) + join("L", end)
    if tag == "polyline":
        return points(attrs, close=False)
    if tag == "polygon":
        return points(attrs, close=True)
    raise ValueError(f"Element nicht vorgesehen: {tag}")


def tags_of(tags):
    seen = set()
    result = []
    for tag in tags:
        tag = " ".join(str(tag).split())
        key = tag.lower()
        if not tag or key in seen or any(c in tag for c in ",\t#"):
            continue
        seen.add(key)
        result.append(tag)
    return result


def main():
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--tarball", help=f"schon geladenes lucide-static-{VERSION}.tgz statt des Downloads")
    options = parser.parse_args()

    data = fetch(options.tarball)
    check_integrity(data)
    members = read_members(data)
    package = json.loads(members["package/package.json"])
    if package.get("version") != VERSION or package.get("license") != "ISC":
        sys.exit(f"Unerwartetes Paket: {package.get('version')} {package.get('license')}")
    nodes = json.loads(members["package/icon-nodes.json"])
    tags = json.loads(members["package/tags.json"])

    lines = [
        f"# Lucide {VERSION} (npm lucide-static), Lizenz: LICENSE.txt. Erzeugt von tools/lucide/build_lucide.py,",
        "# nicht von Hand ändern. Je Zeile: name<TAB>Suchbegriffe (Kommas)<TAB>Pfaddaten im 24er Raster.",
    ]
    for name in sorted(nodes):
        if not NAME.fullmatch(name) or len(name) > 64:
            sys.exit(f"Ungültiger Name: {name!r}")
        d = "".join(element(tag, attrs) for tag, attrs in nodes[name])
        if "\t" in d or "\n" in d:
            sys.exit(f"Trennzeichen in Pfaddaten: {name}")
        lines.append(f"{name}\t{','.join(tags_of(tags.get(name, [])))}\t{d}")

    OUT_DIR.mkdir(parents=True, exist_ok=True)
    (OUT_DIR / "icons.txt").write_text("\n".join(lines) + "\n", encoding="utf-8", newline="\n")
    license_text = members["package/LICENSE"].decode("utf-8").rstrip() + "\n"
    (OUT_DIR / "LICENSE.txt").write_text(license_text, encoding="utf-8", newline="\n")
    print(f"{len(lines) - 2} Symbole, {(OUT_DIR / 'icons.txt').stat().st_size} Bytes")


if __name__ == "__main__":
    main()
