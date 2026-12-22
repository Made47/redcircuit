"""Bramki logiczne (podstawa 32 jednostki): płytka, nity, okienko z napisem, przewody i strzałki - rysowane od nowa."""
import math, glob, os
import numpy as np
from PIL import Image, ImageFont
from eng import Canvas, hx, sh, mix, CLEAR
from base import GR, DARK, GR_T, rivet

O16 = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'ref16') + '/block/'
FONT = '/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf'
LABEL = {'and': 'AND', 'or': 'OR', 'nand': 'NAND', 'nor': 'NOR', 'xor': 'XOR', 'xnor': 'XNOR', 'not': 'NOT',
         'buffer': 'BUF', 'toggle': 'TGL', 'randomizer': 'RND', 'rs_latch': 'RS', 'sequencer': 'SEQ', 'pulse': 'PLS',
         'counter': 'CNT', 'state_cell': 'SC', 'synchronizer': 'SYN', 'timer': 'TMR'}


def kind_of(name):
    base = name[len('gate_'):]
    for k in sorted(LABEL, key=len, reverse=True):
        if base.startswith(k + '_') or base == k: return k
    return None


RIVC = {(138, 144, 154), (80, 86, 95), (22, 24, 27)}


def gray(c): return max(c[:3]) - min(c[:3]) < 14 or tuple(c[:3]) in RIVC


def dp(points, eps):
    if len(points) < 3: return points
    (x0, y0), (x1, y1) = points[0], points[-1]
    dx, dy = x1 - x0, y1 - y0
    nrm = math.hypot(dx, dy) or 1
    dmax, idx = 0, 0
    for i in range(1, len(points) - 1):
        d = abs(dy * (points[i][0] - x0) - dx * (points[i][1] - y0)) / nrm
        if d > dmax: dmax, idx = d, i
    if dmax > eps:
        return dp(points[:idx + 1], eps)[:-1] + dp(points[idx:], eps)
    return [points[0], points[-1]]


def scan_poly(pts):
    """Wielokąt z linii skanowania (wiersze albo kolumny) z uproszczonym brzegiem - gładkie skosy zamiast schodków."""
    S = set(pts)
    def runs(axis):
        lines = {}
        for (x, y) in pts:
            k, v = (y, x) if axis == 0 else (x, y)
            lines.setdefault(k, []).append(v)
        ok = all(max(v) - min(v) + 1 == len(v) for v in lines.values())
        return ok, lines
    for axis in (0, 1):
        ok, lines = runs(axis)
        if not ok: continue
        ks = sorted(lines)
        left, right = [], []
        for k in ks:
            a, b = min(lines[k]), max(lines[k]) + 1
            left += [(a, k), (a, k + 1)]; right += [(b, k), (b, k + 1)]
        left = dp(left, 0.8); right = dp(right, 0.8)
        poly = left + right[::-1]
        if axis == 1: poly = [(y, x) for (x, y) in poly]
        return poly
    return None


def analyse(im):
    W = im.width
    px = np.array(im.convert('RGBA')).astype(int)
    chip = (np.abs(px[..., 0] - 40) + np.abs(px[..., 1] - 40) + np.abs(px[..., 2] - 42) < 10)
    # okienko: największy prostokąt z pikseli chipa (bbox)
    ys, xs = np.nonzero(chip)
    cb = (xs.min(), ys.min(), xs.max() + 1, ys.max() + 1) if len(xs) else None
    return px, cb


def components(px, cb):
    W = px.shape[1]
    seen = np.zeros(px.shape[:2], bool)
    comps = []
    for y in range(W):
        for x in range(W):
            c = tuple(px[y, x])
            if seen[y, x] or c[3] == 0 or gray(c): continue
            if cb and cb[0] <= x < cb[2] and cb[1] <= y < cb[3]: continue
            st = [(x, y)]; seen[y, x] = True; pts = []
            while st:
                p = st.pop(); pts.append(p)
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    q = (p[0] + dx, p[1] + dy)
                    if 0 <= q[0] < W and 0 <= q[1] < W and not seen[q[1], q[0]] and tuple(px[q[1], q[0]]) == c:
                        if cb and cb[0] <= q[0] < cb[2] and cb[1] <= q[1] < cb[3]: continue
                        seen[q[1], q[0]] = True; st.append(q)
            comps.append((c, pts))
    return comps


