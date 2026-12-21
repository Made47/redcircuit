"""Powiększanie tekstur RedCircuit według zasad Faithful 32x/64x.

- tylko kolory z oryginalnej palety (bez nowych odcieni),
- szum generatora (te same przesunięcia jasności) scalony w czyste pola,
- linie/obrysy 1 px w 32x, 2 px w 64x (zamiast 2/4 px przy zwykłym powiększeniu),
- schodki na skosach wygładzone kolorem przejściowym z palety, cienkie ukosy zostają cienkie,
- płaskie pola metalu: delikatny liniowy dithering (krótkie poziome smugi), bez samotnych pikseli.

fup.py <katalog_textures> <wyjście> <2|4>
"""
import sys, os, glob, shutil
from PIL import Image

def lum(c): return 0.299 * c[0] + 0.587 * c[1] + 0.114 * c[2]
def dist(a, b): return sum(abs(a[i] - b[i]) for i in range(4))

def shift_of(a, b):
    """Czy b to a przesunięte jednakowo na wszystkich kanałach (szum sh() z generatora)?"""
    if a[3] != b[3] or a[3] == 0: return None
    d = [b[i] - a[i] for i in range(3)]
    if max(d) - min(d) <= 2 and abs(d[0]) <= 7: return d[0]
    return None

