"""Przewody, obudowane przewody, rury (z maskami), zbiorniki, lampy, rudy, elementy specjalne."""
import math, random
import numpy as np
from PIL import Image
from eng import Canvas, hx, sh, mix, CLEAR, strip
from base import *

O16 = '/home/claude/redcircuit/src/main/resources/assets/redcircuit/textures/block/'
DYES = ['white', 'orange', 'magenta', 'light_blue', 'yellow', 'lime', 'pink', 'gray', 'light_gray', 'cyan', 'purple',
        'blue', 'brown', 'green', 'red', 'black']
DYE = {'white': 'e8e8e8', 'orange': 'f07613', 'magenta': 'bd44b3', 'light_blue': '3aafd9', 'yellow': 'f8c527',
       'lime': '70b919', 'pink': 'ed8dac', 'gray': '3e4447', 'light_gray': '8e8e86', 'cyan': '158991',
       'purple': '792aac', 'blue': '35399d', 'brown': '724728', 'green': '546d1b', 'red': 'a12722', 'black': '1d1d21'}
GL = hx('d2ebf0'); GL2 = hx('a9cdd8')


def avg16(name, rows=(1, 2, 3, 5, 6, 7)):
    im = Image.open(O16 + name + '.png').convert('RGB')
    cs = [im.getpixel((x, y)) for y in rows for x in range(16)]
    return tuple(sum(c[i] for c in cs) // len(cs) for i in range(3)) + (255,)


def diag_mask(cv, period_u, offset_u, width_px):
    """Maska skośnych pasów x+y ≡ offset (mod period) o szerokości width_px (w pikselach, mierzone wzdłuż osi)."""
    n, U = cv.n, cv.U
    yy, xx = np.mgrid[0:n, 0:n]
    s = (xx + yy) / U
    P = period_u
    return ((s - offset_u) % P) < (width_px / U)


# ------------------------------------------------------------------ przewody (powierzchnie metalu/izolacji)
def alloy(n, base, hi, lo):
    """Stop: skośny połysk o okresie 8 jednostek - pas połysku (2 tony), pas cienia, bez szumu."""
    cv = Canvas(n)
    cv.fill_px(0, 0, n, n, base)
    U, L = cv.U, cv.L
    cv.a[diag_mask(cv, 8, -0.75, 2.5 * U)] = mix(base, hi, 0.25)
    cv.a[diag_mask(cv, 8, -0.25, 1.5 * U)] = mix(base, hi, 0.6)
    cv.a[diag_mask(cv, 8, 0.0, L)] = hi
    cv.a[diag_mask(cv, 8, 3.6, 1.4 * U)] = mix(base, lo, 0.65)
    return cv


def insulated(n, b):
    """Izolacja: owijka po skosie (okres 8): ciemna szczelina + jasny brzeg zwoju."""
    cv = Canvas(n)
    lum = sum(b[:3]) / 3
    k = -18 if lum > 60 else -10
    hk = 10 if lum < 200 else 5
    cv.fill_px(0, 0, n, n, b)
    U, L = cv.U, cv.L
    cv.a[diag_mask(cv, 8, 3.2, 2.2 * U)] = sh(b, hk // 2)
    cv.a[diag_mask(cv, 8, 4.0, U)] = sh(b, hk)
    cv.a[diag_mask(cv, 8, 0.0, U)] = sh(b, k)
    cv.a[diag_mask(cv, 8, 0.0, L)] = sh(b, int(k * 1.6))
    return cv


def bundled(n, cols):
    """Kabel wiązkowy: ciemna osłona, skręcone kolorowe żyły (okres 4 jednostki, kolor co 16)."""
    cv = Canvas(n)
    cv.fill_px(0, 0, n, n, hx('2c2c31'))
    U, L = cv.U, cv.L
    order = [14, 1, 4, 5, 3, 11, 10, 2, 6, 9, 13, 12, 0, 8, 7, 15]
    yy, xx = np.mgrid[0:n, 0:n]
    s = (xx + yy) / U
    for j in range(4):
        c = sh(cols[order[j * 4]], -10)
        band = ((s - (j * 4 + 0.6)) % 16) < 1.6
        cv.a[band] = c
        edge = ((s - (j * 4 + 0.6)) % 16) < (L / U)
        cv.a[edge] = sh(c, 35)
        low = (((s - (j * 4 + 2.2)) % 16) < (L / U))
        cv.a[low] = sh(c, -40)
    groove = ((s - 3.0) % 4) < 0.7
    cv.a[groove] = hx('1d1d21')
    return cv


# ------------------------------------------------------------------ obudowane przewody
def encased(n, core_cv, thick):
    a, b = 8 - thick // 2, 8 + thick // 2          # krawędzie rury [a, b) w jednostkach
    cw = 2 if thick == 6 else 4
    c0, c1 = 8 - cw / 2, 8 + cw / 2
    cv = Canvas(n, seed=thick)
    cv.fill_px(0, 0, n, n, GR)
    cv.linear_dither(0, 0, 16, 16, GR, GR_T, density=0.10)
    A, B = cv.p(a), cv.p(b)
    C0, C1 = cv.p(c0), cv.p(c1)
    L = cv.L
    core = core_cv.a
    # obudowa rury: jaśniejsza płyta z fazkami
    for horiz in (True, False):
        if horiz:
            cv.fill_px(0, A, n, B, sh(GR, 6))
            cv.fill_px(0, A, n, A + L, DARK); cv.fill_px(0, B - L, n, B, DARK)
            cv.fill_px(0, A + L, n, A + 2 * L, sh(GR, 24))
            cv.fill_px(0, B - 2 * L, n, B - L, sh(GR, -14))
        else:
            cv.fill_px(A, 0, B, n, sh(GR, 6))
            cv.fill_px(A, 0, A + L, n, DARK); cv.fill_px(B - L, 0, B, n, DARK)
            cv.fill_px(A + L, 0, A + 2 * L, n, sh(GR, 24))
            cv.fill_px(B - 2 * L, 0, B - L, n, sh(GR, -14))
    cv.fill_px(A + L, A + L, B - L, B - L, sh(GR, 6))
    # żyła: krzyż z tekstury przewodu, w rowku (ciemna linia wokół)
    for horiz in (True, False):
        if horiz:
            cv.fill_px(0, C0 - L, n, C1 + L, DARK); cv.a[C0:C1, :] = core[C0:C1, :]
        else:
            cv.fill_px(C0 - L, 0, C1 + L, n, DARK); cv.a[:, C0:C1] = core[:, C0:C1]
    cv.a[C0:C1, :] = core[C0:C1, :]
    # opaski mocujące na łączeniach bloków (jasna obudowa, przyciemniona żyła)
    for edge in (0, n - L * 2):
        for horiz in (True, False):
            if horiz:
                seg = cv.a[A + L:B - L, edge:edge + 2 * L]
            else:
                seg = cv.a[edge:edge + 2 * L, A + L:B - L]
            inside = ~np.all(seg == np.array(DARK, np.uint8), axis=2)
            isc = np.zeros(seg.shape[:2], bool)
            if horiz: isc[C0 - (A + L):C1 - (A + L), :] = True
            else: isc[:, C0 - (A + L):C1 - (A + L)] = True
            seg[inside & ~isc] = sh(GR, 26)
            seg[inside & isc] = (seg[inside & isc].astype(int) * 0.7).astype(np.uint8) | np.array([0, 0, 0, 255], np.uint8)
    # nity w narożnikach (poza rurą)
    for (x, y) in ((1.4, 1.4), (12.6, 1.4), (1.4, 12.6), (12.6, 12.6)):
        rivet(cv, x - 0.5, y - 0.5, d=1.5)
    return cv


# ------------------------------------------------------------------ rury i szkło
def glass(cv, region):
    """Odblaski szkła: skośne smugi (okres 8 j.), druga, przerywana smuga obok."""
    L = cv.L
    m1 = diag_mask(cv, 8, 3.0, L * 1.5 if cv.n >= 64 else L)
    n, U = cv.n, cv.U
    yy, xx = np.mgrid[0:n, 0:n]
    dash = (((xx - yy) / U) % 4) < 1.6
    m2 = diag_mask(cv, 8, 3.0 + (L * 1.5 if n >= 64 else L) / U + 0.5, L) & dash
    cv.a[m1 & region] = GL
    cv.a[m2 & region] = GL2


def pipe(n, hi, lo, wall, mask, dash=None):
    """Tekstura rury: ścianki (poza krzyżem), krzyż przezroczysty ze szkłem, krawędzie wg maski.
    mask bity: 1 wiersz 5 (góra), 2 wiersz 10 (dół), 4 kolumna 5 (lewa), 8 kolumna 10 (prawa) w środku."""
    cv = Canvas(n, seed=mask + 3)
    A, B = cv.p(5), cv.p(11)
    L = cv.L
    yy, xx = np.mgrid[0:n, 0:n]
    inx = (xx >= A) & (xx < B); iny = (yy >= A) & (yy < B)
    walls = ~(inx | iny)
    cv.a[walls] = wall
    cv.linear_dither(0, 0, 16, 16, wall, (sh(wall, 8), sh(wall, -8)), density=0.08)
    # ścianki: lekki depth shading przy krzyżu
    glass(cv, inx | iny)
    def edge_rows(y0, y1, xs, first):
        c = hi if first else lo
        sel = np.zeros((n, n), bool); sel[y0:y1, :] = True; sel &= xs
        cv.a[sel] = c
        if dash is not None:
            dm = sel & ((((xx + yy) / cv.U) % 4) < 2)
            cv.a[dm] = dash
    def edge_cols(x0, x1, ys, first):
        c = hi if first else lo
        sel = np.zeros((n, n), bool); sel[:, x0:x1] = True; sel &= ys
        cv.a[sel] = c
        if dash is not None:
            dm = sel & ((((xx + yy) / cv.U) % 4) < 2)
            cv.a[dm] = dash
    armx = iny & ~inx; army = inx & ~iny; cen = inx & iny
    # ramiona: zawsze krawędzie
    edge_rows(A, A + L, armx, True); edge_rows(B - L, B, armx, False)
    edge_cols(A, A + L, army, True); edge_cols(B - L, B, army, False)
    # środek wg maski
    if mask & 1: edge_rows(A, A + L, cen, True)
    if mask & 2: edge_rows(B - L, B, cen, False)
    if mask & 4: edge_cols(A, A + L, cen, True)
    if mask & 8: edge_cols(B - L, B, cen, False)
    # ścianki: cień przy krawędzi rury (depth)
    return cv


def tube_ring(n, c):
    cv = Canvas(n)
    X0, X1 = cv.p(6), cv.p(10)
    T = max(cv.L, cv.p(0.75))
    cv.fill_px(X0, X0, X1, X1, c)
    cv.fill_px(X0 + T, X0 + T, X1 - T, X1 - T, CLEAR)
    L = cv.L
    cv.fill_px(X0, X0, X1, X0 + L, sh(c, 30)); cv.fill_px(X0, X0, X0 + L, X1, sh(c, 30))
    cv.fill_px(X0, X1 - L, X1, X1, sh(c, -30)); cv.fill_px(X1 - L, X0, X1, X1, sh(c, -30))
    return cv


# ------------------------------------------------------------------ zbiorniki
TIERS = {'copper': 'c4733f', 'iron': 'c9cbd0', 'silver': 'b4c3d4', 'gold': 'f0c33c', 'diamond': '5ee3da', 'netherite': '4d4549'}


def tank(n, base, top):
    cv = Canvas(n, seed=7 if top else 8)
    b = hx(base)
    dark, hi = sh(b, -70), sh(b, 45)
    L = cv.L
    F = cv.p(1.0)                      # szerokość ramy (1 jednostka + obrys)
    cv.outline_px(0, 0, n, n, dark)
    X0, X1 = L, n - L
    cv.fill_px(X0, X0, X1, X1, b)
    cv.fill_px(X0 + F, X0 + F, X1 - F, X1 - F, CLEAR)
    cv.linear_dither(0, 0, 16, 16, b, (sh(b, 8), sh(b, -8)), density=0.25, length_u=1.0)
    cv.fill_px(X0, X0, X1, X0 + L, hi); cv.fill_px(X0, X0, X0 + L, X1, hi)
    cv.fill_px(X0, X1 - L, X1, X1, sh(b, -35)); cv.fill_px(X1 - L, X0 + L, X1, X1, sh(b, -35))
    # wewnętrzna krawędź ramy: ciemna góra/lewa (rama nachodzi na szkło)
    cv.fill_px(X0 + F, X0 + F - L, X1 - F, X0 + F, sh(b, -40))
    cv.fill_px(X0 + F - L, X0 + F, X0 + F, X1 - F, sh(b, -40))
    if top:
        cv.outline_px(X0 + F, X0 + F, X1 - F, X1 - F, sh(b, -30))
    region = np.zeros((n, n), bool); region[X0 + F:X1 - F, X0 + F:X1 - F] = True
    if top: region[X0 + F:X0 + F + L, :] = False; region[:, X0 + F:X0 + F + L] = False
    glass(cv, region)
    # nity w narożnikach ramy
    for (ux, uy) in ((0.5, 0.5), (14.5, 0.5), (0.5, 14.5), (14.5, 14.5)):
        X, Y = cv.p(ux) , cv.p(uy)
        s = max(L, cv.p(0.5))
        cv.fill_px(X, Y, X + s, Y + s, sh(b, 80))
        cv.fill_px(X + s - L, Y + s - L, X + s, Y + s, sh(b, -10))
    if not top:
        for y in (4, 8, 12):
            Y = cv.p(y)
            cv.fill_px(cv.p(2), Y, cv.p(2) + cv.p(1.5 if y == 8 else 1.0), Y + L, sh(b, -20))
    return cv


# ------------------------------------------------------------------ lampy
def lamp(n, c, on):
    cv = Canvas(n, seed=11)
    L = cv.L
    frame = hx('3a3d44')
    cv.fill_px(0, 0, n, n, frame)
    cv.outline_px(0, 0, n, n, hx('1c1e22'))
    cv.bevel_px(L, L, n - L, n - L, sh(frame, 22), sh(frame, -14))
    X0, X1 = cv.p(1.75), n - cv.p(1.75)
    cv.fill_px(X0 - L, X0 - L, X1 + L, X1 + L, hx('1c1e22'))
    if not on:
        d = mix(c, hx('141416'), 0.62)
        cv.fill_px(X0, X0, X1, X1, d)
        cv.linear_dither(1.75, 1.75, 14.25, 14.25, d, (sh(d, 8), sh(d, -6)), density=0.12)
        cv.fill_px(X0, X0, X1, X0 + L, sh(d, 14)); cv.fill_px(X0, X0, X0 + L, X1, sh(d, 14))
        return cv
    # świecenie: pasma od brzegu (ciemniejsze) do środka (jaśniejsze), wąskie pasma, przejścia ziarniste
    tones = [mix(c, hx('000000'), 0.25), c, mix(c, hx('ffffff'), 0.28), mix(c, hx('ffffff'), 0.55), mix(c, hx('ffffff'), 0.78)]
    yy, xx = np.mgrid[0:n, 0:n]
    cx = cy = n / 2
    d = np.maximum(np.abs(xx + .5 - cx), np.abs(yy + .5 - cy)) * 0.55 + np.hypot(xx + .5 - cx, yy + .5 - cy) * 0.45
    d = d / ((X1 - X0) / 2)
    lvl = np.clip((1.0 - d) * 5.0, 0, 4.99).astype(int)
    inner = np.zeros((n, n), bool); inner[X0:X1, X0:X1] = True
    for i, t in enumerate(tones):
        cv.a[inner & (lvl == i)] = t
    return cv


# ------------------------------------------------------------------ rudy (nakładki)
def ore_overlay(n, name, path=None, stone=False):
    """Bryłki rudy w miejscach skupisk z tekstury 16x, rysowane od nowa: obrys + 3 tony światła."""
    im = Image.open(path or (O16 + name + '.png')).convert('RGBA')
    if stone:
        # pełny blok rudy (1.7.10): wszystko, co nie jest szarym kamieniem, to ruda
        pix = im.load()
        for y in range(16):
            for x in range(16):
                c = pix[x, y]
                if max(c[:3]) - min(c[:3]) < 22 and not (sum(c[:3]) > 560): pix[x, y] = (0, 0, 0, 0)
    px = im.load()
    seen = set(); comps = []
    for y in range(16):
        for x in range(16):
            if px[x, y][3] and (x, y) not in seen:
                st = [(x, y)]; comp = []; seen.add((x, y))
                while st:
                    p = st.pop(); comp.append(p)
                    for dx in (-1, 0, 1):
                        for dy in (-1, 0, 1):
                            q = (p[0] + dx, p[1] + dy)
                            if 0 <= q[0] < 16 and 0 <= q[1] < 16 and q not in seen and px[q][3]:
                                seen.add(q); st.append(q)
                comps.append(comp)
    cols = sorted({px[p] for c in comps for p in c}, key=lambda c: sum(c[:3]))
    dark, light = cols[0], cols[-1]
    mid = cols[len(cols) // 2]
    cv = Canvas(n, seed=len(comps))
    rng = random.Random(name)
    for comp in comps:
        xs = [p[0] for p in comp]; ys = [p[1] for p in comp]
        cx = (min(xs) + max(xs) + 1) / 2; cy = (min(ys) + max(ys) + 1) / 2
        r = max(0.95, (max(max(xs) - min(xs), max(ys) - min(ys)) + 1) / 2 * 1.05)
        k = 5
        a0 = rng.random() * 2 * math.pi
        pts = []
        for i in range(k):
            a = a0 + i / k * 2 * math.pi + (rng.random() - 0.5) * 0.6
            rr = r * (0.75 + rng.random() * 0.35)
            pts.append((cx + rr * math.cos(a), cy + rr * math.sin(a)))
        cv.poly(pts, dark, None, lo=0.5, hi=0.5)
        # ściana oświetlona (lewa-góra) i zacieniona (prawa-dół) - kryształ łamany
        inner = [(cx + (x - cx) * 0.7 - 0.08 * r, cy + (y - cy) * 0.7 - 0.08 * r) for x, y in pts]
        cv.poly(inner, mid, None, lo=0.55, hi=0.55)
        hl = [(cx - 0.15 * r, cy - 0.15 * r), pts[0], pts[1]] if True else None
        tri = sorted(pts, key=lambda p: p[0] + p[1])[:2]
        cv.poly([(cx - 0.1 * r, cy - 0.1 * r), (tri[0][0] * 0.7 + cx * 0.3, tri[0][1] * 0.7 + cy * 0.3), (tri[1][0] * 0.7 + cx * 0.3, tri[1][1] * 0.7 + cy * 0.3)], light, None, lo=0.55, hi=0.55)
    return cv


# ------------------------------------------------------------------ elementy specjalne
def stone(n, seed=3):
    """Kamień: szara baza, nieregularne skupiska ciemniejszych i jaśniejszych tonów (dithering liniowy + zwykły)."""
    cv = Canvas(n, seed=seed)
    base = hx('7d7d7d')
    tones = [hx('5e5e5e'), hx('6c6c6c'), hx('8e8e8e'), hx('a0a0a0')]
    cv.fill_px(0, 0, n, n, base)
    rng = np.random.default_rng(seed)
    L = cv.L
    for _ in range(int(22 * (n / 32) ** 2 / (n / 32))):
        c = tones[int(rng.integers(0, 4))]
        x, y = int(rng.integers(0, n)), int(rng.integers(0, n))
        w = int(rng.integers(2, 5)) * L
        for k in range(int(rng.integers(1, 3))):
            yy = (y + k * L) % n
            x0 = (x + int(rng.integers(-L, L + 1))) % n
            for xx in range(x0, x0 + w): cv.a[yy:yy + L, xx % n] = c
    return cv


def ore_block(n, path):
    cv = stone(n, seed=sum(map(ord, path)) % 97)
    ov = ore_overlay(n, None, path=path, stone=True)
    cv.paste(ov)
    return cv


def wire_item(n, c, alloy=False):
    """Przedmiot przewodu: skośny pręt z izolacją, jasny brzeg u góry, ciemny u dołu, obrys."""
    import items as IT
    cv = Canvas(n)
    w = cv.p(3.6)
    cv.thick([(2.8, 13.2), (13.2, 2.8)], w, c)
    m = np.all(cv.a == np.array(c, np.uint8), axis=2)
    U = cv.U
    yy, xx = np.mgrid[0:n, 0:n]
    s = (xx + yy) / U
    d = ((xx - yy) / U)
    cv.a[m & ((s % 3) < cv.L / U * 1.0)] = sh(c, -40)
    IT.light_edges(cv, sh(c, 45), sh(c, -55), sel=m)
    IT.outline(cv, sh(c, -95) if sum(c[:3]) > 150 else hx('120606'))
    return cv


def nugget(n):
    import items as IT
    cv = Canvas(n)
    b = hx('c8c8c8')
    cv.poly([(3.2, 11.4), (5.0, 7.6), (8.6, 6.0), (11.8, 6.6), (13.4, 9.4), (12.0, 11.6), (7.4, 12.0)], b, None, lo=0.5, hi=0.5)
    m = cv.a[..., 3] > 0
    IT.light_edges(cv, hx('ececec'), hx('8a8a8a'), sel=m)
    cv.poly([(6.0, 8.6), (8.8, 7.2), (9.6, 7.6), (6.8, 9.4)], hx('f4f4f4'), None)
    IT.outline(cv, hx('4a4a4a'))
    return cv


def azurite_block(n):
    """Blok azurytu: fasety (komórki Voronoi) cieniowane wg kierunku, ciemne szwy."""
    cv = Canvas(n, seed=21)
    rng = np.random.default_rng(21)
    pts = rng.random((14, 2)) * 16
    pts = np.concatenate([pts + [dx, dy] for dx in (-16, 0, 16) for dy in (-16, 0, 16)])
    U = cv.U
    yy, xx = np.mgrid[0:n, 0:n]
    X = (xx + .5) / U; Y = (yy + .5) / U
    d = np.stack([np.hypot(X - p[0], Y - p[1]) for p in pts])
    order = np.argsort(d, axis=0)
    i0 = order[0]; d0 = np.take_along_axis(d, order[:1], 0)[0]; d1 = np.take_along_axis(d, order[1:2], 0)[0]
    tones = [hx('1b4f9c'), hx('2569c6'), hx('3a86e6'), hx('6fb0f5'), hx('b8e0ff')]
    light = np.array([((p[0] % 16) + (p[1] % 16)) for p in pts])
    shade = np.clip(((light[i0] / 32.0) * -1 + 1.0) * 4, 0, 3.99).astype(int)
    for k in range(4):
        cv.a[shade == k] = tones[k]
    seam = (d1 - d0) < (cv.L * 1.1 / U)
    cv.a[seam] = hx('163f7e')
    hl = ((d1 - d0) < (cv.L * 2.2 / U)) & ~seam & (shade == 3)
    cv.a[hl] = tones[4]
    return cv


def wireless_rod(n):
    cv = Canvas(n, seed=31)
    b = hx('c4c8ce')
    cv.fill_px(0, 0, n, n, b)
    cv.linear_dither(0, 0, 16, 16, b, (sh(b, 12), sh(b, -14)), density=0.22, length_u=2.0)
    return cv


def wireless_tip(n, on):
    cv = Canvas(n, seed=32)
    if not on:
        b = hx('5e1712')
        cv.fill_px(0, 0, n, n, b)
        cv.linear_dither(0, 0, 16, 16, b, (sh(b, 10), sh(b, -10)), density=0.15)
        return cv
    c = lamp(n, hx('f2321c'), True)
    yy, xx = np.mgrid[0:n, 0:n]
    d = np.hypot(xx + .5 - n / 2, yy + .5 - n / 2) / (n / 2)
    tones = [hx('c8240f'), hx('f0321c'), hx('ff6a4a'), hx('ffb09a')]
    lvl = np.clip((1.1 - d) * 3.6, 0, 3.99).astype(int)
    for i, t in enumerate(tones): cv.a[lvl == i] = t
    return cv


def accelerator(n):
    cv = Canvas(n, seed=41)
    b = hx('2f6fd8')
    cv.fill_px(0, 0, n, n, b)
    L = cv.L
    cv.outline_px(0, 0, n, n, hx('163a7a'))
    cv.bevel_px(L, L, n - L, n - L, sh(b, 35), sh(b, -35))
    for i in range(1, 8):
        for (x, y) in ((i * 2, 1.1), (i * 2, 14.1), (1.1, i * 2), (14.1, i * 2)):
            X, Y = cv.p(x - 0.35), cv.p(y)
            cv.fill_px(X, Y, X + cv.p(0.7), Y + cv.p(0.7), hx('9fd2ff'))
    X0, X1 = cv.p(3), cv.p(13)
    cv.fill_px(X0 - L, X0 - L, X1 + L, X1 + L, hx('163a7a'))
    cv.fill_px(X0, X0, X1, X1, hx('1c1e24'))
    for k in (0, 1):
        o = 0.0 if k == 0 else 4.0
        for t in range(0, 10, 2):
            p0 = (3.4 + t + o * 0, 12.6 - t)
            cv.thick([(3.6 + t * 0.9, 12.4 - t * 0.9), (4.4 + t * 0.9, 11.6 - t * 0.9)], max(cv.L, 2 * cv.L if n >= 64 else cv.L), hx('d2f4ff'))
    cv.thick([(3.6, 12.4), (12.4, 3.6)], cv.L, hx('6fb0f5'))
    for t in range(0, 9, 2):
        cv.thick([(3.6 + t, 12.4 - t), (4.6 + t, 11.4 - t)], cv.L * 2 if n >= 64 else cv.L * 2, hx('e8f8ff'))
    return cv


def accelerator_core(n):
    cv = Canvas(n, seed=42)
    b = hx('1d3f8a')
    cv.fill_px(0, 0, n, n, b)
    L = cv.L
    cell = 16 / 4
    for i in range(4):
        for j in range(4):
            X0, Y0, X1, Y1 = cv.box(i * cell + 0.6, j * cell + 0.6, (i + 1) * cell - 0.6, (j + 1) * cell - 0.6)
            cv.fill_px(X0, Y0, X1, Y1, hx('213f86'))
            cv.bevel_px(X0, Y0, X1, Y1, hx('2f5fbf'), hx('17306a'))
            if (i + j) % 2 == 0: cv.fill_px(X0 + cv.p(0.8), Y0 + cv.p(0.8), X1 - cv.p(0.8), Y1 - cv.p(0.8), hx('2d58b0'))
    for i in range(5):
        v = cv.p(i * cell)
        cv.fill_px(v - L // 2 - (L % 2), 0, v + L // 2, n, hx('5f96e8'))
        cv.fill_px(0, v - L // 2 - (L % 2), n, v + L // 2, hx('5f96e8'))
    for i in range(5):
        for j in range(5):
            X, Y = cv.p(i * cell), cv.p(j * cell)
            cv.fill_px(X - L, Y - L, X + L, Y + L, hx('c8e4ff'))
    return cv


def gate_side(n):
    cv = Canvas(n, seed=51)
    cv.fill_px(0, 0, n, n, GR)
    cv.linear_dither(0, 0, 16, 16, GR, GR_T, density=0.12)
    L = cv.L
    cv.fill_px(0, 0, n, L, sh(GR, 24)); cv.fill_px(0, n - L, n, n, DARK)
    return cv


def build(n):
    out = {}
    ins = {}
    for d in DYES:
        b = avg16(f'insulated_{d}')
        ins[d] = b
        out[f'insulated_{d}'] = insulated(n, b)
    out['signal_alloy_off'] = alloy(n, hx('9e2318'), hx('c4402e'), hx('7e1a12'))
    out['signal_alloy_on'] = alloy(n, hx('f0321c'), hx('ff8a6a'), hx('c8240f'))
    out['power_alloy_wire'] = alloy(n, hx('3a6ee0'), hx('8cb8ff'), hx('2a52b4'))
    out['bundled_cable'] = bundled(n, [ins[d] for d in DYES])
    for d in DYES:
        out[f'encased_insulated_wire_{d}'] = encased(n, out[f'insulated_{d}'], 6)
    out['encased_signal_alloy_wire'] = encased(n, out['signal_alloy_off'], 6)
    out['encased_power_alloy_wire'] = encased(n, out['power_alloy_wire'], 6)
    out['encased_bundled_cable'] = encased(n, out['bundled_cable'], 8)
    BR, BH = hx('c9a24a'), hx('f0cf78')
    out['fluid_pipe'] = pipe(n, BH, BR, BR, 15)
    for m in range(16): out[f'fluid_pipe_c{m}'] = pipe(n, BH, BR, BR, m)
    for nm, (hi, lo, dash) in {'tube': (hx('e0965a'), hx('b56d30'), None),
                               'restriction_tube': (hx('b9bcc6'), hx('8f929c'), hx('4a4b52'))}.items():
        out[nm] = pipe(n, hi, lo, lo, 15, dash)
        for m in range(16): out[f'{nm}_c{m}'] = pipe(n, hi, lo, lo, m, dash)
    for d, c in DYE.items():
        out[f'tube_{d}'] = tube_ring(n, hx(c))
    for t, c in TIERS.items():
        pre = 'fluid_tank' if t == 'copper' else f'{t}_fluid_tank'
        out[f'{pre}_side'] = tank(n, c, False)
        out[f'{pre}_top'] = tank(n, c, True)
    for d in DYES:
        im = Image.open(O16 + f'lamp_{d}_on.png').convert('RGB')
        c = im.getpixel((5, 8)) + (255,)
        out[f'lamp_{d}_on'] = lamp(n, c, True)
        out[f'lamp_{d}_off'] = lamp(n, c, False)
    for o in ('silver_ore_overlay', 'tin_ore_overlay', 'azurite_ore_overlay'):
        out[o] = ore_overlay(n, o)
    out['azurite_block'] = azurite_block(n)
    out['wireless_rod'] = wireless_rod(n)
    out['wireless_tip_off'] = wireless_tip(n, False)
    out['wireless_tip_on'] = wireless_tip(n, True)
    out['accelerator'] = accelerator(n)
    out['accelerator_core'] = accelerator_core(n)
    out['gate_side'] = gate_side(n)
    return {k: v.image() for k, v in out.items()}
