"""Paczki 32x/64x/512x (nowe wersje i 1.7.10) z gotowych plików /tmp/hdm/<rozmiar>."""
import os, json, glob, shutil, zipfile
from PIL import Image
MOD = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'ref16'); OLD = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'ref1710')
G = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'out'); OUT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
for res in (32, 64, 512):
    for legacy in (False, True):
        src = OLD if legacy else MOD
        name = f'RedCircuit-{res}x' + ('-1.7.10' if legacy else '')
        root = f'/tmp/rp/{name}'; shutil.rmtree(root, ignore_errors=True)
        T = f'{root}/assets/redcircuit/textures'
        miss = []
        for f in glob.glob(src + '/**/*.png', recursive=True):
            rel = os.path.relpath(f, src); nm = os.path.basename(f)[:-4]
            folder = rel.split('/')[0]
            cand = [f'{G}/{res}/item/{nm}.png', f'{G}/{res}/block/{nm}.png'] if folder.startswith('item') else [f'{G}/{res}/block/{nm}.png', f'{G}/{res}/item/{nm}.png']
            s = next((c for c in cand if os.path.exists(c)), None)
            if not s: miss.append(rel); continue
            os.makedirs(os.path.dirname(f'{T}/{rel}'), exist_ok=True)
            shutil.copy(s, f'{T}/{rel}')
            if os.path.exists(f + '.mcmeta'): shutil.copy(f + '.mcmeta', f'{T}/{rel}.mcmeta')
        os.makedirs(f'{T}/gui', exist_ok=True)
        shutil.copy(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'out', 'gui', f'widgets_{res}x.png'), f'{T}/gui/widgets.png')
        meta = {'pack': {'pack_format': 1, 'description': f'RedCircuit {res}x'}} if legacy else \
               {'pack': {'pack_format': 15, 'supported_formats': [15, 999], 'min_format': 15, 'max_format': 999, 'description': f'RedCircuit {res}x'}}
        json.dump(meta, open(f'{root}/pack.mcmeta', 'w', encoding='utf-8'), ensure_ascii=False, indent=2)
        icon = Image.new('RGBA', (128, 128))
        for i, n in enumerate(['alloy_furnace_front', 'battery_box_side', 'sorting_machine_front', 'iron_fluid_tank_side']):
            t = Image.open(f'{G}/{res}/block/{n}.png'); t = t.crop((0, 0, t.width, t.width)).resize((64, 64), Image.LANCZOS if res > 64 else Image.NEAREST)
            icon.paste(t, ((i % 2) * 64, (i // 2) * 64))
        icon.save(f'{root}/pack.png')
        z = f'{OUT}/{name}.zip'
        if os.path.exists(z): os.remove(z)
        with zipfile.ZipFile(z, 'w', zipfile.ZIP_DEFLATED) as zf:
            for d, _, fs in os.walk(root):
                for fn in sorted(fs):
                    p = os.path.join(d, fn); zf.write(p, os.path.relpath(p, root))
        print(name, 'brak:', miss, os.path.getsize(z) // 1024, 'KB')
