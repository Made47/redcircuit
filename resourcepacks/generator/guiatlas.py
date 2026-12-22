"""Atlas GUI (widgets.png, baza 128x64): rysowany w 32x (4096x2048) i zmniejszany do 1x/2x/4x.
Współrzędne w pikselach bazowych. Wersja 1x odtwarza dotychczasowy płaski wygląd okien."""
import math
import numpy as np
from PIL import Image, ImageDraw
import eng

BW, BH = 128, 64
S = 32  # pikseli mastera na piksel bazowy


class A:
    def __init__(self):
        self.im = np.zeros((BH * S, BW * S, 4), np.uint8)

    def rect(self, x0, y0, x1, y1, c):
        X0, Y0, X1, Y1 = [int(round(v * S)) for v in (x0, y0, x1, y1)]
        self.im[Y0:Y1, X0:X1] = c

    def poly(self, pts, c):
        m = Image.new('L', (BW * S, BH * S), 0)
        ImageDraw.Draw(m).polygon([(x * S, y * S) for x, y in pts], fill=255)
        self.im[np.asarray(m) > 127] = c

    def ellipse(self, x0, y0, x1, y1, c):
        m = Image.new('L', (BW * S, BH * S), 0)
        ImageDraw.Draw(m).ellipse([x0 * S, y0 * S, x1 * S - 1, y1 * S - 1], fill=255)
        self.im[np.asarray(m) > 127] = c

    def vgrad(self, x0, y0, x1, y1, c0, c1):
        X0, Y0, X1, Y1 = [int(round(v * S)) for v in (x0, y0, x1, y1)]
        for i, Y in enumerate(range(Y0, Y1)):
            t = i / max(1, Y1 - Y0 - 1)
            self.im[Y, X0:X1] = eng.mix(c0, c1, t)

    def hgrad(self, x0, y0, x1, y1, c0, c1):
        X0, Y0, X1, Y1 = [int(round(v * S)) for v in (x0, y0, x1, y1)]
        for i, X in enumerate(range(X0, X1)):
            t = i / max(1, X1 - X0 - 1)
            self.im[Y0:Y1, X] = eng.mix(c0, c1, t)


H = eng.hx
BLACK, WHITE, DARK, BG, SLOT = H('000000'), H('ffffff'), H('555555'), H('c6c6c6'), H('8b8b8b')
GHOST = (0, 0, 0, 0x60)
GHOST_L = (255, 255, 255, 0x30)


def panel(a, ox, oy, size=16):
    """Jasny panel 9-slice (ramka 4): czarny obrys, biała góra/lewa (2), ciemny dół/prawa (2), tło."""
    s = size
    a.rect(ox, oy, ox + s, oy + s, BLACK)
    a.rect(ox + 1, oy + 1, ox + s - 1, oy + s - 1, WHITE)
    a.rect(ox + 3, oy + 3, ox + s - 1, oy + s - 1, DARK)
    a.rect(ox + 3, oy + 3, ox + s - 3, oy + s - 3, BG)
    # detale 32x: miękkie przejścia fazki (cienkie pasma, giną przy 1x)
    a.vgrad(ox + 1, oy + 1.0, ox + s - 1, oy + 1.4, H('ffffff'), H('f2f2f2'))
    a.vgrad(ox + 3, oy + s - 1.4, ox + s - 1, oy + s - 1, H('5a5a5a'), H('474747'))
    a.hgrad(ox + s - 1.4, oy + 3, ox + s - 1, oy + s - 1, H('5a5a5a'), H('474747'))
    a.rect(ox + 3, oy + 3, ox + s - 3, oy + 3.12, H('b4b4b4'))     # cień pod fazką
    a.rect(ox + 3, oy + 3, ox + 3.12, oy + s - 3, H('b4b4b4'))
    # zaokrąglone rogi zewnętrzne
    for (cx, cy) in ((ox, oy), (ox + s - 1, oy), (ox, oy + s - 1), (ox + s - 1, oy + s - 1)):
        a.rect(cx, cy, cx + 1, cy + 1, (0, 0, 0, 0))
    a.rect(ox + 1, oy + 1, ox + 1.3, oy + 1.3, BLACK)