def hull(points):
    pts = sorted(set(points))
    if len(pts) <= 2: return pts
    def cross(o, a, b): return (a[0] - o[0]) * (b[1] - o[1]) - (a[1] - o[1]) * (b[0] - o[0])
    lo, up = [], []
    for p in pts:
        while len(lo) >= 2 and cross(lo[-2], lo[-1], p) <= 0: lo.pop()
        lo.append(p)
    for p in reversed(pts):
        while len(up) >= 2 and cross(up[-2], up[-1], p) <= 0: up.pop()
        up.append(p)
    return lo[:-1] + up[:-1]


def text(cv, s, box, col):
    x0, y0, x1, y1 = box
    U = cv.U
    bw, bh = (x1 - x0) * U, (y1 - y0) * U
    size = int(bh * 0.78 * 4)
    f = ImageFont.truetype(FONT, size)
    while True:
        l, t, r, b = f.getbbox(s)
        if (r - l) <= bw * 0.86 * 4 or size < 8: break
        size -= 2; f = ImageFont.truetype(FONT, size)
    l, t, r, b = f.getbbox(s)
    ox = x0 * U * 4 + (bw * 4 - (r - l)) / 2 - l
    oy = y0 * U * 4 + (bh * 4 - (b - t)) / 2 - t
    S = cv.n * 4
    m = Image.new('L', (S, S), 0)
    from PIL import ImageDraw
    ImageDraw.Draw(m).text((ox, oy), s, font=f, fill=255)
    cov = np.asarray(m, np.float32).reshape(cv.n, 4, cv.n, 4).mean(axis=(1, 3)) / 255.0
    bg = hx('28282a')
    full, part = cv.shade(cov, col, mix(col, bg, 0.5), lo=0.3, hi=0.6)
    # cień napisu (prawy-dół) - depth shading
    L = cv.L
    shadow = np.zeros_like(full)
    shadow[L:, L:] = full[:-L, :-L]
    cv.a[shadow & ~full & ~part] = hx('1a1a1c')


def gate(n, name):
    im = Image.open(O16 + name + '.png').convert('RGBA')
    W = im.width
    px, cb = analyse(im)
    cv = Canvas(n, units=W, seed=sum(map(ord, name)))
    L = cv.L
    cv.fill_px(0, 0, n, n, GR)
    cv.linear_dither(0, 0, W, W, GR, GR_T, density=0.10, length_u=3.0)
    cv.outline_px(0, 0, n, n, DARK)
    cv.bevel_px(L, L, n - L, n - L, sh(GR, 22), sh(GR, -14))
    for (x, y) in ((3, 3), (27, 3), (3, 27), (27, 27)):
        rivet(cv, x - 0.5, y - 0.5, d=1.9)
    # przewody i strzałki
    for c, pts in components(px, cb):
        xs = [p[0] for p in pts]; ys = [p[1] for p in pts]
        bx0, by0, bx1, by1 = min(xs), min(ys), max(xs) + 1, max(ys) + 1
        area = (bx1 - bx0) * (by1 - by0)
        col = c[:3] + (255,)
        if len(pts) == area:
            X0, Y0, X1, Y1 = cv.box(bx0, by0, bx1, by1)
            cv.fill_px(X0, Y0, X1, Y1, col)
            if (X1 - X0) > 2 * L and (Y1 - Y0) > 2 * L:
                cv.bevel_px(X0, Y0, X1, Y1, sh(col, 30), sh(col, -35))
        else:
            hp = scan_poly(pts)
            if hp is None:
                corners = [(x + dx, y + dy) for (x, y) in pts for dx in (0, 1) for dy in (0, 1)]
                hp = hull(corners)
            cv.poly(hp, col, mix(col, GR, 0.5))
            # jasna krawędź od strony światła
            full = np.all(cv.a == np.array(col, np.uint8), axis=2)
            up = np.zeros_like(full); up[L:] = full[:-L]
            cv.a[full & ~up] = sh(col, 40)
    # okienko
    if cb:
        X0, Y0, X1, Y1 = cv.box(*cb)
        cv.bevel_px(X0 - L, Y0 - L, X1 + L, Y1 + L, sh(GR, -16), sh(GR, 30))
        cv.fill_px(X0, Y0, X1, Y1, hx('28282a'))
        cv.bevel_px(X0, Y0, X1, Y1, hx('202022'), hx('323236'))
        inside = px[cb[1]:cb[3], cb[0]:cb[2]].reshape(-1, 4)
        cols = {}
        for c in map(tuple, inside):
            if c[3] and abs(c[0] - 40) + abs(c[1] - 40) + abs(c[2] - 42) >= 10:
                cols[c] = cols.get(c, 0) + 1
        k = kind_of(name)
        if cols and k:
            tc = max(cols, key=cols.get)[:3] + (255,)
            import eng
            if cv.n >= 256 and eng.LINE_U >= 1.0:
                # wzorzec dla 16x: pikselowe litery na siatce bramki (z obecnego napisu)
                for y in range(cb[1], cb[3]):
                    for x in range(cb[0], cb[2]):
                        c = tuple(px[y, x])
                        if c[3] and abs(c[0] - 40) + abs(c[1] - 40) + abs(c[2] - 42) >= 10:
                            cv.rect(x, y, x + 1, y + 1, c[:3] + (255,))
            else:
                text(cv, LABEL[k], (cb[0] + 0.6, cb[1] + 0.8, cb[2] - 0.6, cb[3] - 0.6), tc)
    return cv


