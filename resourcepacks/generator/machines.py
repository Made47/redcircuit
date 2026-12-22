"""Ściany maszyn (obudowa W2 + motywy) i logistyki, rysowane natywnie."""
import os
import math
import numpy as np
from PIL import Image
from eng import Canvas, hx, sh, mix, CLEAR, strip
from base import *

O16 = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'ref16') + '/block/'
METAL = hx('5a5e66'); METAL_HI = hx('80858e'); METAL_LO = hx('3c4047')
BLUE = FAM['energy']; WOOD = hx('c8963e'); WOOD_D = hx('8a5f2a')
FL = [hx('7a1c10'), hx('d8401c'), hx('f2861f'), hx('ffc93a'), hx('fff3b0')]


def shash(s):
    return sum((i + 1) * ord(c) for i, c in enumerate(s)) & 0xFFFF


def detect(name):
    """Rodzina paska / nity na podstawie tekstury 16x (żeby układ był taki sam)."""
    im = Image.open(O16 + name + '.png').convert('RGBA').crop((0, 0, 16, 16))
    px = im.load()
    fam = None
    for f, c in FAM.items():
        hits = sum(1 for x in range(1, 15) for y in (1, 2, 3) if sum(abs(px[x, y][i] - c[i]) for i in range(3)) < 70)
        if hits >= 8: fam = f
    riv = sum(px[x, y][0] > 120 and abs(px[x, y][0] - px[x, y][2]) < 25 for (x, y) in ((2, 2), (12, 2), (2, 6), (12, 6), (2, 12), (12, 12)))
    return fam, riv >= 2


def box(cv, x0, y0, x1, y1, c, light=None, dark=None):
    """Wypukła belka/płytka z depth shading."""
    X0, Y0, X1, Y1 = cv.box(x0, y0, x1, y1)
    cv.fill_px(X0, Y0, X1, Y1, c)
    cv.bevel_px(X0, Y0, X1, Y1, light or sh(c, 28), dark or sh(c, -30))


def hole(cv, x0, y0, x1, y1, inner=VOID):
    """Otwór: wewnątrz ciemno, krawędź - ciemna góra/lewa, jasny dół/prawa."""
    X0, Y0, X1, Y1 = cv.box(x0, y0, x1, y1)
    L = cv.L
    cv.bevel_px(X0 - L, Y0 - L, X1 + L, Y1 + L, sh(GR, -16), sh(GR, 26))
    cv.fill_px(X0, Y0, X1, Y1, inner)


FL_BLUE = [hx('142c63'), hx('2a5fd0'), hx('4f8ff0'), hx('8fc4ff'), hx('e0f2ff')]


def flames(cv, x0, y0, x1, y1, f, nf=8, tongues=4, seed=0, pal=None):
    """Płomienie: języki o zmiennej wysokości (animacja f/nf), warstwy od ciemnej czerwieni do żółci."""
    w = (x1 - x0) / tongues
    t = f / nf * 2 * math.pi
    P = pal or FL
    for layer, (col, scale) in enumerate(zip(P[1:], (1.0, 0.78, 0.55, 0.32))):
        for i in range(tongues):
            cx = x0 + (i + 0.5) * w
            h = (y1 - y0) * (0.55 + 0.4 * math.sin(t + i * 2.1 + seed)) * scale
            hw = w * (0.62 - layer * 0.1)
            pts = [(cx - hw, y1), (cx - hw * 0.6, y1 - h * 0.45), (cx + 0.15 * math.sin(t * 2 + i), y1 - h), (cx + hw * 0.6, y1 - h * 0.45), (cx + hw, y1)]
            box_m = np.zeros((cv.n, cv.n), bool)
            X0, Y0, X1, Y1 = cv.box(x0, y0, x1, y1); box_m[Y0:Y1, X0:X1] = True
            cv.poly(pts, col, P[layer], mask=box_m, lo=0.45)


