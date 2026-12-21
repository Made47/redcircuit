"""Powiększanie tekstur RedCircuit w stylu Faithful: Scale2x (EPX) + delikatna faktura.

up.py <katalog_textures> <katalog_wyjściowy> <mnożnik 2|4>
"""
import sys, os, glob, shutil
import numpy as np
from PIL import Image

def scale2x(a, wrap):
    """EPX/Scale2x na tablicy HxWx4 (porównanie pełnych RGBA)."""
    p = np.pad(a, ((1, 1), (1, 1), (0, 0)), mode='wrap' if wrap else 'edge')
    A = p[:-2, :-2]; B = p[:-2, 1:-1]; C = p[:-2, 2:]
    D = p[1:-1, :-2]; E = a; F = p[1:-1, 2:]
    G = p[2:, :-2]; H = p[2:, 1:-1]; I = p[2:, 2:]
    eq = lambda x, y: np.all(x == y, axis=2)
    BH, DF = eq(B, H), eq(D, F)
    ok = ~BH & ~DF
    # róg ścinany tylko na ukośnych schodkach (kształt ciągnie się po skosie), nie w narożnikach prostokątów
    d1 = eq(C, E) | eq(G, E)   # skos „/”
    d2 = eq(A, E) | eq(I, E)   # skos „\\”
    E0 = np.where((ok & eq(D, B) & d1)[..., None], D, E)
    E1 = np.where((ok & eq(B, F) & d2)[..., None], F, E)
    E2 = np.where((ok & eq(D, H) & d2)[..., None], D, E)
    E3 = np.where((ok & eq(H, F) & d1)[..., None], F, E)
    h, w = a.shape[:2]
    out = np.zeros((h * 2, w * 2, 4), a.dtype)
    out[0::2, 0::2] = E0; out[0::2, 1::2] = E1; out[1::2, 0::2] = E2; out[1::2, 1::2] = E3
    return out

def bevel(src, x, k, wrap):
    """Cieniowanie krawędzi kształtów w obrębie dawnych pikseli: jasna góra/lewa, ciemny dół/prawa."""
    p = np.pad(src.astype(np.int16), ((1, 1), (1, 1), (0, 0)), mode='wrap' if wrap else 'edge')
    c = src.astype(np.int16)
    def diff(n):
        return (np.abs(n[..., :3] - c[..., :3]).sum(axis=2) > 80) & (n[..., 3] > 0)
    up, dn, lf, rt = diff(p[:-2, 1:-1]), diff(p[2:, 1:-1]), diff(p[1:-1, :-2]), diff(p[1:-1, 2:])
    h, w = src.shape[:2]
    adj = np.zeros((h * k, w * k), np.int16)
    big = lambda m: np.kron(m.astype(np.int16), np.ones((k, k), np.int16))
    sub = np.zeros((k, k), np.int16)
    row = np.arange(h * k) % k; col = np.arange(w * k) % k
    top = (row == 0)[:, None]; bot = (row == k - 1)[:, None]
    lef = (col == 0)[None, :]; rig = (col == k - 1)[None, :]
    adj += np.where(top & (big(up) > 0), 14, 0)
    adj += np.where(lef & (big(lf) > 0), 9, 0)
    adj -= np.where(bot & (big(dn) > 0), 16, 0)
    adj -= np.where(rig & (big(rt) > 0), 11, 0)
    rgb = x[..., :3].astype(np.int16)
    keep = (x[..., 3] == 255)
    # tylko tam, gdzie powiększony piksel nadal ma kolor z oryginału (nie na ściętych skosach)
    same = np.all(x == np.kron(src, np.ones((k, k, 1), src.dtype)), axis=2)
    m = keep & same
    rgb = np.where(m[..., None], rgb + adj[..., None], rgb)
    x = x.copy()
    x[..., :3] = np.clip(rgb, 0, 255).astype(np.uint8)
    return x

_noise = {}
def noise(h, w, k):
    """Wspólne pole szumu (to samo dla wszystkich tekstur) - złączenia rur/kabli bez szwów."""
    key = (h, w, k)
    if key not in _noise:
        rng = np.random.default_rng(1729)
        cell = max(1, k // 2)          # grudki 1x1 (32x) / 2x2 (64x) - ostre, „pikselowe”
        n = rng.integers(-1, 2, size=(512 // cell + 1, 512 // cell + 1)).astype(np.int16)
        n = np.kron(n, np.ones((cell, cell), np.int16))
        _noise[key] = n
    return _noise[key][:h, :w]

def upscale(img, k, wrap, frames=1):
    a = np.array(img.convert('RGBA'))
    fh = a.shape[0] // frames
    outs = []
    for f in range(frames):
        x = a[f * fh:(f + 1) * fh]
        src = x
        for _ in range({2: 1, 4: 2}[k]):
            x = scale2x(x, wrap)
        x = bevel(src, x, k, wrap)
        # faktura: ±3 poziomy jasności na pełnych pikselach o średniej jasności
        h, w = x.shape[:2]
        n = noise(h, w, k) * 3
        rgb = x[..., :3].astype(np.int16)
        lum = rgb.mean(axis=2)
        mask = (x[..., 3] == 255) & (lum > 24) & (lum < 235)
        rgb = np.where(mask[..., None], rgb + n[..., None], rgb)
        x[..., :3] = np.clip(rgb, 0, 255).astype(np.uint8)
        outs.append(x)
    return Image.fromarray(np.concatenate(outs, 0), 'RGBA')

def run(src, dst, k):
    for f in glob.glob(os.path.join(src, '**/*'), recursive=True):
        rel = os.path.relpath(f, src); out = os.path.join(dst, rel)
        if os.path.isdir(f): continue
        os.makedirs(os.path.dirname(out), exist_ok=True)
        if f.endswith('.mcmeta'):
            shutil.copy(f, out); continue
        if not f.endswith('.png'): continue
        im = Image.open(f)
        w, h = im.size
        frames = h // w if h > w and h % w == 0 else 1
        is_block = ('/block' in rel.replace('\\', '/') or rel.startswith('block'))
        upscale(im, k, wrap=is_block, frames=frames).save(out)

if __name__ == '__main__':
    run(sys.argv[1], sys.argv[2], int(sys.argv[3]))
