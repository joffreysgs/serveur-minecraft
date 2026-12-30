"""Le spawn : une île dans son propre monde, donc rien à raser et aucun risque pour les constructions des joueurs."""
import math, sys
from blocs import *

def spawn():
    c = Chantier(); R = 44
    pave = melange(('stone_bricks', 6), ('mossy_stone_bricks', 2), ('cobblestone', 1)); roche = melange(('stone', 5), ('cobblestone', 2), ('mossy_cobblestone', 1)); chemin = melange(('dirt_path', 6), ('gravel', 2))
    bord = lambda a: R + 2.2 * math.sin(a * 3 + 1) + 1.6 * math.sin(a * 7)
    for x in range(-R - 5, R + 6):
        for z in range(-R - 5, R + 6):
            d = math.hypot(x, z); r = bord(math.atan2(z, x))
            if d > r: continue
            p = int((1 - (d / r) ** 1.6) * 17 + 2 + (x * 13 + z * 7) % 3)
            for y in range(-p, 0): c.b(x, y, z, 'dirt' if y > -3 else roche(x, y, z))
            c.b(x, 0, z, 'grass_block')
    lieux = {'boutique': (28, 6), 'portails': (-27, 8), 'arene': (4, 29), 'donjon': (20, -25), 'boss': (-22, -23), 'cabane': (0, -21)}
    for (lx, lz) in lieux.values():
        n = int(math.hypot(lx, lz))
        for i in range(n + 1):
            for a in (-1, 0, 1):
                for b in (-1, 0, 1): c.b(round(lx * i / n) + a, 0, round(lz * i / n) + b, chemin(i, a, b))
    # Place centrale et fontaine
    c.disque(0, 0, 0, 10, pave); c.disque(0, 1, 0, 4.4, 'stone_bricks', 3.3); c.disque(0, 1, 0, 3.3, 'water')
    c.boite(0, 1, 0, 0, 4, 0, 'stone_bricks'); c.b(0, 5, 0, 'sea_lantern')
    for a in range(8):
        x, z = round(9 * math.cos(a * math.pi / 4 + .39)), round(9 * math.sin(a * math.pi / 4 + .39)); c.boite(x, 1, z, x, 2, z, 'spruce_log'); c.b(x, 3, z, 'lantern')
    # La cabane, comme dans le launcher
    X, Z = 0, -25
    c.boite(X - 6, 1, Z - 4, X + 6, 1, Z + 4, 'cobblestone'); c.boite(X - 6, 2, Z - 4, X + 6, 6, Z + 4, 'spruce_planks'); c.vider(X - 5, 2, Z - 3, X + 5, 6, Z + 3)
    for sx in (-6, 6):
        for sz in (-4, 4): c.boite(X + sx, 1, Z + sz, X + sx, 6, Z + sz, 'spruce_log')
    c.boite(X - 1, 2, Z + 4, X + 1, 4, Z + 4, 'dark_oak_planks')
    for x in (-4, 4): c.boite(X + x - 1, 3, Z + 4, X + x + 1, 4, Z + 4, 'lantern')
    for z in (-2, 2): c.boite(X + 6, 3, Z + z - 1, X + 6, 4, Z + z, 'lantern')
    for i in range(6): c.boite(X - 8, 6 + i, Z - 6 + i, X + 8, 6 + i, Z + 6 - i, 'red_terracotta')
    c.boite(X + 4, 7, Z - 3, X + 5, 14, Z - 2, 'stone_bricks')
    # Boutiques
    for i, l in enumerate(['red_wool', 'yellow_wool', 'blue_wool', 'lime_wool']):
        x, z = 29 + (i % 2) * 7 - 3, 2 + (i // 2) * 8
        for sx in (0, 4):
            for sz in (0, 3): c.boite(x + sx, 1, z + sz, x + sx, 3, z + sz, 'spruce_log')
        c.boite(x, 1, z + 3, x + 4, 1, z + 3, 'barrel'); c.b(x + 2, 1, z + 1, 'chest')
        for a in range(-1, 6): c.boite(x + a, 4, z - 1, x + a, 4, z + 4, l if a % 2 else 'white_wool')
    # Portails vers les lieux publics
    for i, v in enumerate(['lime_stained_glass', 'orange_stained_glass', 'light_blue_stained_glass', 'purple_stained_glass']):
        x, z = -32 + abs(i - 1.5).__int__() * 2, -1 + i * 6
        c.boite(x, 1, z, x, 6, z + 4, 'polished_deepslate'); c.boite(x, 2, z + 1, x, 5, z + 3, v); c.b(x, 7, z + 2, 'sea_lantern'); c.boite(x + 1, 0, z, x + 3, 0, z + 4, pave)
    # Arène de duel, en contrebas de gradins
    A = (4, 31); c.disque(*[A[0], 0, A[1]], 11, 'sand')
    for h, (r1, r0) in enumerate([(12, 9), (12, 10), (12, 11)]): c.disque(A[0], h + 1, A[1], r1, pave, r0)
    c.vider(A[0] - 2, 1, A[1] - 13, A[0] + 2, 4, A[1] - 8)
    for a in range(10):
        x, z = A[0] + round(11.6 * math.cos(a * math.pi / 5 + .3)), A[1] + round(11.6 * math.sin(a * math.pi / 5 + .3))
        if (x, 3, z) in c: c.boite(x, 4, z, x, 6, z, 'stone_bricks'); c.b(x, 7, z, 'red_wool' if a % 2 else 'yellow_wool')
    # Entrée du donjon : une tour en ruine
    x, z = 22, -28; mur = melange(('deepslate_bricks', 5), ('deepslate_tiles', 3), ('mossy_cobblestone', 1))
    for y in range(1, 15): c.disque(x, y, z, 6.3, mur, 4.9)
    for a in range(-6, 7):
        for b in range(-6, 7):
            for y in range(10, 15):
                if (a * 3 + b * 5 + y * 7) % 9 < y - 9 and (x + a, y, z + b) in c: del c[(x + a, y, z + b)]
    c.vider(x - 2, 1, z + 4, x + 1, 5, z + 7); c.boite(x - 3, 1, z + 6, x - 3, 6, z + 6, 'polished_deepslate'); c.boite(x + 2, 1, z + 6, x + 2, 6, z + 6, 'polished_deepslate'); c.boite(x - 3, 7, z + 6, x + 2, 7, z + 6, 'polished_deepslate')
    c.b(x - 3, 8, z + 6, 'soul_lantern'); c.b(x + 2, 8, z + 6, 'soul_lantern'); c.disque(x, 0, z, 5, 'obsidian'); c.disque(x, 1, z, 2, 'crying_obsidian')
    # Porte des boss : un crâne géant
    x, z = -25, -27
    os = melange(('bone_block', 8), ('smooth_stone', 1))
    F = z + 6  # face avant
    c.boite(x - 7, 6, z - 6, x + 7, 15, F, os); c.boite(x - 6, 16, z - 5, x + 6, 16, F - 1, os); c.boite(x - 4, 17, z - 3, x + 4, 17, F - 3, os)
    for sx in (-7, 7):
        for sz in (z - 6, F):
            for y in list(range(6, 9)) + [14, 15]: c.pop((x + sx, y, sz), None)
    c.boite(x - 5, 1, z - 4, x + 5, 5, F, os); c.boite(x - 5, 5, F, x + 5, 5, F, 'obsidian')
    for s in (-1, 1):  # orbites
        g, d = sorted((x + s * 2, x + s * 5))
        c.boite(g, 9, F, d, 12, F, 'obsidian'); c.boite(g + 1, 10, F, d - 1, 11, F, 'lava')
        c.boite(x + 7, 9, z - 1, x + 7, 11, z + 2, 'smooth_stone')
    c.boite(x, 7, F, x, 8, F, 'obsidian')
    for i in (-4, -2, 0, 2, 4): c.b(x + i, 5, F, 'bone_block')
    c.vider(x - 2, 1, z + 2, x + 2, 3, F); c.boite(x - 2, 1, z + 1, x + 2, 3, z + 1, 'crying_obsidian')
    libre = lambda x, z: all(math.hypot(x - a, z - b) > 13 for a, b in [(28, 6), (-29, 9), A, (22, -28), (-25, -27), (0, -25)]) and math.hypot(x, z) > 15 and c.get((x, 0, z)) == 'grass_block'
    for x, z, h in [(-23, 28, 8), (-10, 34, 9), (38, -10, 9), (-40, -8, 10), (-38, 24, 8), (40, 18, 7), (-16, 38, 7), (39, -6, 7), (24, 30, 6), (12, -39, 9), (-11, -39, 10), (-34, -13, 9)]:
        if libre(x, z): arbre(c, x, 1, z, h)
    return c

ETIQUETTES = {'Cabane': (0, 13, -25), 'Fontaine': (0, 6, 0), 'Boutiques': (31, 6, 8), 'Portails': (-31, 9, 10), 'Arène de duel': (4, 8, 31), 'Donjon': (22, 16, -28), 'Boss': (-25, 14, -27)}
if __name__ == '__main__':
    import json
    p, t = rendre(spawn(), sys.argv[1], 7); print(json.dumps({'taille': t, 'blocs': len(spawn()), 'points': {k: p(*v) for k, v in ETIQUETTES.items()}}, ensure_ascii=False))
