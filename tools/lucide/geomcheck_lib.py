"""Vergleicht die Geometrie der Original-Elemente (icon-nodes.json) mit den Pfaddaten in icons.txt."""
import sys, tarfile, json, math, re
import numpy as np

NUM = re.compile(r"[+-]?(?:\d+\.?\d*|\.\d+)(?:[eE][+-]?\d+)?")
ARGS = {"M": 2, "L": 2, "T": 2, "H": 1, "V": 1, "C": 6, "S": 4, "Q": 4, "A": 7, "Z": 0}

def tokenize(d):
    i, n, out, cmd = 0, len(d), [], None
    while True:
        while i < n and (d[i].isspace() or d[i] == ","): i += 1
        if i >= n: break
        c = d[i]
        if c.isalpha():
            cmd = c; i += 1
            if c.upper() == "Z": out.append((c, []))
            continue
        cnt = ARGS[cmd.upper()]; args = []
        for k in range(cnt):
            while i < n and (d[i].isspace() or d[i] == ","): i += 1
            if cmd.upper() == "A" and k in (3, 4):
                args.append(float(d[i])); i += 1; continue
            m = NUM.match(d, i); args.append(float(m.group(0))); i = m.end()
        out.append((cmd, args))
        if cmd == "M": cmd = "L"
        elif cmd == "m": cmd = "l"
    return out

def arc_pts(x1, y1, rx, ry, phi, fa, fs, x2, y2, N=600):
    if rx == 0 or ry == 0 or (x1 == x2 and y1 == y2):
        return [(x1 + (x2 - x1) * t, y1 + (y2 - y1) * t) for t in np.linspace(0, 1, 8)]
    rx, ry = abs(rx), abs(ry); p = math.radians(phi); c, s = math.cos(p), math.sin(p)
    dx, dy = (x1 - x2) / 2, (y1 - y2) / 2
    x1p, y1p = c * dx + s * dy, -s * dx + c * dy
    lam = x1p**2 / rx**2 + y1p**2 / ry**2
    if lam > 1: rx *= math.sqrt(lam); ry *= math.sqrt(lam)
    num = rx*rx*ry*ry - rx*rx*y1p*y1p - ry*ry*x1p*x1p
    den = rx*rx*y1p*y1p + ry*ry*x1p*x1p
    coef = math.sqrt(max(0.0, num / den)) * (-1 if fa == fs else 1)
    cxp, cyp = coef * rx * y1p / ry, -coef * ry * x1p / rx
    cx, cy = c * cxp - s * cyp + (x1 + x2) / 2, s * cxp + c * cyp + (y1 + y2) / 2
    def ang(ux, uy, vx, vy):
        return math.atan2(ux * vy - uy * vx, ux * vx + uy * vy)
    t1 = ang(1, 0, (x1p - cxp) / rx, (y1p - cyp) / ry)
    dt = ang((x1p - cxp) / rx, (y1p - cyp) / ry, (-x1p - cxp) / rx, (-y1p - cyp) / ry)
    if not fs and dt > 0: dt -= 2 * math.pi
    if fs and dt < 0: dt += 2 * math.pi
    pts = []
    for t in np.linspace(0, 1, N):
        a = t1 + dt * t
        ex, ey = rx * math.cos(a), ry * math.sin(a)
        pts.append((c * ex - s * ey + cx, s * ex + c * ey + cy))
    return pts

def flatten(d):
    pts = []; x = y = sx = sy = 0.0; lc = None; lq = None; prev = None
    for cmd, a in tokenize(d):
        C = cmd.upper(); rel = cmd.islower()
        ox, oy = (x, y) if rel else (0.0, 0.0)
        if C == "M":
            x, y = a[0] + ox, a[1] + oy; sx, sy = x, y; pts.append((x, y))
        elif C == "L":
            nx, ny = a[0] + ox, a[1] + oy; pts += [(x + (nx - x) * t, y + (ny - y) * t) for t in np.linspace(0, 1, 12)]; x, y = nx, ny
        elif C == "H":
            nx = a[0] + (x if rel else 0); pts += [(x + (nx - x) * t, y) for t in np.linspace(0, 1, 12)]; x = nx
        elif C == "V":
            ny = a[0] + (y if rel else 0); pts += [(x, y + (ny - y) * t) for t in np.linspace(0, 1, 12)]; y = ny
        elif C in "CS":
            if C == "C":
                c1 = (a[0] + ox, a[1] + oy); c2 = (a[2] + ox, a[3] + oy); e = (a[4] + ox, a[5] + oy)
            else:
                c1 = (2 * x - lc[0], 2 * y - lc[1]) if prev in "CS" else (x, y)
                c2 = (a[0] + ox, a[1] + oy); e = (a[2] + ox, a[3] + oy)
            for t in np.linspace(0, 1, 24):
                u = 1 - t
                pts.append((u**3 * x + 3 * u * u * t * c1[0] + 3 * u * t * t * c2[0] + t**3 * e[0],
                            u**3 * y + 3 * u * u * t * c1[1] + 3 * u * t * t * c2[1] + t**3 * e[1]))
            lc = c2; x, y = e
        elif C in "QT":
            if C == "Q":
                q = (a[0] + ox, a[1] + oy); e = (a[2] + ox, a[3] + oy)
            else:
                q = (2 * x - lq[0], 2 * y - lq[1]) if prev in "QT" else (x, y)
                e = (a[0] + ox, a[1] + oy)
            for t in np.linspace(0, 1, 24):
                u = 1 - t
                pts.append((u * u * x + 2 * u * t * q[0] + t * t * e[0], u * u * y + 2 * u * t * q[1] + t * t * e[1]))
            lq = q; x, y = e
        elif C == "A":
            e = (a[5] + ox, a[6] + oy)
            pts += arc_pts(x, y, a[0], a[1], a[2], int(a[3]), int(a[4]), e[0], e[1]); x, y = e
        elif C == "Z":
            pts += [(x + (sx - x) * t, y + (sy - y) * t) for t in np.linspace(0, 1, 12)]; x, y = sx, sy
        prev = C
    return pts

