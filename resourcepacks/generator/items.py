"""Przedmioty rysowane od nowa (jednostki 0..16), z obrysem i cieniowaniem światła z lewej-góry."""
import math
import numpy as np
from PIL import Image
from eng import Canvas, hx, sh, mix, CLEAR

OI = '/home/claude/redcircuit/src/main/resources/assets/redcircuit/textures/item/'


def lum(c): return 0.299 * c[0] + 0.587 * c[1] + 0.114 * c[2]


def pal(name, k=4):
    """Tony materiału z oryginału: od najciemniejszego do najjaśniejszego (bez czarnego obrysu)."""
    im = Image.open(OI + name + '.png').convert('RGBA')
    cs = [c for c in im.getdata() if c[3] > 0 and lum(c) > 30]
    cs.sort(key=lum)
    return [tuple(cs[min(len(cs) - 1, int(len(cs) * q))][:3]) + (255,) for q in np.linspace(0.08, 0.97, k)]


def outline(cv, col):
    """Obrys L px na zewnątrz kształtu."""
    L = cv.L
    op = cv.a[..., 3] > 0
    grow = op.copy()
    for dy in range(-L, L + 1):
        for dx in range(-L, L + 1):
            if abs(dx) + abs(dy) > L: continue
            sh_ = np.zeros_like(op)
            ys = slice(max(dy, 0), op.shape[0] + min(dy, 0)); yd = slice(max(-dy, 0), op.shape[0] + min(-dy, 0))
            xs = slice(max(dx, 0), op.shape[1] + min(dx, 0)); xd = slice(max(-dx, 0), op.shape[1] + min(-dx, 0))
            sh_[ys, xs] = op[yd, xd]
            grow |= sh_
    cv.a[grow & ~op] = col


def light_edges(cv, col_hi, col_lo, sel=None):
    """Depth shading kształtu: piksele przy górnej/lewej krawędzi jaśniej, przy dolnej/prawej ciemniej."""
    L = cv.L
    m = cv.a[..., 3] > 0 if sel is None else sel
    up = np.zeros_like(m); up[L:] = m[:-L]
    lf = np.zeros_like(m); lf[:, L:] = m[:, :-L]
    dn = np.zeros_like(m); dn[:-L] = m[L:]
    rt = np.zeros_like(m); rt[:, :-L] = m[:, L:]
    cv.a[m & (~up | ~lf)] = col_hi
    cv.a[m & (~dn | ~rt) & up & lf] = col_lo


def mask_of(cv, c):
    return np.all(cv.a == np.array(c, np.uint8), axis=2)


# ------------------------------------------------------------------ zębatki
def gear(n, name):
    p = pal(name, 5)
    dk, md, lt, hi = p[1], p[2], p[3], p[4]
    cv = Canvas(n)
    teeth, r, tooth = 8, 7.2, 2.0
    pts = []
    for i in range(teeth * 2):
        a = i * math.pi / teeth - math.pi / 2
        rr = r if i % 2 == 0 else r - tooth
        for da in (-0.42, 0.42):
            aa = a + da * math.pi / teeth
            pts.append((8 + rr * math.cos(aa), 8 + rr * math.sin(aa)))
    cv.poly(pts, md, None, lo=0.5, hi=0.5)
    # cieniowanie: jasna lewa-góra tarczy, ciemna prawa-dół
    U = cv.U
    yy, xx = np.mgrid[0:n, 0:n]
    X, Y = (xx + .5) / U - 8, (yy + .5) / U - 8
    m = cv.a[..., 3] > 0
    cv.a[m & (X + Y < -3.5)] = lt
    cv.a[m & (X + Y > 4.0)] = dk
    # otwór
    hole = np.hypot(X, Y) < 2.4
    cv.a[hole] = CLEAR
    ringd = (np.hypot(X, Y) < 2.4 + cv.L / U) & ~hole & m
    cv.a[ringd & (X + Y < 0)] = dk
    cv.a[ringd & (X + Y >= 0)] = lt
    # krawędzie zębów: jasne od światła, ciemne w cieniu
    L = cv.L
    mm = cv.a[..., 3] > 0
    up = np.zeros_like(mm); up[L:] = mm[:-L]
    lf = np.zeros_like(mm); lf[:, L:] = mm[:, :-L]
    dn = np.zeros_like(mm); dn[:-L] = mm[L:]
    rt = np.zeros_like(mm); rt[:, :-L] = mm[:, L:]
    outer = np.hypot(X, Y) > 3.5
    cv.a[mm & outer & (~up | ~lf) & (X + Y < 2)] = hi
    cv.a[mm & outer & (~dn | ~rt) & (X + Y > -2)] = dk
    outline(cv, sh(p[0], -45))
    return cv


