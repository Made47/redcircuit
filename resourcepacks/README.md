# Tekstury RedCircuit – 16x (w modzie), 32x / 64x / 512x (opcjonalne paczki)

Wszystkie tekstury są rysowane wektorowo w **512 px** (bramki 1024 px) z dodatkowymi detalami
(szczotkowany metal, miękkie światło, nacięcia nitów) i **zmniejszane** do 16/32/64:
w każdym pikselu wybierany jest dominujący kolor projektu (ostre piksele, bez rozmycia), a przy
remisie rzadszy kolor, żeby drobne detale nie znikały. Dla 16x używany jest osobny wzorzec 512
z grubszymi liniami (1 jednostka), dla 32x/64x/512x - z liniami 0,5 jednostki.

| Plik | Wersje Minecrafta |
|---|---|
| `RedCircuit-32x.zip`, `RedCircuit-64x.zip` | 1.20.1 – 26.x (Forge, NeoForge, Fabric) |
| `RedCircuit-32x-1.7.10.zip`, `RedCircuit-64x-1.7.10.zip` | Forge 1.7.10 |
| `RedCircuit-512x*.zip` | w Releases (za duże do repozytorium, ~90 MB) |

Przebudowa: `cd generator && python3 run_master.py 16 && python3 run_master.py 3264 && python3 pack2.py`
(`ref16/`, `ref1710/` - zamrożone wzorce układu: położenie przewodów na bramkach, rud, rodziny pasków).
