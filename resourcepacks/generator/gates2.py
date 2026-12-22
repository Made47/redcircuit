"""Bramki (nowy wygląd): płytka, przewody/strzałki z układu oryginału, symbol logiczny zamiast napisu.
Układ w jednostkach 0..32 (siatka oryginału), rysowane w 512 i zmniejszane do 16/32/64."""
import math, glob, os
import numpy as np
from PIL import Image
from eng import Canvas, hx, sh, mix, CLEAR
from base import GR, DARK, GR_T
import gates as G0

O16 = G0.O16
PANEL = hx('202124')
DIM = hx('a8acb4')


def plate(cv):
    n, L = cv.n, cv.L
    cv.fill_px(0, 0, n, n, GR)
    cv.linear_dither(0, 0, 32, 32, GR, GR_T, density=0.10, length_u=3.0)
    cv.outline_px(0, 0, n, n, DARK)
    cv.bevel_px(L, L, n - L, n - L, sh(GR, 22), sh(GR, -14))


def wires(cv, px, cb):
    L = cv.L
    for c, pts in G0.components(px, cb):
        col = c[:3] + (255,)
        xs = [p[0] for p in pts]; ys = [p[1] for p in pts]
        bx0, by0, bx1, by1 = min(xs), min(ys), max(xs) + 1, max(ys) + 1
        if len(pts) == (bx1 - bx0) * (by1 - by0):
            # przyciągnięcie do siatki 16x (parzyste jednostki), żeby 16x miało pełne piksele
            bx0, by0 = 2 * (bx0 // 2), 2 * (by0 // 2)
            bx1, by1 = 2 * (-(-bx1 // 2)), 2 * (-(-by1 // 2))
            X0, Y0, X1, Y1 = cv.box(bx0, by0, bx1, by1)
            # rowek pod przewodem + przewód z jasną górą/lewą
            cv.fill_px(X0, Y0, X1, Y1, col)
            if (X1 - X0) > 2 * L and (Y1 - Y0) > 2 * L:
                cv.bevel_px(X0, Y0, X1, Y1, sh(col, 34), sh(col, -38))
        else:
            hp = G0.scan_poly(pts) or G0.hull([(x + dx, y + dy) for (x, y) in pts for dx in (0, 1) for dy in (0, 1)])
            # symetria: strzałka odbita względem osi bramki (x=16 dla góry/dołu, y=16 dla boków)
            cx = (bx0 + bx1) / 2; cy = (by0 + by1) / 2
            if abs(cx - 16) <= abs(cy - 16):
                mp = [(32 - x, y) for (x, y) in hp]
            else:
                mp = [(x, 32 - y) for (x, y) in hp]
            cov = cv._cover(lambda d, s: (d.polygon([(x * s, y * s) for x, y in hp], fill=255),
                                          d.polygon([(x * s, y * s) for x, y in mp], fill=255)))
            cv.shade(cov, col, mix(col, GR, 0.5))
            full = np.all(cv.a == np.array(col, np.uint8), axis=2)
            up = np.zeros_like(full); up[L:] = full[:-L]
            cv.a[full & ~up] = sh(col, 40)


# ------------------------------------------------------------------ symbole (wyjście u góry, wejścia u dołu)
def sym_pts(box, pts):
    x0, y0, x1, y1 = box
    s = min(x1 - x0, y1 - y0)
    ox = (x0 + x1) / 2 - s / 2; oy = (y0 + y1) / 2 - s / 2
    return [(ox + u * s, oy + v * s) for (u, v) in pts]


def arc(cx, cy, rx, ry, a0, a1, k=18):
    return [(cx + rx * math.cos(a), cy + ry * math.sin(a)) for a in np.linspace(a0, a1, k)]


def body_and():
    return [(0.2, 0.92), (0.2, 0.55)] + arc(0.5, 0.55, 0.3, 0.33, math.pi, 2 * math.pi) + [(0.8, 0.92)]


def body_or():
    left = [(0.2 + 0.3 * (1 - math.cos(t * math.pi / 2)) ** 1.0 * 0, 0) for t in range(1)]
    pts = [(0.18, 0.92)]
    pts += [(0.18 + 0.32 * (t ** 1.6), 0.92 - 0.72 * t) for t in np.linspace(0.05, 1, 12)]
    pts += [(0.82 - 0.32 * (t ** 1.6), 0.92 - 0.72 * t) for t in np.linspace(1, 0.05, 12)]
    pts += [(0.82, 0.92)] + arc(0.5, 1.12, 0.32, 0.26, -0.2 * math.pi + 0.0, -0.8 * math.pi, 10)
    return pts


def symbol(cv, kind, box, col, name):
    S = lambda pts: sym_pts(box, pts)
    x0, y0, x1, y1 = box
    s = min(x1 - x0, y1 - y0)
    L = cv.L
    dark = PANEL
    lit = col
    bubble = lambda: cv.ellipse(*[v for p in S([(0.41, 0.02), (0.59, 0.2)]) for v in p], lit, mix(lit, dark))
    if kind in ('and', 'nand'):
        cv.poly(S(body_and() if kind == 'and' else [(u, v + 0.06) for u, v in body_and()]), lit, mix(lit, dark))
        if kind == 'nand': bubble()
    elif kind in ('or', 'nor', 'xor', 'xnor'):
        sh_ = 0.06 if kind in ('nor', 'xnor') else 0
        sh2 = -0.06 if kind in ('xor', 'xnor') else 0
        cv.poly(S([(u, v + sh_ + sh2) for u, v in body_or()]), lit, mix(lit, dark))
        if kind in ('xor', 'xnor'):
            cv.thick(S(arc(0.5, 1.13 + sh_, 0.34, 0.2, -0.18 * math.pi, -0.82 * math.pi, 12)), cv.L, lit)
        if kind in ('nor', 'xnor'): bubble()
    elif kind in ('not', 'buffer'):
        top = 0.22 if kind == 'not' else 0.06
        cv.poly(S([(0.18, 0.94), (0.82, 0.94), (0.5, top)]), lit, mix(lit, dark))
        if kind == 'not': bubble()
    elif kind == 'toggle':
        on = '_on' in name
        cv.poly(S([(0.32, 0.08), (0.68, 0.08), (0.68, 0.92), (0.32, 0.92)]), sh(DIM, -60), None)
        k = [(0.36, 0.12), (0.64, 0.12), (0.64, 0.5), (0.36, 0.5)] if on else [(0.36, 0.5), (0.64, 0.5), (0.64, 0.88), (0.36, 0.88)]
        cv.poly(S(k), lit, mix(lit, dark))
    elif kind == 'randomizer':
        cv.poly(S([(0.14, 0.14), (0.86, 0.14), (0.86, 0.86), (0.14, 0.86)]), lit, mix(lit, dark))
        for (u, v) in ((0.32, 0.32), (0.5, 0.5), (0.68, 0.68)):
            cv.ellipse(*[c for p in S([(u - 0.09, v - 0.09), (u + 0.09, v + 0.09)]) for c in p], dark, mix(lit, dark))
    elif kind == 'rs_latch':
        cv.poly(S([(0.16, 0.1), (0.84, 0.1), (0.84, 0.38), (0.16, 0.38)]), lit, mix(lit, dark))
        cv.poly(S([(0.16, 0.62), (0.84, 0.62), (0.84, 0.9), (0.16, 0.9)]), lit, mix(lit, dark))
        cv.thick(S([(0.3, 0.38), (0.7, 0.62)]), max(cv.L, cv.p(1.0)), lit)
        cv.thick(S([(0.7, 0.38), (0.3, 0.62)]), max(cv.L, cv.p(1.0)), lit)
    elif kind == 'sequencer':
        on = '_on' in name
        for i, (u, v) in enumerate(((0.5, 0.14), (0.86, 0.5), (0.5, 0.86), (0.14, 0.5))):
            c = lit if (i == 0 and on) or (not on and i == 0) else sh(DIM, -55)
            cv.ellipse(*[q for p in S([(u - 0.13, v - 0.13), (u + 0.13, v + 0.13)]) for q in p], c if i == 0 else sh(DIM, -55), None)
        cv.thick(S(arc(0.5, 0.5, 0.36, 0.36, -0.35 * math.pi, 0.15 * math.pi, 10)), max(cv.L, cv.p(1.0)), lit)
    elif kind == 'pulse':
        cv.thick(S([(0.06, 0.8), (0.32, 0.8), (0.32, 0.2), (0.68, 0.2), (0.68, 0.8), (0.94, 0.8)]), max(cv.L, cv.p(1.4)), lit)
    elif kind == 'counter':
        zero = 'zero' in name
        for i, hgt in enumerate((0.3, 0.55, 0.8)):
            u = 0.16 + i * 0.27
            c = sh(DIM, -55) if zero else lit
            cv.poly(S([(u, 0.9 - hgt), (u + 0.18, 0.9 - hgt), (u + 0.18, 0.9), (u, 0.9)]), c, None)
    elif kind == 'state_cell':
        mirrored = 'mirrored' in name
        cv.poly(S([(0.14, 0.14), (0.86, 0.14), (0.86, 0.86), (0.14, 0.86)]), lit, mix(lit, dark))
        cv.poly(S([(0.3, 0.3), (0.7, 0.3), (0.7, 0.7), (0.3, 0.7)]), dark, None)
        u = 0.62 if mirrored else 0.38
        cv.ellipse(*[q for p in S([(u - 0.1, 0.4), (u + 0.1, 0.6)]) for q in p], lit, None)
    elif kind == 'synchronizer':
        cv.thick(S([(0.14, 0.9), (0.5, 0.4)]), max(cv.L, cv.p(1.2)), lit)
        cv.thick(S([(0.86, 0.9), (0.5, 0.4)]), max(cv.L, cv.p(1.2)), lit)
        cv.poly(S([(0.5, 0.06), (0.74, 0.38), (0.26, 0.38)]), lit, mix(lit, dark))
    elif kind == 'timer':
        cv.ellipse(*[q for p in S([(0.1, 0.1), (0.9, 0.9)]) for q in p], lit, mix(lit, dark))
        cv.ellipse(*[q for p in S([(0.24, 0.24), (0.76, 0.76)]) for q in p], dark, mix(lit, dark))
        cv.thick(S([(0.5, 0.5), (0.5, 0.3)]), max(cv.L, cv.p(1.0)), lit)
        cv.thick(S([(0.5, 0.5), (0.66, 0.5)]), max(cv.L, cv.p(1.0)), lit)


def gate(n, name):
    im = Image.open(O16 + name + '.png').convert('RGBA')
    px, cb = G0.analyse(im)
    cv = Canvas(n, units=32, seed=sum(map(ord, name)))
    plate(cv)
    box = (6.0, 8.0, 26.0, 24.0)
    X0, Y0, X1, Y1 = cv.box(*box)
    L = cv.L
    if cb:
        cv.bevel_px(X0 - L, Y0 - L, X1 + L, Y1 + L, sh(GR, -18), sh(GR, 30))
        cv.fill_px(X0, Y0, X1, Y1, PANEL)
    wires(cv, px, cb)
    if cb:
        cv.fill_px(X0, Y0, X1, Y1, PANEL)
        inside = px[cb[1]:cb[3], cb[0]:cb[2]].reshape(-1, 4)
        cols = {}
        for c in map(tuple, inside):
            if c[3] and abs(c[0] - 40) + abs(c[1] - 40) + abs(c[2] - 42) >= 10:
                cols[c] = cols.get(c, 0) + 1
        tc = max(cols, key=cols.get)[:3] + (255,) if cols else DIM
        if G0.gray(tc): tc = DIM
        k = G0.kind_of(name)
        if k:
            symbol(cv, k, (box[0] + 2.0, box[1] + 2.0, box[2] - 2.0, box[3] - 2.0), tc, name)
    return cv


def wireless_top(n, name):
    """Wierzch nadajnika/odbiornika: fale, antena, strzałka (do urządzenia: odbiór, od urządzenia: nadawanie)."""
    rx = 'receiver' in name
    acc = hx('4a86d8') if rx else hx('d8463a')
    cv = Canvas(n, units=32, seed=7)
    plate(cv)
    L = cv.L
    w = max(L, cv.p(1.4))
    for r in (5.5, 9.5):
        cv.thick(arc(16, 13, r, r * 0.8, math.pi * 1.15, math.pi * 1.85, 16), w, acc, mix(acc, GR, 0.5))
    X0, Y0, X1, Y1 = cv.box(12, 14, 20, 28)
    cv.bevel_px(X0 - L, Y0 - L, X1 + L, Y1 + L, sh(GR, -18), sh(GR, 30))
    cv.fill_px(X0, Y0, X1, Y1, PANEL)
    cv.thick([(16, 6.5), (16, 14)], max(L, cv.p(1.6)), hx('c8ccd2'))
    cv.ellipse(14.6, 4.6, 17.4, 7.4, acc, mix(acc, GR))
    if rx:
        cv.poly([(16, 26), (19, 21.5), (17.2, 21.5), (17.2, 16.5), (14.8, 16.5), (14.8, 21.5), (13, 21.5)], acc, mix(acc, PANEL))
    else:
        cv.poly([(16, 16), (19, 20.5), (17.2, 20.5), (17.2, 26), (14.8, 26), (14.8, 20.5), (13, 20.5)], acc, mix(acc, PANEL))
    return cv


def build(n):
    out = {}
    for f in sorted(glob.glob(O16 + 'gate_*.png')):
        name = os.path.basename(f)[:-4]
        if name == 'gate_side': continue
        out[name] = gate(n * 2, name).image()   # siatka 32 jednostek: n*2 przy n = rozdzielczość 16-jednostkowa
    for name in ('wireless_receiver_top', 'wireless_transmitter_top'):
        out[name] = wireless_top(n * 2, name).image()
    return out