# ------------------------------------------------------------------ piły ręczne
def handsaw(n, name):
    p = pal(name)
    frame, frame_hi, frame_lo = hx('6a6e76'), hx('9a9ea6'), hx('3e4248')
    cv = Canvas(n)
    L = cv.L
    # rama (C) z belką górną
    cv.rect(4, 2.5, 15, 4.0, frame)
    cv.rect(13.5, 2.5, 15, 9.5, frame)
    cv.rect(4, 2.5, 5.5, 6.5, frame)
    light_edges(cv, frame_hi, frame_lo)
    # brzeszczot w kolorze materiału, z zębami
    bl = p[1]
    cv.rect(5.5, 8, 14, 10.2, bl)
    for i in range(8):
        x = 5.6 + i * 1.05
        cv.poly([(x, 10.2), (x + 1.05, 10.2), (x + 0.3, 11.3)], p[0], None, lo=0.5, hi=0.5)
    cv.fill_px(cv.p(5.5), cv.p(8), cv.p(14), cv.p(8) + L, p[3])
    # rękojeść
    cv.poly([(1.2, 9.0), (4.8, 6.4), (6.2, 8.2), (2.8, 13.2), (1.2, 12.6)], hx('3a3c42'), None, lo=0.5, hi=0.5)
    cv.poly([(2.0, 9.6), (4.6, 7.6), (5.2, 8.4), (2.6, 11.6)], hx('22242a'), None, lo=0.5, hi=0.5)
    outline(cv, hx('18191c'))
    return cv