def grid(cv, c, x0=2, y0=2, x1=14, y1=14, k=2, w=1.1):
    """Siatka z belek (#) z depth shading."""
    for i in range(k):
        v = x0 + (x1 - x0) * (i + 1) / (k + 1)
        box(cv, v - w / 2, y0, v + w / 2, y1, c)
    for i in range(k):
        v = y0 + (y1 - y0) * (i + 1) / (k + 1)
        box(cv, x0, v - w / 2, x1, v + w / 2, c)


def ring(cv, x0, y0, x1, y1, c, t=1.0, inner=VOID):
    X0, Y0, X1, Y1 = cv.box(x0, y0, x1, y1)
    T = cv.p(t)
    cv.fill_px(X0, Y0, X1, Y1, c)
    cv.bevel_px(X0, Y0, X1, Y1, sh(c, 30), sh(c, -40))
    cv.fill_px(X0 + T, Y0 + T, X1 - T, Y1 - T, inner)
    cv.bevel_px(X0 + T, Y0 + T, X1 - T, Y1 - T, sh(inner, -6), sh(inner, 18))


def gear_disc(cv, cx, cy, r, teeth, c, rot=0.0, tooth=0.9):
    pts = []
    for i in range(teeth * 2):
        a = rot + i * math.pi / teeth
        rr = r if i % 2 == 0 else r - tooth
        for da in (-0.5, 0.5):
            aa = a + da * math.pi / teeth * 0.9
            pts.append((cx + rr * math.cos(aa), cy + rr * math.sin(aa)))
    cv.poly(pts, c, mix(c, GR, 0.5))
    # cieniowanie: jasny górny-lewy łuk, ciemny dolny-prawy
    n = cv.n
    yy, xx = np.mgrid[0:n, 0:n]
    U = cv.U
    d = np.hypot((xx + .5) / U - cx, (yy + .5) / U - cy)
    m = np.all(cv.a == np.array(c, np.uint8), axis=2)
    ang = ((xx + .5) / U - cx) + ((yy + .5) / U - cy)
    rim = (d > r - tooth - 0.9) & m
    cv.a[rim & (ang < -0.5)] = sh(c, 34)
    cv.a[rim & (ang > 0.5)] = sh(c, -34)


# ------------------------------------------------------------------ motywy maszyn
def m_alloy_front(cv, f=None):
    hole(cv, 3, 6, 13, 14.5)
    box(cv, 4.2, 7, 11.8, 8.2, METAL)
    for x in (4.2, 7.4, 10.6):
        box(cv, x, 7, x + 1.2, 13.5, METAL)
    if f is not None:
        for x0 in (5.4, 8.6):
            flames(cv, x0, 9.5, x0 + 2.0, 13.5, f, tongues=1, seed=x0)


def m_alloy_top(cv):
    hole(cv, 5.5, 5.5, 10.5, 10.5)
    X0, Y0, X1, Y1 = cv.box(6.5, 6.5, 9.5, 9.5)
    cv.fill_px(X0, Y0, X1, Y1, hx('0a0b0d'))


def m_efurnace_front(cv, f=None, panel=BLUE, px0=2, px1=14, ph=(5.2, 7.6), pal=None):
    box(cv, px0, ph[0], px1, ph[1], panel)
    hole(cv, 3, 8.6, 13, 14.5)
    if f is not None:
        flames(cv, 3, 10, 13, 14.5, f, tongues=4, pal=pal)


def m_pafurnace_front(cv, f=None):
    m_efurnace_front(cv, f, panel=hx('2a4f9a'), px0=4, px1=12, ph=(5.2, 6.8), pal=FL_BLUE)


def m_macerator_front(cv, f=None):
    on = f is not None
    hole(cv, 2.2, 5.2, 13.8, 9.5)
    # lej: skośne ścianki
    cv.poly([(2.2, 5.2), (5.2, 5.2), (6.8, 9.5), (2.2, 9.5)], METAL_LO, None)
    cv.poly([(13.8, 5.2), (10.8, 5.2), (9.2, 9.5), (13.8, 9.5)], METAL_LO, None)
    c = hx('8c9098') if on else METAL
    rot = (f or 0) / 8 * math.pi / 4
    gear_disc(cv, 4.9, 11.4, 3.4, 9, c, rot)
    gear_disc(cv, 11.1, 11.4, 3.4, 9, c, -rot)
    for cx in (4.9, 11.1):
        cv.ellipse(cx - 0.7, 10.7, cx + 0.7, 12.1, hx('2a2d33'), mix(c, hx('2a2d33')))
    if on:
        cv.thick([(7.4, 10.2), (8.6, 12.4)], cv.L, hx('e8ecf2'))