def dark_panel(a, ox, oy, s=16):
    a.rect(ox, oy, ox + s, oy + s, BLACK)
    a.rect(ox + 1, oy + 1, ox + s - 1, oy + s - 1, H('3a3a40'))
    a.rect(ox + 1, oy + 1, ox + s - 1, oy + 1.15, H('4c4c54'))
    a.rect(ox + 1, oy + s - 1.15, ox + s - 1, oy + s - 1, H('2c2c31'))


def slot(a, ox, oy, s):
    a.rect(ox, oy, ox + s, oy + s, DARK)
    a.rect(ox + 1, oy + 1, ox + s, oy + s, WHITE)
    a.rect(ox + 1, oy + 1, ox + s - 1, oy + s - 1, SLOT)
    # wewnętrzny cień 32x
    a.rect(ox + 1, oy + 1, ox + s - 1, oy + 1.18, H('7a7a7a'))
    a.rect(ox + 1, oy + 1, ox + 1.18, oy + s - 1, H('7a7a7a'))
    a.rect(ox + s - 1.12, oy + 1.18, ox + s - 1, oy + s - 1, H('969696'))
    a.rect(ox + 1.18, oy + s - 1.12, ox + s - 1, oy + s - 1, H('969696'))


def bar_frame(a, ox, oy, s=8):
    a.rect(ox, oy, ox + s, oy + s, H('373737'))
    a.rect(ox + 1, oy + 1, ox + s - 1, oy + s - 1, H('1a1a2e'))
    a.rect(ox + 1, oy + 1, ox + s - 1, oy + 1.2, H('12121f'))
    a.rect(ox + 1, oy + 1, ox + 1.2, oy + s - 1, H('12121f'))


def energy(a, ox, oy, s=8):
    a.rect(ox, oy, ox + s, oy + s, H('3a7bff'))
    a.hgrad(ox, oy, ox + s * 0.3, oy + s, H('4a88ff'), H('3a7bff'))
    a.hgrad(ox + s * 0.75, oy, ox + s, oy + s, H('3a7bff'), H('2f6ae8'))


def arrow(a, ox, oy, c, edge):
    a.rect(ox, oy + 6, ox + 18, oy + 10, c)
    a.poly([(ox + 18, oy + 2), (ox + 24, oy + 8), (ox + 18, oy + 14)], c)
    # 32x: krawędź
    a.rect(ox, oy + 6, ox + 18, oy + 6.12, edge)
    a.rect(ox, oy + 9.88, ox + 18, oy + 10, eng.sh(c, -30))


def flame(a, ox, oy, c, core):
    pts = []
    size = 14
    for row in range(size + 1):
        t = min(1, row / (size - 1))
        half = max(1, (size / 2) * (0.25 + 0.75 * math.sin(t * math.pi * 0.62)))
        pts.append((ox + 7 - half, oy + row))
    pts += [(ox + 7 + (7 - (x - ox)), y) for (x, y) in reversed(pts)]
    a.poly(pts, c)
    if core:
        a.poly([(ox + 7, oy + 5), (ox + 9.4, oy + 10), (ox + 9.4, oy + 14), (ox + 4.6, oy + 14), (ox + 4.6, oy + 10)], core)


def battery_icon(a, ox, oy):
    a.rect(ox + 6, oy + 2, ox + 10, oy + 4, GHOST)
    a.rect(ox + 4, oy + 4, ox + 12, oy + 14, GHOST)
    a.rect(ox + 7, oy + 7, ox + 9, oy + 11, GHOST_L)
    a.rect(ox + 6, oy + 8, ox + 10, oy + 10, GHOST_L)


