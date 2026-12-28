"""Przedmioty - nowe wzory (jednostki 0..16), rysowane w 512 i zmniejszane do 16/32/64.
Światło z lewej-góry: fasety jasna/bazowa/ciemna, obrys o grubości 1 piksela celu."""
import os
import math
import numpy as np
import eng
from PIL import Image
from eng import Canvas, hx, sh, mix, CLEAR
from items import pal, outline, mask_of

C = lambda: None


def fill(cv, pts, c):
    return cv.poly(pts, c, None, lo=0.5, hi=0.5)[0]


def disc(cv, cx, cy, r, c):
    return cv.ellipse(cx - r, cy - r, cx + r, cy + r, c, None, lo=0.5, hi=0.5)[0]


def coords(cv):
    U = cv.U
    yy, xx = np.mgrid[0:cv.n, 0:cv.n]
    return (xx + .5) / U, (yy + .5) / U


def facet(cv, m, base, light, dark, cx, cy, t=1.2, ang=(1, 1)):
    """Trzy pasma światła wzdłuż kierunku (lewa-góra jasno)."""
    X, Y = coords(cv)
    p = (X - cx) * ang[0] + (Y - cy) * ang[1]
    cv.a[m] = base
    cv.a[m & (p < -t)] = light
    cv.a[m & (p > t)] = dark


def rim(cv, m, light, dark):
    """Krawędź kształtu: jasna u góry/lewej, ciemna u dołu/prawej (szerokość L)."""
    L = cv.L
    up = np.zeros_like(m); up[L:] = m[:-L]
    lf = np.zeros_like(m); lf[:, L:] = m[:, :-L]
    dn = np.zeros_like(m); dn[:-L] = m[L:]
    rt = np.zeros_like(m); rt[:, :-L] = m[:, L:]
    if light is not None: cv.a[m & (~up | ~lf)] = light
    if dark is not None: cv.a[m & (~dn | ~rt) & up & lf] = dark


def line(cv, pts, c, w_u=None):
    w = cv.L if w_u is None else max(cv.L, cv.p(w_u))
    cv.thick(pts, w, c)


MAT = {  # baza, jasny, ciemny, połysk
    'azurite': ('2f86e0', '6fb6ff', '1a4fa0', 'd8f0ff'),
    'brass': ('d9b048', 'f2d27a', '9a7424', 'fff0b8'), 'copper': ('d27a44', 'f0a070', '8e4520', 'ffd0b0'),
    'diamond': ('4fd8d0', '9af2ec', '1f9a96', 'e8fffd'), 'gold': ('f0c33c', 'ffe27a', 'b0861a', 'fff6c8'),
    'iron': ('c4c8ce', 'e8ebef', '868b93', 'ffffff'), 'netherite': ('4d4549', '6e6469', '2a2427', '948a8f'),
    'silver': ('c8d4e0', 'eaf1f8', '8896a6', 'ffffff'), 'stone': ('8a8a8a', 'ababab', '5e5e5e', 'c8c8c8'),
    'tin': ('c0c6ca', 'e2e6e9', '868c91', 'ffffff'), 'wood': ('a8763a', 'c8965a', '6e4a22', 'e0b880'),
}


def M(name): return tuple(hx(c) for c in MAT[name])


# ------------------------------------------------------------------ zębatka
def gear(n, mat):
    b, l, d, s = M(mat)
    cv = Canvas(n)
    teeth = 8
    pts = []
    for i in range(teeth):
        a = i * 2 * math.pi / teeth - math.pi / 2
        for (da, r) in ((-0.30, 5.0), (-0.17, 7.2), (0.17, 7.2), (0.30, 5.0)):
            pts.append((8 + r * math.cos(a + da), 8 + r * math.sin(a + da)))
    m = fill(cv, pts, b)
    m |= disc(cv, 8, 8, 5.4, b)
    m = cv.a[..., 3] > 0
    facet(cv, m, b, l, d, 8, 8, t=2.2)
    X, Y = coords(cv)
    r = np.hypot(X - 8, Y - 8)
    groove = m & (r > 3.4) & (r < 4.4)
    cv.a[groove & (X + Y < 16)] = d
    cv.a[groove & (X + Y >= 16)] = l
    hole = r < 2.0
    cv.a[hole] = CLEAR
    hr = (r >= 2.0) & (r < 2.0 + cv.L / cv.U)
    cv.a[hr & (X + Y < 16)] = sh(d, -25)
    cv.a[hr & (X + Y >= 16)] = l
    if n >= 256:
        for k in range(4):
            a = k * math.pi / 2 + math.pi / 4
            disc(cv, 8 + 3.0 * math.cos(a), 8 + 3.0 * math.sin(a), 0.45, d)
    m = cv.a[..., 3] > 0
    rim(cv, m & (r > 4.4), s, None)
    outline(cv, sh(d, -60))
    return cv