def m_sawmill_front(cv, f=None):
    on = f is not None
    c = hx('d0d4dc') if on else hx('a8acb4')
    rot = (f or 0) / 8 * math.pi / 6
    gear_disc(cv, 8, 11.2, 4.6, 12, c, rot, tooth=0.8)
    box(cv, 7.4, 8.8, 8.6, 12.6, hx('2a2d33'), hx('3a3e45'), hx('1a1c20'))
    box(cv, 2, 14, 14, 15, WOOD, sh(WOOD, 25), WOOD_D)


def m_generator_front(cv):
    """Wiatrak: 4 łopatki-trójkąty (wiatraczek), niebieska piasta."""
    def rot(p, k):
        x, y = p[0] - 8, p[1] - 8
        for _ in range(k): x, y = -y, x
        return (8 + x, 8 + y)
    for k in range(4):
        tri = [rot(p, k) for p in ((8.4, 7.6), (2.6, 2.6), (8.0, 2.6))]
        cv.poly(tri, hx('e6e8ec'), hx('9a9ea6'))
        sh_tri = [rot(p, k) for p in ((8.4, 7.6), (8.0, 2.6), (6.6, 3.6))]
        cv.poly(sh_tri, hx('b8bcc4'), None)
    cv.ellipse(6.6, 6.6, 9.4, 9.4, BLUE, sh(BLUE, -40))
    cv.ellipse(7.3, 7.3, 8.4, 8.4, sh(BLUE, 50), None)


def m_sfg_front(cv, f=None):
    for y in (5.4, 7.0):
        hole(cv, 3, y, 13, y + 0.9)
    hole(cv, 3, 9, 13, 14.5)
    if f is not None:
        flames(cv, 3, 10, 13, 14.5, f, tongues=3)
    for x in (5.0, 7.5, 10.0):
        box(cv, x, 9, x + 1.0, 14.5, METAL)


def m_sfg_top(cv):
    cv.ellipse(4.8, 4.8, 11.2, 11.2, METAL_LO, mix(METAL_LO, GR))
    cv.ellipse(5.8, 5.8, 10.2, 10.2, VOID, mix(VOID, METAL_LO))


def m_battery_side(cv):
    hole(cv, 5.5, 5.5, 10.5, 14.5)
    box(cv, 6.5, 9.2, 9.5, 14.0, BLUE, sh(BLUE, 40), sh(BLUE, -45))


def m_blue_ring(cv, c=BLUE):
    ring(cv, 3.5, 3.5, 12.5, 12.5, c, t=1.25)


def m_bolt(cv, c):
    pts = [(9.6, 4.6), (5.2, 10.4), (7.9, 10.4), (6.2, 14.6), (11.0, 8.4), (8.3, 8.4), (10.0, 4.6)]
    cv.poly(pts, c, mix(c, GR, 0.5))
    # jasna krawędź z lewej
    cv.thick([(9.6, 4.8), (5.5, 10.2)], cv.L, sh(c, 60))


def m_charger_top(cv):
    for x in (3.6, 6.1, 8.6, 11.1):
        hole(cv, x, 5, x + 1.4, 11)


def m_solar_top(cv):
    cv.rect(1, 1, 15, 15, hx('5a5e66'))
    for (x, y) in ((2, 2), (8.75, 2), (2, 8.75), (8.75, 8.75)):
        X0, Y0, X1, Y1 = cv.box(x, y, x + 5.25, y + 5.25)
        cv.fill_px(X0, Y0, X1, Y1, hx('1d3f8a'))
        cv.bevel_px(X0, Y0, X1, Y1, hx('3a63b8'), hx('142c63'))
        # odblask (skośny pasek)
        cv.poly([(x + 0.8, y + 3.6), (x + 3.6, y + 0.8), (x + 4.4, y + 0.8), (x + 0.8, y + 4.4)], hx('2b55ad'), None)
        for k in (1.75, 3.5):
            cv.fill_px(X0 + cv.p(k), Y0 + cv.L, X0 + cv.p(k) + cv.L, Y1 - cv.L, hx('17346f'))