def bucket_icon(a, ox, oy, full):
    c = GHOST
    for r in ((4, 2, 12, 3), (3, 3, 4, 5), (12, 3, 13, 5), (2, 5, 14, 7), (3, 7, 13, 12), (4, 12, 12, 14)):
        a.rect(ox + r[0], oy + r[1], ox + r[2], oy + r[3], c)
    if full: a.rect(ox + 4, oy + 6, ox + 12, oy + 8, (0x3f, 0x76, 0xe4, 0x50))
    a.rect(ox + 5, oy + 8, ox + 6, oy + 12, GHOST_L)


def bolt(a, ox, oy):
    c = H('3a7bff')
    a.rect(ox + 3, oy, ox + 6, oy + 5, c)
    a.rect(ox, oy + 5, ox + 8, oy + 7, c)
    a.rect(ox + 2, oy + 7, ox + 5, oy + 12, c)
    a.rect(ox + 3, oy, ox + 3.2, oy + 5, H('7aa8ff'))
    a.rect(ox, oy + 5, ox + 8, oy + 5.2, H('7aa8ff'))


def crusher(a, ox, oy):
    c = H('707070')
    for i in range(4):
        a.rect(ox + i * 4, oy, ox + i * 4 + 3, oy + 3, c)
        a.rect(ox + i * 4 + 1, oy + 3, ox + i * 4 + 2, oy + 5, c)
        a.rect(ox + i * 4, oy, ox + i * 4 + 3, oy + 0.2, H('9a9a9a'))


def saw(a, ox, oy):
    cx, cy = ox + 5.5, oy + 5.5
    a.rect(cx - 5.5, cy - 1.5, cx + 5.5, cy + 1.5, H('8a8a8a'))
    a.rect(cx - 1.5, cy - 5.5, cx + 1.5, cy + 5.5, H('8a8a8a'))
    a.rect(cx - 3.5, cy - 3.5, cx + 3.5, cy + 3.5, H('a8a8a8'))
    a.rect(cx - 1.5, cy - 1.5, cx + 1.5, cy + 1.5, H('505050'))


def build():
    a = A()
    panel(a, 0, 0)
    dark_panel(a, 16, 0)
    slot(a, 32, 0, 18)
    slot(a, 50, 0, 26)
    bar_frame(a, 76, 0)
    energy(a, 84, 0)
    arrow(a, 0, 26, SLOT, H('a0a0a0'))
    arrow(a, 24, 26, WHITE, H('ffffff'))
    flame(a, 48, 26, H('6b6b6b'), None)
    flame(a, 62, 26, H('ff9a1f'), H('ffe04a'))
    battery_icon(a, 76, 26)
    bucket_icon(a, 92, 26, False)
    bucket_icon(a, 108, 26, True)
    bolt(a, 0, 42)
    crusher(a, 8, 42)
    saw(a, 24, 42)
    return Image.fromarray(a.im, 'RGBA')


def shrink(img, scale):
    """Zmniejszenie do scale px na piksel bazowy: dominujący kolor w bloku (alfa: średnia, dla półprzezroczystych ikon)."""
    a = np.asarray(img).astype(np.int64)
    f = S // scale
    h, w = a.shape[0] // f, a.shape[1] // f
    blk = a.reshape(h, f, w, f, 4).transpose(0, 2, 1, 3, 4).reshape(h, w, f * f, 4)
    out = np.zeros((h, w, 4), np.uint8)
    key = blk[..., 0] << 24 | blk[..., 1] << 16 | blk[..., 2] << 8 | blk[..., 3]
    for y in range(h):
        for x in range(w):
            k, c = np.unique(key[y, x], return_counts=True)
            v = int(k[c.argmax()])
            out[y, x] = ((v >> 24) & 255, (v >> 16) & 255, (v >> 8) & 255, v & 255)
    return Image.fromarray(out, 'RGBA')


if __name__ == '__main__':
    import os
    m = build()
    D = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'out', 'gui'); os.makedirs(D, exist_ok=True)
    m.save(f'{D}/widgets_512x.png')
    for sc, nm in ((1, '16x'), (2, '32x'), (4, '64x')):
        shrink(m, sc).save(f'{D}/widgets_{nm}.png')
    print('ok')
