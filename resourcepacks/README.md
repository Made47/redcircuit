# Paczki zasobów RedCircuit – Faithful 32x / 64x (opcjonalne)

| Plik | Wersje Minecrafta |
|---|---|
| `RedCircuit-Faithful-32x.zip`, `RedCircuit-Faithful-64x.zip` | 1.20.1 – 26.x (Forge, NeoForge, Fabric) |
| `RedCircuit-Faithful-32x-1.7.10.zip`, `RedCircuit-Faithful-64x-1.7.10.zip` | Forge 1.7.10 |

Wrzuć zip do folderu `resourcepacks` i włącz w Opcje → Paczki zasobów (nad paczką Faithful, jeśli jej używasz).

Tekstury są **rysowane natywnie** w 32 i 64 px (nie powiększane) przez skrypty w `generator/`,
według wytycznych Faithful 32x/64x: linie i obrysy 1 px (32x) / 2 px (64x), depth shading, wygładzanie kształtów
jednym kolorem przejściowym z palety, liniowy dithering na metalu, bez szumu. Z tekstur 16x odczytywany jest tylko
układ (położenie przewodów na bramkach, skupisk rudy, rodzina paska), nie piksele.

Przebudowa: `cd generator && python3 pack.py` (ścieżki do tekstur 16x na górze plików).