# ------------------------------------------------------------------ piła ręczna (płatnica)
def handsaw(n, mat):
    b, l, d, s = M(mat)
    cv = Canvas(n)
    blade = [(4.6, 8.4), (13.0, 0.6), (15.4, 3.0), (8.2, 13.4)]
    m = fill(cv, blade, b)
    X, Y = coords(cv)
    cv.a[m & ((X - Y) > 8.2)] = d          # dolna (zębata) część ciemniej
    cv.a[m & ((X - Y) < 3.4)] = l          # grzbiet jaśniej
    for k in range(9):
        t = k / 9
        x, y = 8.2 + (15.4 - 8.2) * t, 13.4 + (3.0 - 13.4) * t
        fill(cv, [(x, y), (x + 0.85, y - 1.1), (x + 0.9, y + 0.15)], d)
    line(cv, [(5.8, 8.6), (13.0, 1.6)], s, 0.5)
    # rękojeść drewniana z otworem
    w, wl, wd, _ = M('wood')
    hm = fill(cv, [(1.0, 11.2), (4.8, 7.4), (8.4, 11.0), (4.6, 14.8), (2.2, 14.8), (1.0, 13.6)], w)
    facet(cv, hm, w, wl, wd, 4.6, 11.2, t=1.2)
    fill(cv, [(3.4, 11.4), (5.0, 9.8), (6.4, 11.2), (4.8, 12.8)], CLEAR)
    for (x, y) in ((6.2, 9.4), (7.0, 10.2)):
        disc(cv, x, y, 0.42, hx('d8dce2'))
    outline(cv, hx('1c1712'))
    return cv


# ------------------------------------------------------------------ pył / kupka
def dust(n, mat, sparkle=True):
    b, l, d, s = M(mat)
    cv = Canvas(n, seed=sum(map(ord, mat)))
    pts = [(1.5, 14.5), (2.4, 12.4), (4.2, 10.6), (5.4, 8.2), (7.2, 6.6), (8.8, 6.4), (10.4, 7.8), (11.8, 9.6), (13.4, 11.4), (14.5, 13.2), (14.8, 14.5)]
    m = fill(cv, pts, b)
    X, Y = coords(cv)
    cv.a[m & (X + Y * 0.5 < 10.6)] = l
    cv.a[m & ((X - 8) * 0.9 + (Y - 10) > 4.0)] = d
    cv.a[m & (Y > 13.6)] = d
    rng = np.random.default_rng(sum(map(ord, mat)) + 5)
    for _ in range(14 if n >= 256 else 0):
        x, y = rng.uniform(3, 13), rng.uniform(8.5, 14)
        if m[int(y * cv.U), int(x * cv.U)]:
            disc(cv, x, y, 0.32, s if rng.random() < 0.5 else d)
    # grudki (czytelne w 16x)
    for (x, y, r) in ((4.6, 12.2, 0.9), (9.4, 11.4, 0.9), (11.8, 13.0, 0.8)):
        g = disc(cv, x, y, r, l)
    # drobinki obok
    for (x, y) in ((2.6, 7.4), (13.4, 7.0)):
        cv.rect(x, y, x + 1, y + 1, l)
    if sparkle and n >= 256:
        for (x, y) in ((7.4, 8.6), (12.2, 10.6)):
            line(cv, [(x - 0.6, y), (x + 0.6, y)], s, 0.3); line(cv, [(x, y - 0.6), (x, y + 0.6)], s, 0.3)
    outline(cv, sh(d, -55))
    return cv


