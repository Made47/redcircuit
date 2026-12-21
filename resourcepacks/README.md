# Paczki zasobów RedCircuit – Faithful 32x / 64x (opcjonalne)

| Plik | Wersje Minecrafta |
|---|---|
| `RedCircuit-Faithful-32x.zip`, `RedCircuit-Faithful-64x.zip` | 1.20.1 – 26.x (Forge, NeoForge, Fabric) |
| `RedCircuit-Faithful-32x-1.7.10.zip`, `RedCircuit-Faithful-64x-1.7.10.zip` | Forge 1.7.10 |

Wrzuć zip do folderu `resourcepacks` i włącz w Opcje → Paczki zasobów (nad paczką Faithful, jeśli jej używasz).

Tekstury powstają z tekstur 16x moda według wytycznych Faithful 32x/64x: `python3 faithful_upscale.py <textures> <wyjście> 2|4`
- tylko kolory z oryginalnej palety, szum scalony w czyste pola + delikatny liniowy dithering,
- długie linie i obrysy 1 px w 32x / 2 px w 64x,
- schodki na skosach wygładzone kolorem przejściowym z palety (anti-aliasing),
- nity narysowane od nowa jako okrągłe z jasnym i ciemnym brzegiem.
