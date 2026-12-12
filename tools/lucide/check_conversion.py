"""Prüft je Element: Pfade gleich (absolut gerechnet), andere Elemente geometrisch (dicht abgetastet)."""
# Aufruf aus dem Repo (braucht numpy): python3 -I tools/lucide/check_conversion.py lucide-static-<VERSION>.tgz tools/lucide/build_lucide.py (Dauer ca. 7 min)
import sys, tarfile, json, math, importlib.util
import numpy as np
sys.path.insert(0, __import__("os").path.dirname(__import__("os").path.abspath(__file__)))
import geomcheck_lib as G
spec = importlib.util.spec_from_file_location("build", sys.argv[2]); B = importlib.util.module_from_spec(spec); spec.loader.exec_module(B)

def absolute(d):
    out = []; x = y = sx = sy = 0.0
    for cmd, a in G.tokenize(d):
        C = cmd.upper(); rel = cmd.islower(); ox, oy = (x, y) if rel else (0.0, 0.0)
        if C == "Z": out.append(("Z",)); x, y = sx, sy; continue
        if C == "H": x = a[0] + (x if rel else 0); out.append(("L", x, y)); continue
        if C == "V": y = a[0] + (y if rel else 0); out.append(("L", x, y)); continue
        if C == "A":
            x, y = a[5] + ox, a[6] + oy; out.append(("A", a[0], a[1], a[2], a[3], a[4], x, y)); continue
        pts = [a[k] + (ox if k % 2 == 0 else oy) for k in range(len(a))]
        out.append((C, *pts)); x, y = pts[-2], pts[-1]
        if C == "M": sx, sy = x, y
    return out

def dense(pts, step=0.02):
    out = []
    for (x1, y1), (x2, y2) in zip(pts, pts[1:]):
        n = max(1, int(math.hypot(x2 - x1, y2 - y1) / step))
        out += [(x1 + (x2 - x1) * t / n, y1 + (y2 - y1) * t / n) for t in range(n)]
    out.append(pts[-1]); return out

t = tarfile.open(sys.argv[1])
nodes = json.loads(t.extractfile("package/icon-nodes.json").read())
bad_path = 0; worst = []
for name in sorted(nodes):
    for tag, a in nodes[name]:
        d = B.element(tag, a)
        if tag == "path":
            A1, A2 = absolute(a["d"]), absolute(d)
            # H/V werden zu L; Abgleich numerisch
            ok = len(A1) == len(A2) and all(p[0] == q[0] and len(p) == len(q) and all(abs(u - v) < 1e-9 for u, v in zip(p[1:], q[1:])) for p, q in zip(A1, A2))
            if not ok:
                bad_path += 1
                if bad_path < 5: print("PFAD ABWEICHEND", name, a["d"], d)
            continue
        O = dense(G.original_poly(tag, a)); P = dense(G.flatten_poly(d))
        O, P = np.array(O), np.array(P)
        h = 0.0
        for X, Y in ((O, P), (P, O)):
            for i in range(0, len(X), 500):
                h = max(h, np.sqrt(((X[i:i+500, None, :] - Y[None, :, :])**2).sum(-1)).min(1).max())
        worst.append((round(float(h), 4), name, tag))
worst.sort(reverse=True)
print("Pfade abweichend:", bad_path)
print("Andere Elemente:", len(worst), "größte Abweichung:", worst[:6])