def azurite(n):
    cv = Canvas(n)
    b, l, d, s = hx('2f86e0'), hx('6fb6ff'), hx('1a4fa0'), hx('d8f0ff')
    for (cx, base_y, w, h) in ((5.0, 14.5, 3.4, 9.5), (10.6, 14.5, 3.2, 8.0), (8.0, 14.8, 3.8, 12.6)):
        pts = [(cx - w / 2, base_y), (cx - w / 2, base_y - h + w * 0.55), (cx, base_y - h), (cx + w / 2, base_y - h + w * 0.55), (cx + w / 2, base_y)]
        m = fill(cv, pts, b)
        X, Y = coords(cv)
        cv.a[m & (X < cx - w * 0.12)] = l
        cv.a[m & (X > cx + w * 0.18)] = d
        line(cv, [(cx - w * 0.18, base_y - h + w * 0.9), (cx - w * 0.18, base_y - 1.4)], s, 0.35)
    outline(cv, hx('0c2450'))
    return cv


# ------------------------------------------------------------------ ulepszenia
TIER = {'copper': 'copper', 'iron': 'iron', 'silver': 'silver', 'gold': 'gold', 'diamond': 'diamond', 'netherite': 'netherite'}


def upgrade(n, a, b):
    ba, la, da, _ = M(a)
    bb, lb, db, sb = M(b)
    cv = Canvas(n)
    m = fill(cv, [(2, 1), (14, 1), (15, 2), (15, 14), (14, 15), (2, 15), (1, 14), (1, 2)], bb)
    facet(cv, m, bb, lb, db, 8, 8, t=6.0)
    X, Y = coords(cv)
    band = m & (Y > 10.5)
    cv.a[band] = ba
    cv.a[band & (Y > 13.5)] = da
    cv.a[band & (Y <= 11.5)] = la
    rim(cv, m, sb, db)
    # podwójny szewron w górę (biały, ciemny obrys)
    for oy in (0.0, 3.6):
        ch = [(8, 2.6 + oy), (12.6, 7.2 + oy), (10.8, 9.0 + oy), (8, 6.2 + oy), (5.2, 9.0 + oy), (3.4, 7.2 + oy)]
        big = [(8, 1.6 + oy), (13.9, 7.2 + oy), (10.8, 10.2 + oy), (8, 7.4 + oy), (5.2, 10.2 + oy), (2.1, 7.2 + oy)]
        fill(cv, big, hx('17181b'))
        fill(cv, ch, hx('f4f6f8'))
    outline(cv, sh(db, -70))
    return cv


# ------------------------------------------------------------------ pozostałe
def battery(n):
    cv = Canvas(n)
    b, l, d = hx('2f6fd8'), hx('6aa2ff'), hx('1c449a')
    cap, capl, capd = hx('c4c8ce'), hx('eceef2'), hx('80858c')
    fill(cv, [(7, 0.8), (9, 0.8), (9, 2.4), (7, 2.4)], cap)
    m = fill(cv, [(4.4, 2.2), (11.6, 2.2), (11.6, 14.6), (4.4, 14.6)], b)
    X, Y = coords(cv)
    cv.a[m & (X < 6.2)] = l
    cv.a[m & (X > 10.0)] = d
    top = m & (Y < 4.0); bot = m & (Y > 12.6)
    cv.a[top] = cap; cv.a[top & (X < 6.2)] = capl; cv.a[top & (X > 10)] = capd
    cv.a[bot] = cap; cv.a[bot & (X < 6.2)] = capl; cv.a[bot & (X > 10)] = capd
    fill(cv, [(8.8, 4.6), (6.2, 8.8), (7.9, 8.8), (7.0, 11.8), (9.8, 7.6), (8.1, 7.6), (9.2, 4.6)], hx('ffd84a'))
    outline(cv, hx('0e1a38'))
    return cv


def plan(n, blank):
    cv = Canvas(n)
    b, l, d = hx('2a62c8'), hx('5a8ee8'), hx('183e8a')
    m = fill(cv, [(2.2, 4), (13.8, 4), (13.8, 15), (2.2, 15)], b)
    X, Y = coords(cv)
    gl = m & ((((X - 2.2) % 2.0) < cv.L / cv.U) | (((Y - 4) % 2.0) < cv.L / cv.U))
    cv.a[gl] = sh(b, 14)
    rim(cv, m, l, d)
    # zwój u góry
    r = fill(cv, [(1.2, 1.6), (14.8, 1.6), (14.8, 4.6), (1.2, 4.6)], l)
    cv.a[r & (Y > 3.6)] = d
    cv.a[r & (Y < 2.4)] = hx('9cc2ff')
    fill(cv, [(0.6, 2.0), (1.6, 2.0), (1.6, 4.2), (0.6, 4.2)], hx('e8d8b0'))
    fill(cv, [(14.4, 2.0), (15.4, 2.0), (15.4, 4.2), (14.4, 4.2)], hx('e8d8b0'))
    if not blank:
        w = hx('eef6ff')
        line(cv, [(4.4, 13), (4.4, 7.4), (8.0, 6.0), (11.6, 7.4), (11.6, 13), (4.4, 13)], w, 0.5)
        line(cv, [(7.0, 13), (7.0, 10.2), (9.0, 10.2), (9.0, 13)], w, 0.5)
    outline(cv, hx('0c1e46'))
    return cv