# ------------------------------------------------------------------ pyły
def dust(n, name, gem=False):
    p = pal(name, 5)
    cv = Canvas(n, seed=sum(map(ord, name)))
    pts = [(8 + 6.8 * math.cos(a) * (1 + 0.05 * math.sin(5 * a)), 14.6 - 9.6 * (math.sin(a) ** 1.6) * (0.93 + 0.07 * math.cos(3 * a)))
           for a in np.linspace(0, math.pi, 28)]
    if gem:
        pts = [(1.5, 14.5), (3.0, 11.0), (6.0, 7.0), (8.0, 3.5), (10.0, 6.5), (13.0, 10.5), (14.8, 14.5)]
    cv.poly(pts, p[2], None, lo=0.5, hi=0.5)
    m = cv.a[..., 3] > 0
    rng = np.random.default_rng(sum(map(ord, name)))
    U, L = cv.U, cv.L
    yy, xx = np.mgrid[0:n, 0:n]
    X, Y = (xx + .5) / U, (yy + .5) / U
    # cień po prawej-dole, światło lewa-góra (pył: ziarnista granica)
    g = rng.random((n // L + 1, n // L + 1)); g = np.kron(g, np.ones((L, L)))[:n, :n]
    cv.a[m & (X - Y * 0.3 + g * 2.2 > 11.0)] = p[1]
    cv.a[m & (Y + g * 1.5 > 13.6)] = p[1]
    cv.a[m & (X + Y * 0.4 + g * 2.0 < 9.5)] = p[3]
    # ziarna (grudki 1-2 px)
    for _ in range(int(34 * (n / 32))):
        x, y = rng.integers(0, n - L), rng.integers(0, n - L)
        if m[y, x] and m[min(n - 1, y + L), min(n - 1, x + L)]:
            cv.fill_px(x, y, x + L, y + L, p[4] if rng.random() < 0.5 else p[0])
    if gem:
        for (x, y) in ((6.5, 9), (9.5, 11.5), (4.5, 12.5), (11.5, 13)):
            cv.poly([(x, y - 1), (x + 0.9, y), (x, y + 1), (x - 0.9, y)], p[4], p[3])
    outline(cv, sh(p[0], -40))
    # drobinki obok kupki
    for (x, y) in ((3.2, 4.2), (12.6, 3.4), (1.6, 7.6)):
        X0, Y0 = cv.p(x), cv.p(y)
        cv.fill_px(X0, Y0, X0 + L, Y0 + L, p[3])
    return cv


# ------------------------------------------------------------------ ulepszenia zbiornika
TIER = {'copper': ('c4733f', 'e0965a'), 'iron': ('c9cbd0', 'eceef2'), 'silver': ('b4c3d4', 'dfe8f2'),
        'gold': ('f0c33c', 'ffe27a'), 'diamond': ('5ee3da', 'aaf7f2'), 'netherite': ('4d4549', '6e6469')}


def upgrade(n, a, b):
    cv = Canvas(n)
    ca, cb = hx(TIER[a][0]), hx(TIER[b][0])
    L = cv.L
    cv.rect(1.5, 1.5, 14.5, 14.5, ca)
    cv.poly([(14.5, 1.5), (14.5, 14.5), (1.5, 14.5)], cb, None, lo=0.5, hi=0.5)
    X0, Y0, X1, Y1 = cv.box(1.5, 1.5, 14.5, 14.5)
    cv.bevel_px(X0, Y0, X1, Y1, hx(TIER[a][1]), sh(cb, -60))
    # strzałka w górę z czarnym obrysem
    arrow = [(8, 3.4), (12.4, 7.8), (10.0, 7.8), (10.0, 12.6), (6.0, 12.6), (6.0, 7.8), (3.6, 7.8)]
    big = [(8, 2.2), (13.9, 8.6), (11.0, 8.6), (11.0, 13.6), (5.0, 13.6), (5.0, 8.6), (2.1, 8.6)]
    cv.poly(big, hx('16171a'), None, lo=0.5, hi=0.5)
    cv.poly(arrow, hx('f4f6f8'), None, lo=0.5, hi=0.5)
    cv.poly([(8, 3.4), (12.4, 7.8), (11.4, 7.8), (8, 4.4)], hx('c8ccd4'), None)
    outline(cv, sh(cb, -90))
    return cv


# ------------------------------------------------------------------ pozostałe
def battery(n):
    cv = Canvas(n)
    b = hx('2f6fd8')
    cv.rect(6.5, 1, 9.5, 3, hx('c8ccd2'))
    cv.rect(4, 3, 12, 15, b)
    light_edges(cv, sh(b, 45), sh(b, -50))
    cv.rect(4, 12, 12, 15, hx('c8ccd2'))
    cv.fill_px(cv.p(4), cv.p(12), cv.p(12), cv.p(12) + cv.L, hx('9a9ea6'))
    cv.rect(7.4, 5.4, 8.6, 10.6, hx('8fd0ff')); cv.rect(5.4, 7.4, 10.6, 8.6, hx('8fd0ff'))
    cv.fill_px(cv.p(5.6), cv.p(3), cv.p(5.6) + cv.L, cv.p(12), sh(b, 70))
    outline(cv, hx('101a33'))
    return cv


def plan(n, blank):
    cv = Canvas(n)
    b = hx('2a55ad'); lt = hx('4f86e0'); dk = hx('1d3f8a')
    cv.poly([(2, 2.5), (13, 1.5), (14.2, 13.4), (3.2, 14.6)], b, None, lo=0.5, hi=0.5)
    m = cv.a[..., 3] > 0
    U = cv.U
    yy, xx = np.mgrid[0:n, 0:n]
    X = (xx + .5) / U
    for k in range(5):
        cv.a[m & (np.abs(X - (3.6 + k * 2.2)) < cv.L / U * 0.5 + 0.35)] = dk if k % 2 else lt
    if not blank:
        cv.poly([(5, 5.2), (11, 4.6), (11.6, 10.6), (5.6, 11.2)], hx('8fc4ff'), None, lo=0.5, hi=0.5)
        cv.poly([(6.2, 6.3), (10.0, 5.9), (10.4, 9.6), (6.6, 10.0)], b, None, lo=0.5, hi=0.5)
        cv.poly([(7.2, 7.4), (9.0, 7.2), (9.2, 8.9), (7.4, 9.1)], hx('dff0ff'), None)
    light_edges(cv, lt, dk, sel=m)
    outline(cv, hx('0f1f4a'))
    return cv


def circuit_plate(n):
    cv = Canvas(n)
    g = hx('a8acb4')
    cv.rect(1, 5, 15, 11, g)
    light_edges(cv, hx('d0d4dc'), hx('6a6e76'))
    cv.rect(2.5, 7.6, 13.5, 8.4, hx('c8301c'))
    cv.rect(6.5, 6.5, 9.5, 9.5, hx('e2402a'))
    cv.fill_px(cv.p(6.5), cv.p(6.5), cv.p(9.5), cv.p(6.5) + cv.L, hx('ff8a6a'))
    outline(cv, hx('3a3c42'))
    return cv


def coil(n, name, wire, fine=False):
    p = pal(name)
    cv = Canvas(n)
    w = p[2] if not fine else wire
    core = hx('4a2a18')
    if fine:
        cv.rect(3, 2, 12, 3.6, core); cv.rect(3, 12.4, 12, 14, core)
        cv.rect(4, 3.6, 11, 12.4, w)
    else:
        cv.rect(1, 6, 15, 10, hx('8a8e96'))
        cv.rect(3, 1.5, 13, 14.5, w)
    m = mask_of(cv, w)
    U = cv.U
    yy, xx = np.mgrid[0:n, 0:n]
    Y = (yy + .5) / U
    step = 1.5 if fine else 1.4
    cv.a[m & (((Y) % step) < cv.L / U)] = sh(w, -55)
    cv.a[m & (((Y - cv.L / U) % step) < cv.L / U)] = sh(w, 30)
    light_edges(cv, sh(w, 40), sh(w, -60), sel=m)
    if fine:
        cv.thick([(11, 10), (13.4, 10.4), (14.2, 14.8)], cv.L * 2, w)
    outline(cv, hx('1c120c'))
    return cv


def chainsaw(n):
    cv = Canvas(n)
    cv.poly([(7.5, 9.5), (13.5, 2.0), (15.0, 3.4), (9.0, 11.0)], hx('a8acb4'), None, lo=0.5, hi=0.5)
    for i in range(6):
        t = i / 6
        x, y = 8.6 + t * 5.4, 10.4 - t * 6.9
        cv.poly([(x, y), (x + 0.9, y - 1.1), (x + 1.3, y - 0.3)], hx('d0d4dc'), None, lo=0.5, hi=0.5)
    cv.rect(2, 8, 9, 13.5, hx('2a2c32'))
    cv.rect(2, 8, 9, 9.4, hx('2f6fd8'))
    light_edges(cv, hx('4a4c54'), hx('16171a'), sel=mask_of(cv, hx('2a2c32')))
    cv.rect(2.6, 13.5, 4.6, 15.4, hx('2a2c32'))
    outline(cv, hx('101114'))
    return cv


def drill(n):
    cv = Canvas(n)
    cv.poly([(9.0, 4.2), (12.4, 1.2), (14.6, 3.4), (11.6, 6.8)], hx('a8acb4'), None, lo=0.5, hi=0.5)
    cv.poly([(12.8, 1.0), (14.8, 0.2), (15.2, 1.2)], hx('d0d4dc'), None)
    cv.poly([(3.0, 9.6), (8.6, 4.0), (12.0, 7.4), (6.4, 13.0)], hx('2a2c32'), None, lo=0.5, hi=0.5)
    cv.thick([(4.0, 10.2), (8.8, 5.4)], cv.L * 2, hx('2f6fd8'))
    cv.poly([(4.4, 11.2), (6.4, 13.0), (5.4, 15.4), (3.2, 14.6)], hx('22242a'), None, lo=0.5, hi=0.5)
    cv.rect(4.6, 13.4, 5.8, 14.6, hx('d8342c'))
    outline(cv, hx('101114'))
    return cv


def multimeter(n):
    cv = Canvas(n)
    y = hx('e8b42a')
    cv.rect(3, 1, 13, 15, y)
    light_edges(cv, hx('ffd86a'), hx('a87a10'))
    cv.rect(4.5, 2.5, 11.5, 6.5, hx('1c2a1c'))
    cv.rect(5.5, 3.5, 10.5, 5.5, hx('5aa05a'))
    cv.rect(6.5, 3.5, 9.5, 4.4, hx('1c2a1c'))
    cv.ellipse(6, 8.5, 10, 12.5, hx('2a2c32'), mix(hx('2a2c32'), y))
    cv.thick([(8, 10.5), (9.2, 9.2)], cv.L, hx('e8ecf2'))
    outline(cv, hx('3a2a08'))
    cv.rect(1.5, 14.6, 4.5, 15.6, hx('d8342c')); cv.rect(11.5, 14.6, 14.5, 15.6, hx('2a2c32'))
    return cv


def circuit(n, power):
    cv = Canvas(n)
    b = hx('1d3f8a') if power else hx('5a1410')
    rim = hx('2f6fd8') if power else hx('a8281c')
    cv.rect(1.5, 1.5, 14.5, 13, rim)
    cv.rect(2.5, 2.5, 13.5, 12, b)
    light_edges(cv, sh(rim, 40), sh(rim, -50), sel=mask_of(cv, rim))
    gold = hx('e8b42a')
    for (x0, y0, x1, y1) in ((3.5, 3.5, 6, 4.5), (3.5, 3.5, 4.5, 6), (10, 3.5, 12.5, 4.5), (11.5, 3.5, 12.5, 6),
                             (3.5, 10, 4.5, 11.5), (3.5, 10.5, 6, 11.5), (11.5, 9.5, 12.5, 11.5), (10, 10.5, 12.5, 11.5)):
        cv.rect(x0, y0, x1, y1, gold)
    cv.rect(5.5, 5.5, 10.5, 9.5, hx('1c1d21'))
    cv.rect(6.5, 6.5, 9.5, 8.5, hx('3a3c42'))
    cv.rect(7.4, 6.5, 8.6, 7.3, hx('e2402a') if not power else hx('8fd0ff'))
    for i in range(6):
        cv.rect(2.4 + i * 2.1, 13.2, 3.4 + i * 2.1, 14.8, hx('c8ccd2'))
    outline(cv, hx('101114'))
    return cv


def screwdriver(n):
    cv = Canvas(n)
    cv.thick([(9.2, 6.8), (14.4, 1.6)], max(cv.L * 2, cv.p(1.2)), hx('b8bcc4'))
    cv.poly([(1.4, 12.8), (7.2, 7.0), (9.6, 9.4), (3.8, 15.2)], hx('d8342c'), None, lo=0.5, hi=0.5)
    m = mask_of(cv, hx('d8342c'))
    light_edges(cv, hx('ff7a5a'), hx('8a1a12'), sel=m)
    cv.thick([(3.0, 12.6), (7.2, 8.4)], cv.L, hx('8a1a12'))
    outline(cv, hx('1c0c0a'))
    return cv


def wire_cutters(n):
    cv = Canvas(n)
    w = max(cv.L * 2, cv.p(1.3))
    cv.thick([(2.2, 2.2), (9.6, 9.6)], w, hx('b8bcc4'))
    cv.thick([(13.8, 2.2), (6.4, 9.6)], w, hx('9a9ea6'))
    cv.thick([(9.6, 9.6), (13.6, 14.0)], w * 1.4, hx('c8281c'))
    cv.thick([(6.4, 9.6), (2.4, 14.0)], w * 1.4, hx('a81c14'))
    cv.ellipse(7.2, 7.2, 8.8, 8.8, hx('5a5e66'), None)
    outline(cv, hx('18191c'))
    return cv


def remote(n):
    cv = Canvas(n)
    cv.thick([(10.5, 5.5), (13.0, 1.4)], cv.L * 2 if n >= 64 else cv.L, hx('9a9ea6'))
    cv.rect(12.4, 0.6, 13.8, 2.0, hx('e2402a'))
    cv.rect(4.5, 5, 11.5, 15, hx('3a3c42'))
    light_edges(cv, hx('5a5e66'), hx('202124'), sel=mask_of(cv, hx('3a3c42')))
    cv.ellipse(6.2, 6.6, 9.8, 10.2, hx('c8281c'), hx('6a1410'))
    cv.ellipse(6.9, 7.2, 8.4, 8.7, hx('ff6a4a'), None)
    cv.rect(5.8, 11.4, 10.2, 13.4, hx('3a86e6'))
    outline(cv, hx('101114'))
    return cv


def water_wheel(n):
    cv = Canvas(n)
    w, wd, wl = hx('8a5f2a'), hx('5a3a18'), hx('b8863e')
    cv.ellipse(1.2, 1.2, 14.8, 14.8, w, None, lo=0.5, hi=0.5)
    cv.ellipse(3.4, 3.4, 12.6, 12.6, CLEAR, None, lo=0.5, hi=0.5)
    for i in range(8):
        a = i * math.pi / 4
        c, s = math.cos(a), math.sin(a)
        cv.thick([(8 + 1.4 * c, 8 + 1.4 * s), (8 + 6.6 * c, 8 + 6.6 * s)], cv.p(1.1), wd if i % 2 else w)
        cv.poly([(8 + 6.0 * c - 1.0 * s, 8 + 6.0 * s + 1.0 * c), (8 + 7.6 * c - 1.0 * s, 8 + 7.6 * s + 1.0 * c),
                 (8 + 7.6 * c + 1.0 * s, 8 + 7.6 * s - 1.0 * c), (8 + 6.0 * c + 1.0 * s, 8 + 6.0 * s - 1.0 * c)], wl, None, lo=0.5, hi=0.5)
    cv.ellipse(6.4, 6.4, 9.6, 9.6, hx('6a6e76'), None)
    cv.ellipse(7.3, 7.3, 8.7, 8.7, hx('3a86e6'), None)
    outline(cv, hx('2a1808'))
    return cv


def windmill(n):
    cv = Canvas(n)
    for i in range(4):
        a = i * math.pi / 2
        c, s = math.cos(a), math.sin(a)
        cv.poly([(8 + 1.0 * c, 8 + 1.0 * s), (8 + 7.4 * c, 8 + 7.4 * s), (8 + 7.4 * c - 2.2 * s, 8 + 7.4 * s + 2.2 * c),
                 (8 + 1.0 * c - 1.6 * s, 8 + 1.0 * s + 1.6 * c)], hx('e8e2d0'), None, lo=0.5, hi=0.5)
        cv.thick([(8, 8), (8 + 7.4 * c, 8 + 7.4 * s)], cv.p(0.8), hx('6a4a2a'))
    cv.ellipse(6.6, 6.6, 9.4, 9.4, hx('6a6e76'), None)
    cv.ellipse(7.3, 7.3, 8.7, 8.7, hx('3a86e6'), None)
    outline(cv, hx('2a2418'))
    return cv


def build(n):
    out = {}
    for m in ('brass', 'copper', 'diamond', 'gold', 'iron', 'netherite', 'silver', 'stone'):
        out[f'{m}_gear'] = gear(n, f'{m}_gear')
    for m in ('copper', 'diamond', 'gold', 'iron', 'netherite', 'silver', 'stone'):
        out[f'{m}_handsaw'] = handsaw(n, f'{m}_handsaw')
    for m in ('copper', 'gold', 'iron', 'silver', 'tin'):
        out[f'{m}_dust'] = dust(n, f'{m}_dust')
    out['sawdust'] = dust(n, 'sawdust')
    out['azurite'] = dust(n, 'azurite', gem=True)
    for a, b in (('copper', 'iron'), ('iron', 'silver'), ('silver', 'gold'), ('gold', 'diamond'), ('diamond', 'netherite')):
        out[f'{a}_to_{b}_tank_upgrade'] = upgrade(n, a, b)
    out['battery'] = battery(n)
    out['blank_plan'] = plan(n, True)
    out['plan'] = plan(n, False)
    out['circuit_plate'] = circuit_plate(n)
    out['copper_coil'] = coil(n, 'copper_coil', None)
    out['fine_copper_wire'] = coil(n, 'fine_copper_wire', hx('e07a42'), fine=True)
    out['fine_iron_wire'] = coil(n, 'fine_iron_wire', hx('d8dce2'), fine=True)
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