def m_thermo_side(cv):
    cols = [hx('c8783a'), hx('8c9098')] * 3
    for i, c in enumerate(cols):
        x = 2.2 + i * 2.0
        box(cv, x, 5.6, x + 1.5, 14.2, c)


def m_thermo_top(cv):
    hole(cv, 3, 3, 13, 13, hx('15171a'))
    box(cv, 3.8, 3.8, 8, 12.2, hx('d8462c'))
    box(cv, 8, 3.8, 12.2, 12.2, hx('3a86e6'))


def m_blueprint_side(cv):
    box(cv, 2.2, 6, 13.8, 14.2, hx('3a2a1c'), hx('5a4430'), hx('22170e'))
    box(cv, 2.2, 6, 13.8, 7.2, WOOD_D)
    box(cv, 2.2, 10, 13.8, 11.0, WOOD_D)
    box(cv, 7.1, 9.6, 8.9, 11.6, hx('d8dce4'), hx('ffffff'), hx('8a8e96'))


def m_blueprint_top(cv):
    cv.rect(1, 1, 15, 15, hx('1d3f8a'))
    cv.rect(2, 2, 14, 14, hx('7fb2ea'))
    for i in range(1, 4):
        v = 2 + i * 3
        cv.fill_px(cv.p(v), cv.p(2), cv.p(v) + cv.L, cv.p(14), hx('3a6fc8'))
        cv.fill_px(cv.p(2), cv.p(v), cv.p(14), cv.p(v) + cv.L, hx('3a6fc8'))
    cv.bevel_px(*cv.box(1, 1, 15, 15), hx('3a63b8'), hx('142c63'))


def m_pump_back(cv):
    for i in range(5):
        x = 3.5 + i * 2
        box(cv, x, 5.5, x + 1.0, 14.2, hx('a8acb4') if i % 2 == 0 else hx('80848c'))


def m_pump_front(cv):
    cv.ellipse(3.6, 5.2, 12.4, 14.0, hx('9a9ea6'), mix(hx('9a9ea6'), GR))
    cv.ellipse(4.8, 6.4, 11.2, 12.8, GR, mix(hx('9a9ea6'), GR))
    cv.ellipse(5.6, 7.2, 10.4, 12.0, BLUE, sh(BLUE, -40))
    cv.ellipse(7.2, 8.8, 8.8, 10.4, sh(BLUE, -55), None)


def m_pump_side(cv):
    box(cv, 2, 8, 14, 11.2, BLUE, sh(BLUE, 40), sh(BLUE, -45))
    box(cv, 7.0, 6.4, 9.0, 12.8, hx('a8acb4'))


def m_dash(cv, c):
    box(cv, 5, 9, 11, 10.4, c, sh(c, 40), sh(c, -45))


# ------------------------------------------------------------------ logistyka
LOGI = {  # nazwa: (rodzina, akcent, symbol boku)
    'extractor': ('logi', 'e2622c', 'dot'), 'filter': ('logi', 'd8342c', 'grid'), 'requester': ('logi', '3a7be0', 'arrows'),
    'ejector': ('logi', 'd8342c', 'dot'), 'relay': ('logi', '4caf50', 'dot'), 'manager': ('logi', '3a7be0', 'grid'),
    'sorting_machine': ('logi', 'e6b62a', 'grid'), 'buffer': ('logi', 'e6b62a', 'grid'), 'item_detector': ('logi', 'd8342c', 'eye'),
    'regulator': ('logi', 'e6b62a', 'bars'), 'deployer': ('proc', 'c8a070', 'dot'), 'block_breaker': ('proc', '4fc3d8', 'dot'),
    'igniter': ('proc', 'ff8a2a', 'dot'), 'assembler': ('proc', 'd8342c', 'grid'),
}