def circuit_plate(n):
    cv = Canvas(n)
    b, l, d = hx('b4b8c0'), hx('dadde3'), hx('767b84')
    m = fill(cv, [(2.5, 2), (13.5, 2), (14.5, 3), (14.5, 13), (13.5, 14), (2.5, 14), (1.5, 13), (1.5, 3)], b)
    rim(cv, m, l, d)
    r = hx('d8341c'); rl = hx('ff7a5a')
    line(cv, [(3.5, 8), (12.5, 8)], r, 1.0)
    line(cv, [(8, 8), (8, 4.5)], r, 1.0)
    for (x, y) in ((3.5, 8), (12.5, 8), (8, 4.5)):
        disc(cv, x, y, 1.1, hx('e8b42a'))
        disc(cv, x, y, 0.45, hx('7a5a10'))
    for (x, y) in ((4, 12), (12, 12), (12, 4)):
        disc(cv, x, y, 0.55, d)
    outline(cv, hx('2c2f34'))
    return cv


def coil(n):
    cv = Canvas(n)
    core, cl, cd = hx('8a8e96'), hx('b8bcc4'), hx('5a5e66')
    m = fill(cv, [(0.8, 6.4), (15.2, 6.4), (15.2, 9.6), (0.8, 9.6)], core)
    X, Y = coords(cv)
    cv.a[m & (Y < 7.4)] = cl; cv.a[m & (Y > 8.6)] = cd
    b, l, d, s = M('copper')
    w = fill(cv, [(3, 2.2), (13, 2.2), (13, 13.8), (3, 13.8)], b)
    P = 2.0 if eng.LINE_U >= 1.0 else 1.0
    turn = ((X - 3) % P) < P / 2
    cv.a[w & turn] = l
    cv.a[w & ~turn] = b
    cv.a[w & (Y < 3.4)] = s
    cv.a[w & (Y > 12.6)] = d
    cv.a[w & turn & (Y > 12.6)] = b
    for x in (2.2, 13.0):
        f = fill(cv, [(x, 1.4), (x + 0.8, 1.4), (x + 0.8, 14.6), (x, 14.6)], cd)
    outline(cv, hx('2a1408'))
    return cv


def spool(n, mat):
    b, l, d, s = M(mat)
    cv = Canvas(n)
    w, wl, wd, _ = M('wood')
    X, Y = coords(cv)
    m = fill(cv, [(4, 3.6), (12, 3.6), (12, 12.4), (4, 12.4)], b)
    P = 2.0 if eng.LINE_U >= 1.0 else 1.0
    turn = ((Y - 3.6) % P) < P / 2
    cv.a[m & turn] = l
    cv.a[m & (X > 10.6)] = d
    cv.a[m & (X > 10.6) & turn] = b
    cv.a[m & (X < 5.2) & ~turn] = s
    for (y0, y1) in ((1.6, 3.6), (12.4, 14.4)):
        f = fill(cv, [(2.4, y0), (13.6, y0), (13.6, y1), (2.4, y1)], w)
        cv.a[f & (Y < y0 + 0.7)] = wl
        cv.a[f & (Y > y1 - 0.7)] = wd
    line(cv, [(12, 9.5), (13.8, 10.2), (14.6, 12.2), (14.6, 15.2)], b, 0.9)
    outline(cv, hx('1e140c'))
    return cv


