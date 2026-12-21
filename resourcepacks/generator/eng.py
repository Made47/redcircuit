"""Silnik natywnego rysowania tekstur RedCircuit w 32/64 px (zasady Faithful).

Współrzędne w jednostkach: 0..16 na bok tekstury (bramki: 0..32 przy podstawie 32 px).
- linie/obrysy mają stałą grubość L = 1 px (32x) / 2 px (64x),
- kształty (wielokąty, koła) mają wygładzenie jednym kolorem przejściowym z palety,
- depth shading: jasna góra/lewa, ciemny dół/prawa,
- metal: liniowy dithering (poziome smugi), bez samotnych pikseli.
"""
import numpy as np
from PIL import Image, ImageDraw

def hx(s):
    s = s.lstrip('#')
    return (int(s[0:2], 16), int(s[2:4], 16), int(s[4:6], 16), 255)

def sh(c, d):
    return tuple(max(0, min(255, c[i] + d)) for i in range(3)) + (c[3] if len(c) > 3 else 255,)

def mix(a, b, t=0.5):
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(3)) + (255,)

CLEAR = (0, 0, 0, 0)
SS = 4  # nadpróbkowanie przy liczeniu pokrycia


class Canvas:
    def __init__(self, n, units=16, seed=0):
        self.n = n
        self.units = units
        self.U = n / units           # pikseli na jednostkę
        self.L = max(1, n // 32) if units == 16 else max(1, n // 64)  # grubość linii
        self.a = np.zeros((n, n, 4), np.uint8)
        self.seed = seed

    # ---------------------------------------------------------------- współrzędne
    def p(self, u):
        return int(round(u * self.U))

    def box(self, x0, y0, x1, y1):
        return self.p(x0), self.p(y0), self.p(x1), self.p(y1)

    # ---------------------------------------------------------------- prymitywy pikselowe
    def fill_px(self, x0, y0, x1, y1, c):
        x0, y0 = max(0, x0), max(0, y0)
        x1, y1 = min(self.n, x1), min(self.n, y1)
        if x1 > x0 and y1 > y0:
            self.a[y0:y1, x0:x1] = c

    def rect(self, x0, y0, x1, y1, c):
        """Prostokąt w jednostkach (półotwarty)."""
        self.fill_px(*self.box(x0, y0, x1, y1), c)

    def set(self, x, y, c):
        if 0 <= x < self.n and 0 <= y < self.n:
            self.a[y, x] = c

    def get(self, x, y):
        return tuple(int(v) for v in self.a[y % self.n, x % self.n])

    def outline_px(self, x0, y0, x1, y1, c, w=None):
        w = self.L if w is None else w
        self.fill_px(x0, y0, x1, y0 + w, c); self.fill_px(x0, y1 - w, x1, y1, c)
        self.fill_px(x0, y0, x0 + w, y1, c); self.fill_px(x1 - w, y0, x1, y1, c)

    def bevel_px(self, x0, y0, x1, y1, light, dark, w=None):
        """Depth shading prostokąta: jasna góra/lewa, ciemny dół/prawa (w px)."""
        w = self.L if w is None else w
        self.fill_px(x0, y0, x1, y0 + w, light); self.fill_px(x0, y0, x0 + w, y1, light)
        self.fill_px(x0, y1 - w, x1, y1, dark); self.fill_px(x1 - w, y0 + w, x1, y1, dark)

    def frame(self, x0, y0, x1, y1, outer, light, dark, fill=None):
        """Płytka: obrys (L px), pod nim fazka jasna/ciemna (L px), wnętrze."""
        X0, Y0, X1, Y1 = self.box(x0, y0, x1, y1)
        if fill is not None: self.fill_px(X0, Y0, X1, Y1, fill)
        if outer is not None:
            self.outline_px(X0, Y0, X1, Y1, outer)
            X0 += self.L; Y0 += self.L; X1 -= self.L; Y1 -= self.L
        self.bevel_px(X0, Y0, X1, Y1, light, dark)

    def recess(self, x0, y0, x1, y1, inner, rim_light, rim_dark, lip_dark, lip_light):
        """Wnęka: wokół krawędź (ciemna góra, jasny dół - odwrotnie niż wypukłość), w środku obramowanie."""
        X0, Y0, X1, Y1 = self.box(x0, y0, x1, y1)
        L = self.L
        self.bevel_px(X0 - L, Y0 - L, X1 + L, Y1 + L, lip_dark, lip_light)
        self.fill_px(X0, Y0, X1, Y1, inner)
        self.bevel_px(X0, Y0, X1, Y1, rim_light, rim_dark)

    # ---------------------------------------------------------------- kształty z wygładzeniem
    def _cover(self, draw_fn):
        S = self.n * SS
        m = Image.new('L', (S, S), 0)
        draw_fn(ImageDraw.Draw(m), self.U * SS)
        a = np.asarray(m, np.float32).reshape(self.n, SS, self.n, SS).mean(axis=(1, 3)) / 255.0
        return a

    def shade(self, cov, c, aa=None, lo=0.3, hi=0.62, mask=None):
        full = cov >= hi
        part = (cov >= lo) & ~full
        if mask is not None:
            full &= mask; part &= mask
        self.a[full] = c
        if aa is not None:
            self.a[part] = aa
        return full, part

    def poly(self, pts, c, aa=None, **kw):
        cov = self._cover(lambda d, s: d.polygon([(x * s, y * s) for x, y in pts], fill=255))
        return self.shade(cov, c, aa, **kw)

    def ellipse(self, x0, y0, x1, y1, c, aa=None, **kw):
        cov = self._cover(lambda d, s: d.ellipse([x0 * s, y0 * s, x1 * s - 1, y1 * s - 1], fill=255))
        return self.shade(cov, c, aa, **kw)

    def thick(self, pts, width_px, c, aa=None, **kw):
        """Linia łamana o grubości w pikselach (L dla „linii”)."""
        cov = self._cover(lambda d, s: d.line([(x * s, y * s) for x, y in pts], fill=255,
                                              width=max(1, int(round(width_px * SS))), joint='curve'))
        return self.shade(cov, c, aa, **kw)

    def cover_mask(self, fn):
        return self._cover(fn)

    # ---------------------------------------------------------------- faktura
    def linear_dither(self, x0, y0, x1, y1, base, tones, density=0.07, length_u=None, seed=None):
        """Krótkie poziome smugi odcieni (tylko tam, gdzie wokół jest kolor bazowy)."""
        rng = np.random.default_rng(self.seed * 7919 + 17 if seed is None else seed)
        X0, Y0, X1, Y1 = self.box(x0, y0, x1, y1)
        ln = max(2, int(round((length_u or 1.5) * self.U)))
        base = np.array(base, np.uint8)
        cnt = int((X1 - X0) * (Y1 - Y0) * density / ln)
        for _ in range(cnt):
            y = int(rng.integers(Y0 + 1, max(Y0 + 2, Y1 - 1)))
            x = int(rng.integers(X0 + 1, max(X0 + 2, X1 - ln)))
            seg = self.a[y - 1:y + 2, x - 1:x + ln + 1]
            if seg.shape[0] < 3 or seg.shape[1] < ln + 2: continue
            if not np.all(seg == base): continue
            t = tones[int(rng.integers(0, len(tones)))]
            self.a[y, x:x + ln] = t

    # ---------------------------------------------------------------- wynik
    def image(self):
        return Image.fromarray(self.a, 'RGBA')

    def paste(self, other, x=0, y=0):
        h, w = other.a.shape[:2]
        sub = other.a[:min(h, self.n - y), :min(w, self.n - x)]
        m = sub[..., 3] > 0
        self.a[y:y + sub.shape[0], x:x + sub.shape[1]][m] = sub[m]


def strip(frames):
    n = frames[0].n
    im = Image.new('RGBA', (n, n * len(frames)))
    for i, f in enumerate(frames): im.paste(f.image(), (0, i * n))
    return im