def logi_front(n, name, fam, a):
    cv = logi_base(n, fam, seed=shash(name) & 0xFFFF)
    recess(cv, 3.6, 3.6, 12.4, 12.4, a)
    L = cv.L
    if name == 'ejector':
        cv.rect(4.8, 4.8, 11.2, 11.2, sh(a, -30))
        cv.poly([(8, 5.4), (11, 8.6), (9.2, 8.6), (9.2, 10.8), (6.8, 10.8), (6.8, 8.6), (5, 8.6)], a, sh(a, -15))
        cv.thick([(8, 5.6), (5.4, 8.4)], L, sh(a, 45))
    elif name == 'deployer':
        box(cv, 4.8, 4.8, 11.2, 11.2, hx('d4aa80'), hx('ead0b0'), hx('a07a52'))
        cv.fill_px(cv.p(6.2), cv.p(5.6), cv.p(6.2) + L, cv.p(9.0), VOID)
    elif name == 'block_breaker':
        box(cv, 4.8, 4.8, 11.2, 11.2, a, sh(a, 45), sh(a, -55))
        for x in (6.0, 8.6):
            hole(cv, x, 5.8, x + 1.4, 10.2)
    elif name == 'igniter':
        box(cv, 4.8, 4.8, 11.2, 11.2, sh(a, -25), sh(a, 10), sh(a, -70))
        cv.poly([(8, 5.6), (10.4, 9.0), (9.6, 10.6), (6.4, 10.6), (5.6, 9.0)], hx('f26a1f'), hx('b8401a'))
        cv.poly([(8, 7.2), (9.3, 9.2), (8.8, 10.2), (7.2, 10.2), (6.7, 9.2)], hx('ffc93a'), hx('f2961f'))
        cv.ellipse(7.4, 8.8, 8.6, 10.0, hx('fff3b0'), None)
    else:
        box(cv, 5.6, 5.6, 10.4, 10.4, sh(a, -40), sh(a, -15), sh(a, -75))
        box(cv, 6.6, 6.6, 9.4, 9.4, a, sh(a, 50), sh(a, -40))
    return cv


def logi_back(n, name, fam, a):
    cv = logi_base(n, fam, seed=(shash(name) + 1) & 0xFFFF)
    recess(cv, 3.6, 3.6, 12.4, 12.4, sh(a, -30))
    for y in (6.2, 9.2):
        box(cv, 4.8, y, 11.2, y + 0.8, sh(GR, -2), sh(GR, 14), sh(GR, -14))
    return cv


def logi_side(n, name, fam, a, sym):
    cv = logi_base(n, fam, seed=(shash(name) + 2) & 0xFFFF)
    box(cv, 4.6, 4.6, 11.4, 11.4, sh(GR, 10), sh(GR, 32), sh(GR, -22))
    hole(cv, 5.6, 5.6, 10.4, 10.4, hx('1a1c20'))
    L = cv.L
    if sym == 'grid':
        ring(cv, 6.2, 6.2, 9.8, 9.8, a, t=1.0, inner=hx('1a1c20'))
    elif sym == 'arrows':
        box(cv, 6.4, 6.8, 8.8, 7.8, a)
        cv.poly([(8.6, 6.1), (9.9, 7.3), (8.6, 8.5)], a, sh(a, -30))
        box(cv, 6.4, 8.6, 9.6, 9.6, sh(a, -35))
    elif sym == 'bars':
        box(cv, 6.3, 6.3, 7.3, 9.7, a); box(cv, 7.8, 6.3, 8.6, 9.7, a)
        cv.poly([(8.8, 6.6), (9.9, 8.0), (8.8, 9.4)], a, sh(a, -30))
    elif sym == 'eye':
        cv.ellipse(6.0, 6.8, 10.0, 9.2, a, sh(a, -40))
        cv.ellipse(7.3, 7.3, 8.7, 8.7, VOID, sh(a, -60))
    else:
        box(cv, 7, 7, 9, 9, a, sh(a, 50), sh(a, -45))
    return cv