def quantize(px, w, h):
    """Scal odcienie szumu w grupy; każdy piksel -> najczęstszy kolor grupy. Zwraca mapę i tony grup."""
    count = {}
    for y in range(h):
        for x in range(w):
            c = px[y][x]; count[c] = count.get(c, 0) + 1
    cols = sorted(count, key=lambda c: -count[c])
    rep = {}
    groups = {}
    for c in cols:
        if c in rep: continue
        rep[c] = c; groups[c] = [c]
        for d in cols:
            if d not in rep and shift_of(c, d) is not None:
                rep[d] = c; groups[c].append(d)
    q = [[rep[px[y][x]] for x in range(w)] for y in range(h)]
    tones = {}
    for r, g in groups.items():
        if len(g) >= 3:
            g = sorted(g, key=lum)
            lo = [t for t in g if lum(t) < lum(r) - 4]
            hi = [t for t in g if lum(t) > lum(r) + 4]
            tones[r] = (lo[len(lo) // 2] if lo else None, hi[len(hi) // 2] if hi else None)
    return q, tones, cols

def nearest(palette, c, exclude=()):
    best = None
    for p in palette:
        if p in exclude or p[3] == 0: continue
        d = dist(p, c)
        if best is None or d < best[0]: best = (d, p)
    return best[1] if best else None

def transition(palette, a, b):
    """Kolor przejściowy z palety między a i b (albo None, gdy nie ma sensownego)."""
    if a[3] == 0 or b[3] == 0: return None
    mid = tuple((a[i] + b[i]) // 2 for i in range(4))
    t = nearest(palette, mid, exclude=(a, b))
    if t is None: return None
    la, lb, lt = lum(a), lum(b), lum(t)
    if min(la, lb) - 2 <= lt <= max(la, lb) + 2 and dist(t, mid) < dist(a, b) * 0.6:
        return t
    return None

def upscale(img, k, wrap):
    img = img.convert('RGBA')
    w, h = img.size
    raw = list(img.get_flattened_data()) if hasattr(img, "get_flattened_data") else list(img.getdata())
    px = [[raw[y * w + x] for x in range(w)] for y in range(h)]
    # przezroczyste piksele: jeden kolor
    px = [[c if c[3] else (0, 0, 0, 0) for c in row] for row in px]
    q, tones, palette = quantize(px, w, h)
    palette = [c for c in palette if c[3]]

    OUT = 'out'  # sąsiad spoza tekstury przy wykrywaniu linii -> None

    def g(x, y, edge=None):
        if wrap: return q[y % h][x % w]
        if 0 <= x < w and 0 <= y < h: return q[y][x]
        if edge == OUT: return None
        return q[min(max(y, 0), h - 1)][min(max(x, 0), w - 1)]
    W, H = w * k, h * k
    o = [[None] * W for _ in range(H)]
    # 1) powiększenie + wygładzanie skosów
    for y in range(h):
        for x in range(w):
            E = q[y][x]
            A, B, C = g(x - 1, y - 1), g(x, y - 1), g(x + 1, y - 1)
            D, F = g(x - 1, y), g(x + 1, y)
            G, Hh, I = g(x - 1, y + 1), g(x, y + 1), g(x + 1, y + 1)
            blk = [[E] * k for _ in range(k)]
            ok = B != Hh and D != F
            d1 = C == E or G == E
            d2 = A == E or I == E
            thin_slash = False and E[3] and B != E and D != E and F != E and Hh != E and (C == E or G == E) and not (A == E or I == E)
            thin_back = False and E[3] and B != E and D != E and F != E and Hh != E and (A == E or I == E) and not (C == E or G == E)
            if thin_slash or thin_back:
                bg = B if B == D or B == F else (D if D == Hh else B)
                for j in range(k):
                    for i in range(k):
                        s = i + j if thin_slash else (k - 1 - i) + j
                        on = (s == k - 1) if k == 2 else (s in (k - 1, k))
                        blk[j][i] = E if on else bg
            else:
                corners = []
                if ok and D == B and d1: corners.append((0, 0, D))
                if ok and B == F and d2: corners.append((k - 1, 0, F))
                if ok and D == Hh and d2: corners.append((0, k - 1, D))
                if ok and Hh == F and d1: corners.append((k - 1, k - 1, F))
                for (ci, cj, N) in corners:
                    t = transition(palette, E, N)
                    si = 1 if ci == 0 else -1; sj = 1 if cj == 0 else -1
                    if k == 2:
                        blk[cj][ci] = t if t else N
                    else:
                        blk[cj][ci] = N
                        blk[cj][ci + si] = t if t else (N if E[3] == 0 else E)
                        blk[cj + sj][ci] = t if t else (N if E[3] == 0 else E)
            for j in range(k):
                for i in range(k):
                    o[y * k + j][x * k + i] = blk[j][i]

    def hrun(x, y, E):
        a = x
        while a - 1 >= 0 and q[y][a - 1] == E: a -= 1
        b = x
        while b + 1 < w and q[y][b + 1] == E: b += 1
        return b - a + 1

    def vrun(x, y, E):
        a = y
        while a - 1 >= 0 and q[a - 1][x] == E: a -= 1
        b = y
        while b + 1 < h and q[b + 1][x] == E: b += 1
        return b - a + 1

    # 0) nity / małe guziki: blok 2x2 (3+ kolory) otoczony jednym kolorem tła
    rivets = []
    for y in range(h - 1):
        for x in range(w - 1):
            cs = [q[y][x], q[y][x + 1], q[y + 1][x], q[y + 1][x + 1]]
            if len(set(cs)) < 3 or any(c[3] == 0 for c in cs): continue
            ring = [g(x + dx, y + dy) for dx in (-1, 0, 1, 2) for dy in (-1, 0, 1, 2) if dx in (-1, 2) or dy in (-1, 2)]
            if len(set(ring)) != 1 or ring[0] in cs: continue
            rivets.append((x, y, cs, ring[0]))

    keep = k // 2  # grubość linii: 1 px (32x) / 2 px (64x)
    # 2) cienkie linie poziome (bieg >= 3 piksele)
    for y in range(h):
        for x in range(w):
            E = q[y][x]
            if not E[3]: continue
            U, Dn = g(x, y - 1, OUT), g(x, y + 1, OUT)
            if U == E or Dn == E: continue
            run = 1 + (g(x - 1, y) == E) + (g(x + 1, y) == E) + (g(x - 2, y) == E and g(x - 1, y) == E) + (g(x + 2, y) == E and g(x + 1, y) == E)
            if hrun(x, y, E) < 8: continue
            if U is None or (U and U[3] == 0): top = True
            elif Dn is None or (Dn and Dn[3] == 0): top = False
            else: top = y < h / 2 or (y == h // 2 and h % 2 == 0 and False)
            fill = Dn if top else U
            if fill is None: continue
            for j in range(k):
                inside = j < keep if top else j >= k - keep
                if inside: continue
                for i in range(k):
                    if o[y * k + j][x * k + i] == E: o[y * k + j][x * k + i] = fill
    # 3) cienkie linie pionowe
    for y in range(h):
        for x in range(w):
            E = q[y][x]
            if not E[3]: continue
            L, R = g(x - 1, y, OUT), g(x + 1, y, OUT)
            if L == E or R == E: continue
            run = 1 + (g(x, y - 1) == E) + (g(x, y + 1) == E) + (g(x, y - 2) == E and g(x, y - 1) == E) + (g(x, y + 2) == E and g(x, y + 1) == E)
            if vrun(x, y, E) < 8: continue
            if L is None or (L and L[3] == 0): left = True
            elif R is None or (R and R[3] == 0): left = False
            else: left = x < w / 2
            fill = R if left else L
            if fill is None: continue
            for i in range(k):
                inside = i < keep if left else i >= k - keep
                if inside: continue
                for j in range(k):
                    if o[y * k + j][x * k + i] == E: o[y * k + j][x * k + i] = fill
    # nity rysowane od nowa: koło z jasnym lewym-górnym i ciemnym prawym-dolnym brzegiem
    for (x, y, cs, bg) in rivets:
        S = 2 * k
        light = max(cs, key=lum); dark = min(cs, key=lum)
        mid = sorted(cs, key=lum)[len(cs) // 2]
        cx = cy = (S - 1) / 2
        r = S / 2 - 0.15
        for j in range(S):
            for i in range(S):
                dx, dy = i - cx, j - cy
                d = (dx * dx + dy * dy) ** 0.5
                if d > r:
                    c = bg
                elif dx + dy < -S * 0.35 or (k == 4 and dx + dy < -1.5 and d < r - 0.8):
                    c = light
                elif dx + dy > S * 0.35:
                    c = dark
                else:
                    c = mid
                o[y * k + j][x * k + i] = c

    # 4) liniowy dithering na dużych płaskich polach (tony z szumu oryginału)
    if tones:
        L = 3 if k == 2 else 5
        for y in range(H):
            for x in range(0, W):
                c = o[y][x]
                if c not in tones: continue
                hsh = ((x // L) * 73856093 ^ y * 19349663 ^ 0x5bd1e995) & 0xFFFF
                if hsh % 100 >= 9: continue
                lo, hi = tones[c]
                t = hi if (hsh >> 8) & 1 else lo
                if t is None: t = lo or hi
                if t is None: continue
                seg = range((x // L) * L, (x // L) * L + L)
                if x != seg[0]: continue
                okseg = all(0 <= sx < W and all(o[yy][xx] == c for yy in (y - 1, y, y + 1) for xx in (sx - 1, sx, sx + 1)
                                                if 0 <= yy < H and 0 <= xx < W) for sx in seg)
                if okseg:
                    for sx in seg: o[y][sx] = t
    out = Image.new('RGBA', (W, H))
    out.putdata([c for row in o for c in row])
    return out

def run(src, dst, k):
    for f in glob.glob(os.path.join(src, '**/*'), recursive=True):
        if os.path.isdir(f): continue
        rel = os.path.relpath(f, src); out = os.path.join(dst, rel)
        os.makedirs(os.path.dirname(out), exist_ok=True)
        if f.endswith('.mcmeta'): shutil.copy(f, out); continue
        if not f.endswith('.png'): continue
        im = Image.open(f).convert('RGBA'); w, h = im.size
        frames = h // w if h > w and h % w == 0 else 1
        fh = h // frames
        is_block = rel.replace('\\', '/').split('/')[0] in ('block', 'blocks')
        parts = [upscale(im.crop((0, i * fh, w, (i + 1) * fh)), k, wrap=False) for i in range(frames)]
        res = Image.new('RGBA', (w * k, h * k))
        for i, p in enumerate(parts): res.paste(p, (0, i * fh * k))
        res.save(out)

if __name__ == '__main__':
    run(sys.argv[1], sys.argv[2], int(sys.argv[3]))
