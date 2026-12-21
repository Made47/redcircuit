import sys, os, json, glob, shutil, zipfile
sys.path.insert(0, '/home/claude/hd')
from PIL import Image
import build_all
MOD = '/home/claude/redcircuit/src/main/resources/assets/redcircuit/textures'
OLD = build_all.OLDT
OUT = '/mnt/user-data/outputs'
ICON = ['alloy_furnace_front', 'battery_box_side', 'sorting_machine_front', 'iron_fluid_tank_side']
report = []
for res in (32, 64):
    for legacy in (False, True):
        b, it = build_all.generate(res, legacy)
        src = OLD if legacy else MOD
        name = f'RedCircuit-Faithful-{res}x' + ('-1.7.10' if legacy else '')
        root = f'/tmp/rp/{name}'; shutil.rmtree(root, ignore_errors=True)
        T = f'{root}/assets/redcircuit/textures'
        miss = []
        for f in glob.glob(src + '/**/*.png', recursive=True):
            rel = os.path.relpath(f, src); nm = os.path.basename(f)[:-4]
            folder = rel.split('/')[0]
            img = (it if folder.startswith('item') else b).get(nm) or b.get(nm) or it.get(nm)
            if img is None: miss.append(rel); continue
            o = Image.open(f)
            frames = o.height // o.width if o.height > o.width else 1
            got = img.height // img.width
            if got != frames: report.append(f'{name}: {rel} klatki {got} != {frames}')
            os.makedirs(os.path.dirname(f'{T}/{rel}'), exist_ok=True)
            img.save(f'{T}/{rel}')
            if os.path.exists(f + '.mcmeta'): shutil.copy(f + '.mcmeta', f'{T}/{rel}.mcmeta')
        desc = f'RedCircuit – Faithful {res}x (rysowane natywnie)'
        meta = {'pack': {'pack_format': 1, 'description': desc}} if legacy else \
               {'pack': {'pack_format': 15, 'supported_formats': [15, 999], 'min_format': 15, 'max_format': 999, 'description': desc}}
        json.dump(meta, open(f'{root}/pack.mcmeta', 'w', encoding='utf-8'), ensure_ascii=False, indent=2)
        icon = Image.new('RGBA', (128, 128))
        for i, n in enumerate(ICON):
            t = b[n].crop((0, 0, b[n].width, b[n].width)).resize((64, 64), Image.NEAREST)
            icon.paste(t, ((i % 2) * 64, (i // 2) * 64))
        icon.save(f'{root}/pack.png')
        z = f'{OUT}/{name}.zip'
        if os.path.exists(z): os.remove(z)
        with zipfile.ZipFile(z, 'w', zipfile.ZIP_DEFLATED) as zf:
            for d, _, fs in os.walk(root):
                for f in sorted(fs):
                    p = os.path.join(d, f); zf.write(p, os.path.relpath(p, root))
        print(name, 'brak:', miss, os.path.getsize(z) // 1024, 'KB')
print('\n'.join(report) or 'klatki ok')