# ------------------------------------------------------------------ zestawienie
ANIM = {'alloy_furnace_front_on': m_alloy_front, 'electric_furnace_front_on': m_efurnace_front,
        'power_alloy_furnace_front_on': m_pafurnace_front, 'macerator_front_on': m_macerator_front,
        'sawmill_front_on': m_sawmill_front, 'solid_fuel_generator_front_on': m_sfg_front}
STATIC = {
    'alloy_furnace_front': m_alloy_front, 'alloy_furnace_top': m_alloy_top,
    'electric_furnace_front': m_efurnace_front, 'electric_furnace_top': lambda cv: grid(cv, BLUE),
    'power_alloy_furnace_front': m_pafurnace_front, 'power_alloy_furnace_top': lambda cv: grid(cv, BLUE),
    'macerator_front': m_macerator_front, 'macerator_top': m_blue_ring,
    'sawmill_front': m_sawmill_front, 'sawmill_top': lambda cv: grid(cv, WOOD),
    'generator_front': m_generator_front, 'generator_top': lambda cv: grid(cv, BLUE),
    'solid_fuel_generator_front': m_sfg_front, 'solid_fuel_generator_top': m_sfg_top,
    'battery_box_side': m_battery_side, 'battery_box_top': m_blue_ring,
    'charger_side': lambda cv: m_bolt(cv, BLUE), 'charger_top': m_charger_top,
    'solar_panel_top': m_solar_top, 'thermopile_side': m_thermo_side, 'thermopile_top': m_thermo_top,
    'blueprint_table_side': m_blueprint_side, 'blueprint_table_top': m_blueprint_top,
    'pump_back': m_pump_back, 'pump_front': m_pump_front, 'pump_side': m_pump_side,
    'power_machine_casing': lambda cv: m_dash(cv, BLUE), 'signal_machine_casing': lambda cv: m_dash(cv, FAM['signal']),
}
PLAIN = ['alloy_furnace_side', 'electric_furnace_side', 'power_alloy_furnace_side', 'macerator_side', 'sawmill_side',
         'generator_side', 'solid_fuel_generator_side', 'battery_box_bottom', 'solar_panel_side', 'wireless_side']
NOFRAME = {'solar_panel_top', 'blueprint_table_top'}


def build(n):
    out = {}
    for name, fn in list(STATIC.items()) + [(p, None) for p in PLAIN]:
        fam, riv = detect(name)
        def avoid(x, y, name=name):
            return name in ('generator_front', 'solar_panel_top', 'blueprint_table_top', 'thermopile_top', 'macerator_top',
                            'battery_box_top', 'electric_furnace_top', 'generator_top', 'power_alloy_furnace_top', 'sawmill_top') and False
        cv = casing(n, fam, seed=shash(name) & 0xFFFF, stripe_on=fam is not None, rivets=riv)
        if fn: fn(cv)
        out[name] = cv.image()
    for name, fn in ANIM.items():
        fam, riv = detect(name)
        frames = []
        for f in range(8):
            cv = casing(n, fam, seed=shash(name) & 0xFFFF, stripe_on=fam is not None, rivets=riv)
            fn(cv, f)
            frames.append(cv)
        out[name] = strip(frames)
    # ładowarka z animacją (błysk)
    frames = []
    for f in range(8):
        fam, riv = detect('charger_side')
        cv = casing(n, fam, seed=shash('charger_side') & 0xFFFF, rivets=riv)
        m_bolt(cv, mix(hx('8fd0ff'), hx('ffffff'), 0.5 + 0.5 * math.sin(f / 8 * 2 * math.pi)))
        frames.append(cv)
    out['charger_side_on'] = strip(frames)
    for name, (fam, acc, sym) in LOGI.items():
        a = hx(acc)
        out[name + '_front'] = logi_front(n, name, fam, a).image()
        out[name + '_back'] = logi_back(n, name, fam, a).image()
        out[name + '_side'] = logi_side(n, name, fam, a, sym).image()
        if name == 'buffer':
            out['buffer_top'] = logi_back(n, name, fam, a).image()
    return out
