"""Pełny przebieg: mastery 512 (bramki 1024) -> 16 (wzorzec z liniami 1 j.), 32/64/512 (linie 0.5 j.)."""
import sys, os, time, importlib, shutil
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import eng
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'out')
COLORS = {16: 24, 32: 28, 64: 32}

def run(line_u, targets, save_master):
    eng.LINE_U = line_u
    import base, machines, misc, gates, items, build_all, gates2, items2
    for m in (base, machines, misc, gates, items, build_all, gates2, items2): importlib.reload(m)
    t0 = time.time()
    groups = []
    def emit(kind, name, img):
        design = img
        tile = name.startswith(('insulated_', 'signal_alloy_o', 'power_alloy_wire', 'bundled', 'encased_', 'fluid_pipe', 'tube', 'restriction_tube'))
        img = eng.finish_master(img, seed=sum(map(ord, name)), tile=tile)
        for t in targets:
            d = f'{OUT}/{t}/{kind}'; os.makedirs(d, exist_ok=True)
            eng.downscale(design, t, colors=COLORS[t], design=design).save(f'{d}/{name}.png')
        if save_master:
            d = f'{OUT}/512/{kind}'; os.makedirs(d, exist_ok=True)
            img.save(f'{d}/{name}.png')
    only_gates = len(sys.argv) > 2 and sys.argv[2] == 'gates'
    for fn in ((lambda n: gates2.build(n // 2)),) if only_gates else (machines.build, misc.build, lambda n: gates2.build(n // 2)):
        for k, v in fn(512).items(): emit('block', k, v)
        print(getattr(fn, '__module__', 'gates'), round(time.time() - t0), flush=True)
    if only_gates:
        print('done', line_u, round(time.time() - t0), flush=True); return
    for k, v in items2.build(512).items(): emit('item', k, v)
    # dodatki 1.7.10
    BR, BH = misc.hx('c9a24a'), misc.hx('f0cf78')
    emit('block', 'fluid_pipe_run_u', misc.pipe(512, BH, BR, BR, 3).image())
    emit('block', 'fluid_pipe_run_v', misc.pipe(512, BH, BR, BR, 12).image())
    for o in ('azurite', 'tin', 'silver', 'copper'):
        emit('block', f'{o}_ore', misc.ore_block(512, f'{build_all.OLDT}/blocks/{o}_ore.png').image())
    from PIL import Image
    for d in misc.DYES:
        p = f'{build_all.OLDT}/items/insulated_wire_{d}.png'
        if os.path.exists(p):
            im = Image.open(p).convert('RGBA')
            cs = sorted([c for c in im.get_flattened_data() if c[3]], key=lambda c: sum(c[:3]))
            emit('item', f'insulated_wire_{d}', misc.wire_item(512, cs[len(cs) * 6 // 10][:3] + (255,)).image())
    emit('item', 'signal_alloy_wire', misc.wire_item(512, misc.hx('9e2318')).image())
    emit('item', 'nugget_base', misc.nugget(512).image())
    print('done', line_u, round(time.time() - t0), flush=True)

if __name__ == '__main__':
    which = sys.argv[1]
    if which == '16': run(1.0, (16,), False)
    else: run(0.5, (32, 64), True)
