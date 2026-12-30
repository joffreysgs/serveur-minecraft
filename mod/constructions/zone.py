"""Croquis : l'île au-dessus du vrai monde, et la zone sûre de 4 chunks."""
import math, sys
sys.dont_write_bytecode = True
from blocs import *
from spawn import spawn

def zone(R=64, bas=-74):
    c = Chantier()
    for x in range(-82, 83):
        for z in range(-82, 83):
            d = math.hypot(x, z)
            if d > 82: continue
            h = round(5 * math.sin(x / 17 + 1) + 4 * math.cos(z / 14) + 3 * math.sin((x + z) / 11))
            eau = h < -4
            for y in range(h - 3, h + 1): c.b(x, bas + y, z, 'sand' if eau or h == -4 else 'grass_block' if y == h else 'dirt')
            if eau:
                for y in range(h + 1, -3): c.b(x, bas + y, z, 'water')
            if R - 1.2 < d <= R + .8: c.b(x, bas + max(h, -4) + 1, z, 'gold_block')
            elif not eau and d < 80 and (x * 71 + z * 137 + x * z) % 211 == 0: arbre(c, x, bas + h + 1, z, 7)
    for (x, y, z), b in spawn().items(): c[(x, y, z)] = b
    return c

if __name__ == '__main__':
    import json
    p, t = rendre(zone(), sys.argv[1], 5)
    print(json.dumps({'taille': t, 'ile': p(46, 0, 10), 'bord': p(45, -74, 45), 'sol': p(0, -74, 60), 'dehors': p(79, -74, -10)}))
