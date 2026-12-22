import sys, os, json, glob, shutil
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import machines, misc, gates, items

OLDT = '' + os.path.join(os.path.dirname(os.path.abspath(__file__)), 'ref1710') + ''


def generate(n, legacy=False):
    blocks = {}
    blocks.update(machines.build(n)); blocks.update(misc.build(n)); blocks.update(gates.build(n))
    its = items.build(n)
    if legacy:
        from PIL import Image
        BR, BH = misc.hx('c9a24a'), misc.hx('f0cf78')
        blocks['fluid_pipe_run_u'] = misc.pipe(n, BH, BR, BR, 3).image()
        blocks['fluid_pipe_run_v'] = misc.pipe(n, BH, BR, BR, 12).image()
        for o in ('azurite', 'tin', 'silver', 'copper'):
            blocks[f'{o}_ore'] = misc.ore_block(n, f'{OLDT}/blocks/{o}_ore.png').image()
        for d in misc.DYES:
            p = f'{OLDT}/items/insulated_wire_{d}.png'
            if os.path.exists(p):
                im = Image.open(p).convert('RGBA')
                cs = sorted([c for c in im.getdata() if c[3]], key=lambda c: sum(c[:3]))
                its[f'insulated_wire_{d}'] = misc.wire_item(n, cs[len(cs) * 6 // 10][:3] + (255,)).image()
        its['signal_alloy_wire'] = misc.wire_item(n, misc.hx('9e2318')).image()
        its['nugget_base'] = misc.nugget(n).image()
    return blocks, its

if __name__ == '__main__':
    MOD = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'ref16') + ''
    OLD = '' + os.path.join(os.path.dirname(os.path.abspath(__file__)), 'ref1710') + ''
    for n in (32, 64):
        b, i = generate(n)
        d = f'/tmp/hd{n}'; shutil.rmtree(d, ignore_errors=True); os.makedirs(d + '/block'); os.makedirs(d + '/item')
        for k, v in b.items(): v.save(f'{d}/block/{k}.png')
        for k, v in i.items(): v.save(f'{d}/item/{k}.png')
    want_b = {os.path.basename(f)[:-4] for f in glob.glob(MOD + '/block/*.png')}
    want_i = {os.path.basename(f)[:-4] for f in glob.glob(MOD + '/item/*.png')}
    print('brak blok:', sorted(want_b - set(b)), 'nadmiar:', sorted(set(b) - want_b))
    print('brak item:', sorted(want_i - set(i)))
    old = {}
    for f in glob.glob(OLD + '/**/*.png', recursive=True):
        rel = os.path.relpath(f, OLD); old[rel] = os.path.basename(f)[:-4]
    miss = [r for r, nm in old.items() if nm not in b and nm not in i]
    print('1.7.10 brak:', len(miss), miss[:60])