def wireless_top(n, name):
    """Wierzch nadajnika/odbiornika: łuki fal, urządzenie, napis RX/TX."""
    im = Image.open(O16 + name + '.png').convert('RGBA')
    W = im.width
    rx = 'receiver' in name
    acc = hx('4a86d8') if rx else hx('d8463a')
    cv = Canvas(n, units=W, seed=7)
    L = cv.L
    cv.fill_px(0, 0, n, n, GR)
    cv.linear_dither(0, 0, W, W, GR, GR_T, density=0.10, length_u=3.0)
    cv.outline_px(0, 0, n, n, DARK)
    cv.bevel_px(L, L, n - L, n - L, sh(GR, 22), sh(GR, -14))
    # fale
    for cx in (9.5, 22.5):
        pts = [(cx + 7 * math.cos(a), 10.5 - 6 * math.sin(a)) for a in np.linspace(0.15, math.pi - 0.15, 24)]
        cv.thick(pts, cv.p(1.0), acc, mix(acc, GR, 0.5))
    # urządzenie
    X0, Y0, X1, Y1 = cv.box(12, 11, 20, 24)
    cv.fill_px(X0, Y0, X1, Y1, hx('1c1d21'))
    cv.bevel_px(X0, Y0, X1, Y1, hx('3a3c42'), hx('101114'))
    X0, Y0, X1, Y1 = cv.box(15.5, 12, 18.5, 19)
    cv.fill_px(X0, Y0, X1, Y1, hx('c8ccd2'))
    cv.bevel_px(X0, Y0, X1, Y1, hx('eef0f4'), hx('8a8e96'))
    # pasek z napisem
    X0, Y0, X1, Y1 = cv.box(7, 23, 25, 29)
    cv.fill_px(X0, Y0, X1, Y1, hx('202124'))
    cv.bevel_px(X0 - L, Y0 - L, X1 + L, Y1 + L, sh(GR, -16), sh(GR, 30))
    text(cv, 'RX' if rx else 'TX', (8, 23.3, 24, 28.8), acc)
    return cv


def build(n):
    """n = rozdzielczość dla tekstury bazowej 16 (bramki mają 2x więcej: 32 jednostki)."""
    out = {}
    for f in sorted(glob.glob(O16 + 'gate_*.png')):
        name = os.path.basename(f)[:-4]
        if name == 'gate_side': continue
        out[name] = gate(n * 2, name).image()
    for name in ('wireless_receiver_top', 'wireless_transmitter_top'):
        out[name] = wireless_top(n * 2, name).image()
    return out