def g(a, k, dflt=0.0):
    return float(a.get(k, dflt))

def original(tag, a):
    if tag == "path": return flatten(a["d"])
    if tag in ("circle", "ellipse"):
        rx = g(a, "r") if tag == "circle" else g(a, "rx"); ry = g(a, "r") if tag == "circle" else g(a, "ry")
        return [(g(a, "cx") + rx * math.cos(t), g(a, "cy") + ry * math.sin(t)) for t in np.linspace(0, 2 * math.pi, 96)]
    if tag == "line":
        return [(g(a,"x1") + (g(a,"x2")-g(a,"x1"))*t, g(a,"y1") + (g(a,"y2")-g(a,"y1"))*t) for t in np.linspace(0,1,24)]
    if tag in ("polyline", "polygon"):
        v = [float(z) for z in NUM.findall(a["points"])]; P = list(zip(v[::2], v[1::2]))
        if tag == "polygon": P.append(P[0])
        out = []
        for (x1,y1),(x2,y2) in zip(P, P[1:]): out += [(x1+(x2-x1)*t, y1+(y2-y1)*t) for t in np.linspace(0,1,12)]
        return out
    if tag == "rect":
        x, y, w, h = g(a,"x"), g(a,"y"), g(a,"width"), g(a,"height")
        rx = a.get("rx"); ry = a.get("ry")
        rx = float(rx) if rx is not None else (float(ry) if ry is not None else 0.0)
        ry = float(ry) if ry is not None else rx
        rx, ry = min(rx, w/2), min(ry, h/2)
        out = []
        # Kanten
        for t in np.linspace(0,1,24):
            out += [(x+rx+(w-2*rx)*t, y), (x+rx+(w-2*rx)*t, y+h), (x, y+ry+(h-2*ry)*t), (x+w, y+ry+(h-2*ry)*t)]
        for (ccx, ccy, a0) in ((x+w-rx, y+ry, -math.pi/2), (x+w-rx, y+h-ry, 0), (x+rx, y+h-ry, math.pi/2), (x+rx, y+ry, math.pi)):
            out += [(ccx + rx*math.cos(a0+t), ccy + ry*math.sin(a0+t)) for t in np.linspace(0, math.pi/2, 24)]
        return out
    raise ValueError(tag)

def hausdorff(A, B):
    A = np.array(A); B = np.array(B)
    best = 0.0
    for X, Y in ((A, B), (B, A)):
        m = 0.0
        for i in range(0, len(X), 2000):
            d = np.sqrt(((X[i:i+2000, None, :] - Y[None, :, :])**2).sum(-1)).min(1)
            m = max(m, d.max())
        best = max(best, m)
    return best


def flatten_poly(d):
    return flatten(d)
def original_poly(tag, a):
    if tag in ("circle", "ellipse"):
        rx = g(a, "r") if tag == "circle" else g(a, "rx"); ry = g(a, "r") if tag == "circle" else g(a, "ry")
        return [(g(a, "cx") + rx * math.cos(t), g(a, "cy") + ry * math.sin(t)) for t in np.linspace(0, 2 * math.pi, 2000)]
    if tag == "rect":
        x, y, w, h = g(a,"x"), g(a,"y"), g(a,"width"), g(a,"height")
        rx = a.get("rx"); ry = a.get("ry")
        rx = float(rx) if rx is not None else (float(ry) if ry is not None else 0.0)
        ry = float(ry) if ry is not None else rx
        rx, ry = min(rx, w/2), min(ry, h/2)
        out = []
        for (ccx, ccy, a0) in ((x+w-rx, y+ry, -math.pi/2), (x+w-rx, y+h-ry, 0), (x+rx, y+h-ry, math.pi/2), (x+rx, y+ry, math.pi)):
            out += [(ccx + rx*math.cos(a0+t), ccy + ry*math.sin(a0+t)) for t in np.linspace(0, math.pi/2, 200)]
        out.append(out[0]); return out
    return original(tag, a)
