"""Le donjon : cinq salles à la suite. « coupe » retire les murs avant et le plafond, pour les croquis."""
import sys
from blocs import *

DEEP = melange(('deepslate_bricks', 6), ('deepslate_tiles', 3), ('cobblestone', 1)); VIEUX = melange(('stone_bricks', 5), ('mossy_stone_bricks', 4), ('cobblestone', 1)); NOIR = melange(('polished_blackstone_bricks', 7), ('nether_bricks', 2)); GLACE = melange(('packed_ice', 6), ('blue_ice', 2), ('snow_block', 1))
SALLES = [("Le hall", 0, 0, 8, VIEUX, VIEUX), ("Le nid", 21, 0, 8, melange(('moss_block', 3), ('mossy_cobblestone', 4)), VIEUX), ("Le pont de lave", 21, -21, 8, DEEP, DEEP), ("La crypte gelée", 42, -21, 8, GLACE, DEEP), ("Le trône", 45, -48, 13, NOIR, NOIR)]

def donjon(coupe=False):
    c = Chantier(); H = 7
    for n, (nom, X, Z, r, sol, mur) in enumerate(SALLES):
        h = H + (4 if n == 4 else 0)
        c.boite(X - r, -2, Z - r, X + r, 0, Z + r, sol)
        c.boite(X - r, 1, Z - r, X - r, h, Z + r, mur); c.boite(X - r, 1, Z - r, X + r, h, Z - r, mur)
        c.boite(X + r, 1, Z - r, X + r, 1 if coupe else h, Z + r, mur); c.boite(X - r, 1, Z + r, X + r, 1 if coupe else h, Z + r, mur)
        if not coupe: c.boite(X - r, h + 1, Z - r, X + r, h + 1, Z + r, mur)
    def couloir(x1, z1, x2, z2, sol):
        c.vider(min(x1, x2), 1, min(z1, z2), max(x1, x2), 4, max(z1, z2)); c.boite(min(x1, x2), -1, min(z1, z2), max(x1, x2), 0, max(z1, z2), sol)
    couloir(8, -1, 13, 1, VIEUX); couloir(20, -13, 22, -8, DEEP); couloir(29, -22, 34, -20, DEEP); couloir(41, -36, 43, -29, NOIR)
    c.vider(-1, 1, 8, 1, 4, 8)
    # 1. Hall : piliers et lanternes
    for x in (-4, 4):
        for z in (-4, 4): c.boite(x, 1, z, x, 5, z, 'stone_bricks'); c.b(x, 6, z, 'lantern')
    c.boite(-1, 1, -7, 1, 1, -6, 'barrel')
    # 2. Nid : toiles et générateurs
    for x, y, z in [(14, 5, -6), (15, 6, -7), (14, 6, -5), (16, 6, -7), (14, 4, -7), (26, 1, 5), (27, 1, 4), (27, 2, 5), (15, 1, 5), (14, 6, 3), (14, 5, 2), (24, 6, -7), (25, 5, -7), (26, 6, -7), (18, 1, -5), (24, 1, 2)]: c.b(x, y, z, 'cobweb')
    c.b(17, 1, -4, 'spawner'); c.b(25, 1, -3, 'spawner'); c.b(20, 1, 4, 'spawner'); c.b(14, 3, 0, 'lantern')
    # 3. Pont de lave
    c.boite(14, 0, -28, 28, 0, -14, 'lava'); c.boite(20, 0, -22, 22, 0, -14, 'polished_deepslate'); c.boite(20, 0, -22, 28, 0, -20, 'polished_deepslate')
    for x, z in [(16, -18), (16, -25), (26, -26), (21, -27)]: c.boite(x, 0, z, x + 1, 1, z + 1, 'magma_block')
    c.vider(21, 0, -18, 22, 0, -17); c.boite(21, 0, -18, 22, 0, -17, 'lava'); c.vider(25, 0, -22, 25, 0, -21); c.boite(25, 0, -22, 25, 0, -21, 'lava')
    # 4. Crypte gelée : le gardien
    for x, z in [(37, -26), (47, -26), (47, -16)]: c.boite(x, 1, z, x, 4, z, 'packed_ice'); c.b(x, 5, z, 'blue_ice')
    c.boite(41, 1, -27, 43, 1, -25, 'snow_block'); c.boite(42, 2, -27, 42, 3, -27, 'blue_ice'); c.b(38, 1, -17, 'soul_lantern'); c.b(46, 1, -21, 'soul_lantern')
    # 5. Trône : boss final
    c.disque(45, 0, -48, 8, 'red_nether_bricks'); c.disque(45, 0, -48, 5, 'polished_blackstone_bricks'); c.disque(45, 0, -48, 2, 'magma_block')
    c.boite(41, 1, -60, 49, 1, -57, 'polished_blackstone_bricks'); c.boite(42, 2, -60, 48, 2, -58, 'polished_blackstone_bricks'); c.boite(44, 3, -60, 46, 3, -58, 'gold_block'); c.boite(44, 4, -60, 46, 7, -60, 'gold_block'); c.b(45, 8, -60, 'crying_obsidian')
    for x in (36, 54):
        for z in (-57, -48, -40): c.boite(x, 1, z, x, 8, z, 'nether_bricks'); c.b(x, 9, z, 'shroomlight')
    for x in (39, 40, 50, 51): c.b(x, 1, -59, 'chest')
    for z in (-54, -50, -46, -42): c.boite(32, 4, z, 32, 7, z + 1, 'red_wool')
    return c

if __name__ == '__main__':
    import json
    p, t = rendre(donjon(True), sys.argv[1], 7)
    print(json.dumps({'taille': t, 'points': {n: p(X, 9 if i < 4 else 13, Z - r) for i, (n, X, Z, r, *_) in enumerate(SALLES)}}, ensure_ascii=False))