def chainsaw(n):
    cv = Canvas(n)
    bar, bl = hx('b8bcc4'), hx('e4e7eb')
    m = fill(cv, [(7.2, 8.0), (13.4, 1.8), (15.0, 3.4), (8.8, 9.6)], bar)
    X, Y = coords(cv)
    cv.a[m & ((X + Y) < 15.2)] = bl
    for k in range(7):
        t = k / 7
        x, y = 9.0 + 5.8 * t, 9.8 - 5.8 * t
        disc(cv, x + 0.6, y + 0.6, 0.45, hx('3a3c42'))
    body, bodl, bodd = hx('e8762a'), hx('ffa05a'), hx('a84a14')
    bm = fill(cv, [(1.4, 8.4), (8.6, 8.4), (9.6, 9.4), (9.6, 13.6), (1.4, 13.6)], body)
    cv.a[bm & (Y < 9.6)] = bodl
    cv.a[bm & (Y > 12.6)] = bodd
    fill(cv, [(2.4, 10.0), (6.8, 10.0), (6.8, 12.0), (2.4, 12.0)], hx('2a2c32'))
    line(cv, [(2.0, 8.4), (2.0, 6.0), (6.6, 6.0), (6.6, 8.4)], hx('2a2c32'), 1.0)
    outline(cv, hx('1a0e06'))
    return cv


def drill(n):
    cv = Canvas(n)
    b, l, d = hx('2f6fd8'), hx('6aa2ff'), hx('1c449a')
    X, Y = coords(cv)
    bm = fill(cv, [(2.0, 3.6), (11.4, 3.6), (12.2, 4.4), (12.2, 8.4), (2.0, 8.4)], b)
    cv.a[bm & (Y < 4.8)] = l
    cv.a[bm & (Y > 7.4)] = d
    gm = fill(cv, [(3.6, 8.4), (7.4, 8.4), (6.6, 14.8), (3.0, 14.8)], hx('2a2c32'))
    cv.a[gm & (X < 4.4)] = hx('4a4c54')
    fill(cv, [(6.4, 9.2), (7.2, 9.2), (7.0, 10.8), (6.2, 10.8)], hx('d8341c'))
    fill(cv, [(12.2, 4.6), (13.6, 4.6), (13.6, 7.4), (12.2, 7.4)], hx('9a9ea6'))
    bit = fill(cv, [(13.6, 5.4), (15.6, 5.8), (15.6, 6.2), (13.6, 6.6)], hx('d8dce2'))
    line(cv, [(3.0, 5.2), (9.4, 5.2)], hx('8fc4ff'), 0.6)
    outline(cv, hx('0e1424'))
    return cv


def multimeter(n):
    cv = Canvas(n)
    y, yl, yd = hx('f2b82a'), hx('ffd86a'), hx('b07a10')
    X, Y = coords(cv)
    m = fill(cv, [(3.4, 1), (12.6, 1), (13.6, 2), (13.6, 15), (2.4, 15), (2.4, 2)], y)
    rim(cv, m, yl, yd)
    scr = fill(cv, [(4.2, 2.6), (11.8, 2.6), (11.8, 6.4), (4.2, 6.4)], hx('25302a'))
    lcd = fill(cv, [(5, 3.2), (11, 3.2), (11, 5.8), (5, 5.8)], hx('9ac89a'))
    seg = hx('2a3a2a')
    line(cv, [(6, 3.8), (7.6, 3.8), (7.6, 5.2), (6, 5.2), (6, 3.8)], seg, 0.4)
    line(cv, [(8.6, 3.8), (10.0, 3.8), (10.0, 5.2), (8.6, 5.2), (8.6, 3.8)], seg, 0.4)
    disc(cv, 8, 9.6, 2.4, hx('2a2c32'))
    disc(cv, 7.6, 9.2, 1.2, hx('4a4c54'))
    line(cv, [(8, 9.6), (9.4, 8.2)], hx('f4f6f8'), 0.6)
    disc(cv, 5.4, 13.2, 0.9, hx('d8341c'))
    disc(cv, 10.6, 13.2, 0.9, hx('1a1b1e'))
    outline(cv, hx('3a2606'))
    return cv


