"""Schreibt die Lucide-Symbole der Oberfläche (Menüs, Knöpfe, Listen) als VectorDrawables nach
app/src/main/res/drawable/lu_<name>.xml (Schritt 24). Quelle ist assets/lucide/icons.txt (Lucide, ISC);
Strich weiß, Breite 2 im 24er Raster, runde Enden. Getönt wird in Compose. Aufruf: python3 tools/lucide/build_ui_icons.py"""
import pathlib

ROOT = pathlib.Path(__file__).resolve().parents[2]
SRC = ROOT / "app/src/main/assets/lucide/icons.txt"
OUT = ROOT / "app/src/main/res/drawable"
NAMES = [
    "app-window", "arrow-down", "arrow-up", "check", "chevron-down", "chevron-right", "chevron-up", "eye", "eye-off",
    "folder", "folder-open", "folder-output", "folder-plus", "grip-horizontal", "house", "image", "info", "layout-grid",
    "minus", "pause", "pencil", "play", "plus", "search", "trash", "x",
]

paths = {}
for line in SRC.read_text(encoding="utf-8").splitlines():
    if line.startswith("#") or not line.strip():
        continue
    name, _, d = line.split("\t", 2)
    paths[name] = d
for n in NAMES:
    d = paths[n]
    xml = ('<?xml version="1.0" encoding="utf-8"?>\n'
           f'<!-- Lucide „{n}“ (ISC), erzeugt von tools/lucide/build_ui_icons.py, nicht von Hand ändern. -->\n'
           '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
           '    android:width="24dp"\n    android:height="24dp"\n'
           '    android:viewportWidth="24"\n    android:viewportHeight="24">\n'
           f'    <path\n        android:pathData="{d}"\n        android:strokeColor="#FFFFFFFF"\n'
           '        android:strokeWidth="2"\n        android:strokeLineCap="round"\n        android:strokeLineJoin="round" />\n'
           '</vector>\n')
    (OUT / f"lu_{n.replace('-', '_')}.xml").write_text(xml, encoding="utf-8", newline="\n")
print(len(NAMES), "Symbole")
