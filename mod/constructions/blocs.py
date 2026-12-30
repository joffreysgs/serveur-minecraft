"""Constructions en blocs : un dictionnaire (x, y, z) -> bloc Minecraft, et un rendu isométrique pour les croquis."""
import math, random
from PIL import Image, ImageDraw

COULEURS = {
 'grass_block': '#6a9b41', 'moss_block': '#5b7a2e', 'dirt': '#80593b', 'stone': '#7f7f80', 'cobblestone': '#727272', 'mossy_cobblestone': '#6a7758', 'stone_bricks': '#8b8a89', 'mossy_stone_bricks': '#76816a',
 'deepslate_bricks': '#4a4a50', 'deepslate_tiles': '#38383d', 'polished_deepslate': '#55555c', 'polished_blackstone_bricks': '#332d36', 'gravel': '#8a8482', 'dirt_path': '#a8874f', 'smooth_stone': '#a4a4a4',
 'oak_planks': '#a98650', 'spruce_planks': '#765631', 'spruce_log': '#4a3219', 'stripped_spruce_log': '#7d6036', 'dark_oak_planks': '#4a2f17', 'spruce_leaves': '#3d6440', 'oak_leaves': '#4f8a2c', 'cherry_leaves': '#e8a9c6',
 'red_terracotta': '#94402f', 'bricks': '#98604f', 'water': '#3f76d8', 'glass': '#cfe6ee', 'lantern': '#ffd36b', 'sea_lantern': '#d5ece6', 'glowstone': '#e8b45a', 'shroomlight': '#f29a4a', 'magma_block': '#a8481f', 'lava': '#f08a24',
 'red_wool': '#a8302a', 'yellow_wool': '#f3c430', 'blue_wool': '#3a48a8', 'white_wool': '#e8ebec', 'lime_wool': '#72b81f', 'sand': '#dcd0a0', 'purple_stained_glass': '#8d5cc4', 'light_blue_stained_glass': '#6fb8e0', 'orange_stained_glass': '#e08a3a', 'lime_stained_glass': '#7fd040',
 'obsidian': '#1e1530', 'crying_obsidian': '#4a1f9a', 'amethyst_block': '#8c62c8', 'bone_block': '#dcd6bd', 'cobweb': '#dfe4e6', 'packed_ice': '#8cb2f0', 'blue_ice': '#74a6f8', 'snow_block': '#f4fafa', 'gold_block': '#f5d340', 'nether_bricks': '#34191d', 'red_nether_bricks': '#54080b', 'soul_lantern': '#7fe6ea', 'chest': '#a8742a', 'spawner': '#2a3a48', 'iron_bars': '#8a8d8f', 'hay_block': '#c0a020', 'barrel': '#83602f'}

class Chantier(dict):
    def b(self, x, y, z, bloc): self[(x, y, z)] = bloc
    def boite(self, x1, y1, z1, x2, y2, z2, bloc):
        for x in range(x1, x2 + 1):
            for y in range(y1, y2 + 1):
                for z in range(z1, z2 + 1): self[(x, y, z)] = bloc(x, y, z) if callable(bloc) else bloc
    def disque(self, cx, y, cz, r, bloc, creux=None):
        for x in range(int(cx - r), int(cx + r) + 1):
            for z in range(int(cz - r), int(cz + r) + 1):
                d = math.hypot(x - cx, z - cz)
                if d <= r and (creux is None or d > creux): self[(x, y, z)] = bloc(x, y, z) if callable(bloc) else bloc
    def vider(self, x1, y1, z1, x2, y2, z2):
        for k in [k for k in self if x1 <= k[0] <= x2 and y1 <= k[1] <= y2 and z1 <= k[2] <= z2]: del self[k]

def melange(*poids):
    l = [b for b, n in poids for _ in range(n)]
    return lambda x, y, z: l[(x * 7919 + y * 104729 + z * 1299709 ^ (x * z * 31)) % len(l)]

def arbre(c, x, y, z, h):
    for i in range(h): c.b(x, y + i, z, 'spruce_log')
    for i in range(h // 3, h + 2):
        r = (h + 2 - i) * .42 + (.9 if (i % 2) else 0)
        for a in range(-4, 5):
            for b in range(-4, 5):
                if math.hypot(a, b) <= r and (a or b or i >= h): c.b(x + a, y + i, z + b, 'spruce_leaves')

def projeter(x, y, z, t, ox, oy): return ox + (x - z) * t, oy + (x + z) * t / 2 - y * t

def rendre(c, chemin, t=7, marge=24, nuit=False):
    rgb = {k: tuple(int(v[i:i + 2], 16) for i in (1, 3, 5)) for k, v in COULEURS.items()}
    pts = [projeter(*k, t, 0, 0) for k in c]
    x0, x1 = min(p[0] for p in pts), max(p[0] for p in pts); y0, y1 = min(p[1] for p in pts), max(p[1] for p in pts)
    ox, oy = marge + t - x0, marge + t - y0
    im = Image.new('RGBA', (int(x1 - x0 + 2 * marge + 2 * t), int(y1 - y0 + 2 * marge + 3 * t))); d = ImageDraw.Draw(im)
    lum = {'lantern', 'sea_lantern', 'glowstone', 'shroomlight', 'lava', 'magma_block', 'soul_lantern'}
    haut = {}
    for (x, y, z) in c: haut[(x, z)] = max(haut.get((x, z), -99), y)
    alea = random.Random(3)
    for (x, y, z) in sorted(c, key=lambda k: (k[0] + k[2] + k[1], k[1])):
        b = c[(x, y, z)]
        h, g, r = (x, y + 1, z) not in c, (x, y, z + 1) not in c, (x + 1, y, z) not in c
        if not (h or g or r): continue
        px, py = projeter(x, y, z, t, ox, oy)
        ombre = .78 if any((x + i, y + i, z) in c or (x + i, y + i + 1, z) in c for i in range(1, 7)) and b not in lum else 1
        n = alea.uniform(.94, 1.05)
        def col(f):
            f = 1.08 * n if b in lum else f * n * ombre * (.62 if nuit else 1)
            v = [min(255, int(q * f)) for q in rgb[b]]
            return (*v, 255)
        if h: d.polygon([(px, py - t / 2), (px + t, py), (px, py + t / 2), (px - t, py)], fill=col(1.06))
        if g: d.polygon([(px - t, py), (px, py + t / 2), (px, py + t * 1.5), (px - t, py + t)], fill=col(.8))
        if r: d.polygon([(px + t, py), (px, py + t / 2), (px, py + t * 1.5), (px + t, py + t)], fill=col(.62))
    im.save(chemin)
    return lambda x, y, z: projeter(x, y, z, t, ox, oy), im.size