def circuit(n, power):
    cv = Canvas(n)
    if power: b, l, d, tr = hx('1f4fb0'), hx('3f78e0'), hx('12306e'), hx('5f98ff')
    else: b, l, d, tr = hx('a8281c'), hx('d84a38'), hx('6a1410'), hx('ff7a5a')
    X, Y = coords(cv)
    m = fill(cv, [(1, 3), (15, 3), (15, 13), (1, 13)], b)
    rim(cv, m, l, d)
    line(cv, [(2.4, 5), (4.6, 5)], tr, 0.5); line(cv, [(11.4, 11), (13.6, 11)], tr, 0.5)
    line(cv, [(2.4, 11), (4.6, 11), (4.6, 9)], tr, 0.5); line(cv, [(11.4, 5), (13.6, 5), (13.6, 7)], tr, 0.5)
    gold = hx('e8b42a')
    for i in range(4):
        x = 5.6 + i * 1.4
        fill(cv, [(x, 3.6), (x + 0.8, 3.6), (x + 0.8, 5.2), (x, 5.2)], gold)
        fill(cv, [(x, 10.8), (x + 0.8, 10.8), (x + 0.8, 12.4), (x, 12.4)], gold)
    chip = fill(cv, [(5, 5), (11, 5), (11, 11), (5, 11)], hx('1c1d21'))
    rim(cv, chip, hx('3a3c42'), hx('0e0f12'))
    disc(cv, 6.4, 6.4, 0.5, hx('5a5e66'))
    outline(cv, hx('0c0d10'))
    return cv


def screwdriver(n):
    cv = Canvas(n)
    X, Y = coords(cv)
    line(cv, [(8.2, 7.8), (14.2, 1.8)], hx('c4c8ce'), 1.2)
    line(cv, [(8.4, 7.2), (14.0, 1.6)], hx('eceef2'), 0.5)
    r, rl, rd = hx('d8341c'), hx('ff6a4a'), hx('8a1a10')
    m = fill(cv, [(1.0, 12.6), (6.2, 7.4), (9.0, 10.2), (3.8, 15.4)], r)
    cv.a[m & ((X + Y) < 13.0 + (X - Y) * 0)] = rl
    p = (X - Y)
    cv.a[m & (p > -4.0)] = rd
    cv.a[m & (p < -7.6)] = rl
    for k in range(3):
        t = 0.25 + k * 0.22
        x, y = 1.0 + (6.2 - 1.0) * t + 1.4, 12.6 + (7.4 - 12.6) * t + 1.4
        line(cv, [(x - 1.1, y - 1.1), (x + 1.1, y + 1.1)], rd, 0.35)
    fill(cv, [(6.0, 7.6), (7.0, 6.6), (9.4, 9.0), (8.4, 10.0)], hx('9a9ea6'))
    outline(cv, hx('1c0a06'))
    return cv


def wire_cutters(n):
    cv = Canvas(n)
    X, Y = coords(cv)
    st, stl = hx('b8bcc4'), hx('e4e7eb')
    fill(cv, [(6.6, 7.4), (3.0, 1.4), (4.8, 1.0), (8.8, 6.8)], st)
    fill(cv, [(9.4, 7.4), (13.0, 1.4), (11.2, 1.0), (7.2, 6.8)], st)
    line(cv, [(4.2, 1.6), (7.4, 6.8)], stl, 0.4)
    r, rl, rd = hx('d8341c'), hx('ff6a4a'), hx('8a1a10')
    a = fill(cv, [(7.2, 8.2), (8.6, 9.0), (4.8, 15.2), (2.6, 14.4)], r)
    b = fill(cv, [(8.8, 8.2), (7.4, 9.0), (11.2, 15.2), (13.4, 14.4)], rd)
    cv.a[a & (X < 4.6)] = rl
    disc(cv, 8, 7.8, 1.3, hx('6a6e76'))
    disc(cv, 7.7, 7.5, 0.5, hx('c4c8ce'))
    outline(cv, hx('1a0a06'))
    return cv


def remote(n):
    cv = Canvas(n)
    X, Y = coords(cv)
    line(cv, [(11.0, 5.0), (13.4, 1.6)], hx('9a9ea6'), 0.8)
    disc(cv, 13.4, 1.6, 0.9, hx('ff4a2a'))
    b, l, d = hx('3a3c42'), hx('5e6068'), hx('1e1f23')
    m = fill(cv, [(5, 4.6), (11, 4.6), (12, 5.6), (12, 15), (4, 15), (4, 5.6)], b)
    rim(cv, m, l, d)
    fill(cv, [(5.4, 6), (10.6, 6), (10.6, 8.2), (5.4, 8.2)], hx('4a9ae8'))
    disc(cv, 8, 11.0, 1.8, hx('d8341c'))
    disc(cv, 7.5, 10.5, 0.7, hx('ff7a5a'))
    disc(cv, 5.8, 13.8, 0.6, hx('8a8e96')); disc(cv, 10.2, 13.8, 0.6, hx('8a8e96'))
    outline(cv, hx('0c0d10'))
    return cv


