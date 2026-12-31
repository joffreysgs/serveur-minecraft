"""Écrit l'île pour le mod : une ligne de noms de blocs, puis x+64, y+64, z+64, numéro de bloc, un octet chacun."""
import gzip, os, sys
sys.dont_write_bytecode = True
from spawn import spawn
c = spawn()
# Ce qui rend bien sur un croquis mais pas en jeu : verre aux fenêtres, pas de lave qui coule, une porte pour entrer dans la cabane.
for (x, y, z), b in list(c.items()):
    if b == 'lava': c[(x, y, z)] = 'shroomlight'
    if b == 'lantern' and 3 <= y <= 4 and -8 <= x <= 8 and -31 <= z <= -20: c[(x, y, z)] = 'glass'
    if b == 'dark_oak_planks' and z == -21 and x == 0 and y < 4: del c[(x, y, z)]
for x in (-3, 3): c[(x, 6, -25)] = 'glowstone'
noms = sorted(set(c.values()))
brut = (','.join(noms) + '\n').encode() + bytes(v for (x, y, z), b in sorted(c.items(), key=lambda k: (k[0][1], k[0])) for v in (x + 64, y + 64, z + 64, noms.index(b)))
with open(os.path.join(os.path.dirname(os.path.abspath(__file__)), '../src/main/resources/data/cabane/ile.gz'), 'wb') as f: f.write(gzip.compress(brut, 9, mtime=0))
print(len(c), 'blocs', noms, 'bas', min(k[1] for k in c), 'haut', max(k[1] for k in c), 'rayon', max(max(abs(k[0]), abs(k[2])) for k in c))
print([c.get((0, y, 7)) for y in range(4)], [c.get((0, y, -21)) for y in range(5)])
