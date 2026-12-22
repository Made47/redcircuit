"""Wspólne elementy: obudowa W2, obudowa logistyki, nity, wnęki."""
import os
import math
import numpy as np
from eng import Canvas, hx, sh, mix, CLEAR

GR = hx('30343b'); DARK = hx('17191c'); STR_D = hx('1c1e22')
GR_HI = sh(GR, 22); GR_LO = sh(GR, -14)
GR_T = (sh(GR, 7), sh(GR, -7))           # odcienie do liniowego ditheringu
FAM = {'energy': hx('2f7fe0'), 'proc': hx('4caf50'), 'logi': hx('e6b62a'), 'signal': hx('d8342c')}
RIV = (hx('8a909a'), hx('50565f'), hx('16181b'))
VOID = hx('101114')


def plate(cv, dither=True):
    n, L = cv.n, cv.L
    cv.fill_px(0, 0, n, n, GR)
    if dither: cv.linear_dither(0, 0, 16, 16, GR, GR_T, density=0.10)
    cv.outline_px(0, 0, n, n, DARK)
    cv.bevel_px(L, L, n - L, n - L, GR_HI, GR_LO)


def stripe(cv, c, y0u=0, y1u=4):
    """Skośny pasek rodziny (u góry), z jasną górą i ciemnym dołem pasków, cień pod spodem."""
    n, L, U = cv.n, cv.L, cv.U
    Y0 = L if y0u == 0 else cv.p(y0u); Y1 = cv.p(y1u)
    cv.fill_px(L, Y0, n - L, Y1, STR_D)
    period = 4 * U; wdt = 2 * U
    for k in range(-3, 8):
        x = k * period + 0.5 * U   # krawędzie skosu przez środki pikseli 16x
        pts = [(x / U, Y1 / U), (x / U + wdt / U, Y1 / U), (x / U + wdt / U + (Y1 - Y0) / U, Y0 / U), (x / U + (Y1 - Y0) / U, Y0 / U)]
        cov = cv._cover(lambda d, s: d.polygon([(px * s, py * s) for px, py in pts], fill=255))
        band = np.zeros((n, n), bool); band[Y0:Y1, L:n - L] = True
        full, part = cv.shade(cov, c, mix(c, STR_D, 0.5), mask=band)
        # depth shading: jasna góra, ciemny dół
        top = np.zeros((n, n), bool); top[Y0:Y0 + L] = True
        bot = np.zeros((n, n), bool); bot[Y1 - L:Y1] = True
        cv.a[full & top] = sh(c, 26)
        cv.a[full & bot] = sh(c, -28)
    cv.fill_px(L, Y1, n - L, Y1 + L, STR_D)      # cień pod paskiem (linia)


def rivet(cv, ux, uy, d=1.75, bg=GR):
    """Nit: koło o średnicy d jednostek, światło z lewej-góry."""
    hl, mid, dk = RIV
    U = cv.U
    cx, cy, r = (ux + 1) * U, (uy + 1) * U, d * U / 2
    for y in range(int(cy - r) - 1, int(cy + r) + 2):
        for x in range(int(cx - r) - 1, int(cx + r) + 2):
            # pokrycie (nadpróbkowanie 4x4)
            cov = 0
            for sy in range(4):
                for sx in range(4):
                    px, py = x + (sx + .5) / 4, y + (sy + .5) / 4
                    cov += (px - cx) ** 2 + (py - cy) ** 2 <= r * r
            cov /= 16
            if cov < 0.3: continue
            px, py = x + .5 - cx, y + .5 - cy
            if cov < 0.62:
                c = mix(mid, bg, 0.5) if px + py < 0 else mix(dk, bg, 0.5)
            elif px + py < -r * 0.45:
                c = hl
            elif px + py > r * 0.45:
                c = dk
            else:
                c = mid
            cv.set(x, y, c)
    if U >= 16:
        # nacięcie łba (tylko w 512): skośna szczelina
        cv.thick([(ux + 1 - d * 0.28, uy + 1 + d * 0.28), (ux + 1 + d * 0.28, uy + 1 - d * 0.28)], max(2, U * 0.16), dk)


def casing(n, fam=None, seed=0, stripe_on=True, rivets=True, avoid=None):
    cv = Canvas(n, seed=seed)
    plate(cv)
    top = 1
    if stripe_on and fam:
        stripe(cv, FAM[fam]); top = 5
    if rivets:
        pos = [(2, top + 0.6), (12, top + 0.6), (2, 12), (12, 12)] if (stripe_on and fam) else [(2, 2), (12, 2), (2, 12), (12, 12)]
        for (x, y) in pos:
            if avoid and avoid(x, y): continue
            rivet(cv, x, y)
    return cv


def logi_base(n, fam, seed=0):
    """Obudowa logistyki: bez paska, narożniki w kolorze rodziny (symetryczne)."""
    cv = Canvas(n, seed=seed)
    plate(cv)
    c = FAM[fam]
    L, U = cv.L, cv.U
    arm = cv.p(3.4); th = cv.p(1.25)
    for (sx, sy) in ((0, 0), (1, 0), (0, 1), (1, 1)):
        X = L if sx == 0 else n - L - arm
        Y = L if sy == 0 else n - L - th
        cv.fill_px(X, Y, X + arm, Y + th, c)
        X2 = L if sx == 0 else n - L - th
        Y2 = L if sy == 0 else n - L - arm
        cv.fill_px(X2, Y2, X2 + th, Y2 + arm, c)
        # depth shading wspornika
        hx0 = L if sx == 0 else n - L - arm
        cv.fill_px(hx0, L if sy == 0 else n - L - th, hx0 + arm, (L if sy == 0 else n - L - th) + L, sh(c, 30) if sy == 0 else c)
        cv.fill_px(hx0, (L + th - L) if sy == 0 else n - 2 * L, hx0 + arm, (L + th) if sy == 0 else n - L, sh(c, -45))
        # wewnętrzny róg ciemniejszy
        ix = L + th if sx == 0 else n - L - th - L
        iy = L + th if sy == 0 else n - L - th - L
        cv.fill_px(ix, iy, ix + L, iy + L, sh(c, -70))
    return cv


def recess(cv, x0, y0, x1, y1, rim):
    """Wnęka z obramowaniem w kolorze akcentu."""
    cv.recess(x0, y0, x1, y1, VOID, sh(rim, -10), sh(rim, -55), sh(GR, -18), sh(GR, 28))
    X0, Y0, X1, Y1 = cv.box(x0, y0, x1, y1)
    T = cv.p(1.0)
    cv.fill_px(X0, Y0, X1, Y0 + T, rim); cv.fill_px(X0, Y1 - T, X1, Y1, rim)
    cv.fill_px(X0, Y0, X0 + T, Y1, rim); cv.fill_px(X1 - T, Y0, X1, Y1, rim)
    cv.bevel_px(X0, Y0, X1, Y1, sh(rim, 30), sh(rim, -45))
    cv.bevel_px(X0 + T - cv.L, Y0 + T - cv.L, X1 - T + cv.L, Y1 - T + cv.L, sh(rim, -45), sh(rim, 15))