def water_wheel(n):
    cv = Canvas(n)
    w, wl, wd, ws = M('wood')
    X, Y = coords(cv)
    r = np.hypot(X - 8, Y - 8)
    for k in range(8):
        a = k * math.pi / 4
        c, s = math.cos(a), math.sin(a)
        line(cv, [(8, 8), (8 + 5.6 * c, 8 + 5.6 * s)], wd, 0.9)
    ring = (r > 4.6) & (r < 6.0)
    cv.a[ring] = w
    cv.a[ring & ((X + Y) < 12)] = wl
    cv.a[ring & ((X + Y) > 20)] = wd
    for k in range(8):
        a = k * math.pi / 4 + math.pi / 8
        c, s = math.cos(a), math.sin(a)
        fill(cv, [(8 + 5.6 * c - 1.1 * s, 8 + 5.6 * s + 1.1 * c), (8 + 7.6 * c - 1.1 * s, 8 + 7.6 * s + 1.1 * c),
                  (8 + 7.6 * c + 1.1 * s, 8 + 7.6 * s - 1.1 * c), (8 + 5.6 * c + 1.1 * s, 8 + 5.6 * s - 1.1 * c)], wl if (k % 2) else w)
    disc(cv, 8, 8, 1.8, hx('6a6e76'))
    disc(cv, 7.6, 7.6, 0.7, hx('b8bcc4'))
    outline(cv, hx('2a1808'))
    return cv


def windmill(n):
    cv = Canvas(n)
    cloth, cl, cd = hx('ece4cc'), hx('fffaea'), hx('b8ae94')
    for k in range(4):
        a = k * math.pi / 2 + math.pi / 4
        c, s = math.cos(a), math.sin(a)
        p = lambda r, o: (8 + r * c - o * s, 8 + r * s + o * c)
        m = fill(cv, [p(1.6, 0.2), p(7.6, 0.2), p(7.6, 3.4), p(2.0, 2.6)], cloth)
        X, Y = coords(cv)
        cv.a[m & (((X - 8) * -s + (Y - 8) * c) > 2.2)] = cd
        line(cv, [p(1.2, 0.0), p(7.8, 0.0)], hx('6a4a2a'), 0.8)
        line(cv, [p(4.6, 0.0), p(4.6, 2.6)], hx('8a6a42'), 0.4)
    disc(cv, 8, 8, 1.6, hx('6a6e76'))
    disc(cv, 7.6, 7.6, 0.6, hx('c4c8ce'))
    outline(cv, hx('2a2418'))
    return cv


def build(n):
    out = {}
    for m in ('brass', 'copper', 'diamond', 'gold', 'iron', 'netherite', 'silver', 'stone'):
        out[f'{m}_gear'] = gear(n, m)
    for m in ('copper', 'diamond', 'gold', 'iron', 'netherite', 'silver', 'stone'):
        out[f'{m}_handsaw'] = handsaw(n, m)
    for m in ('azurite', 'copper', 'gold', 'iron', 'silver', 'tin'):
        out[f'{m}_dust'] = dust(n, m)
    out['sawdust'] = dust(n, 'wood', sparkle=False)
    out['azurite'] = azurite(n)
    for a, b in (('copper', 'iron'), ('iron', 'silver'), ('silver', 'gold'), ('gold', 'diamond'), ('diamond', 'netherite')):
        out[f'{a}_to_{b}_tank_upgrade'] = upgrade(n, a, b)
    out['battery'] = battery(n)
    out['blank_plan'] = plan(n, True)
    out['plan'] = plan(n, False)
    out['circuit_plate'] = circuit_plate(n)
    out['copper_coil'] = coil(n)
    out['fine_copper_wire'] = spool(n, 'copper')
    out['fine_iron_wire'] = spool(n, 'iron')
    out['electric_chainsaw'] = chainsaw(n)
    out['electric_drill'] = drill(n)
    out['multimeter'] = multimeter(n)
    out['power_circuit'] = circuit(n, True)
    out['signal_circuit'] = circuit(n, False)
    out['screwdriver'] = screwdriver(n)
    out['wire_cutters'] = wire_cutters(n)
    out['wireless_remote'] = remote(n)
    out['water_wheel'] = water_wheel(n)
    out['windmill'] = windmill(n)
    return {k: v.image() for k, v in out.items()}
