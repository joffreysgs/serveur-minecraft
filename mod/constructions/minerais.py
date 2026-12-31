"""Écrit tout ce que le jeu lit pour les minerais : textures, modèles, recettes, butin, étiquettes, placement dans le monde, noms."""
import json, os, random, sys
from PIL import Image
sys.dont_write_bytecode = True
from motifs import T, G, R

RES = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../src/main/resources')
h = lambda s: tuple(int(s[i:i + 2], 16) for i in (1, 3, 5)) + (255,)

def ecrire(chemin, o):
    p = os.path.join(RES, chemin); os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, 'w') as f: json.dump(o, f, ensure_ascii=False, separators=(',', ':'))

def image(im, chemin):
    p = os.path.join(RES, 'assets/cabane/textures', chemin + '.png'); os.makedirs(os.path.dirname(p), exist_ok=True); im.save(p)

def palette(g):
    c = G[g]; p = dict(zip('1234', map(h, c)))
    p.update({'k': tuple(int(v * .42) for v in h(c[0])[:3]) + (255,), 's': h('#7b5637'), 'S': h('#4a2f1b')}); return p

def objet(id, im, tenu=False):
    image(im, 'item/' + id)
    ecrire(f'assets/cabane/models/item/{id}.json', {'parent': 'minecraft:item/' + ('handheld' if tenu else 'generated'), 'textures': {'layer0': 'cabane:item/' + id}})
    ecrire(f'assets/cabane/items/{id}.json', {'model': {'type': 'minecraft:model', 'model': 'cabane:item/' + id}})

def bloc(id, im, faces=None):
    image(im, 'block/' + id)
    ecrire(f'assets/cabane/models/block/{id}.json', {'parent': 'minecraft:block/cube_all', 'textures': {'all': 'cabane:block/' + id}} if not faces else
           {'parent': 'minecraft:block/cube_bottom_top', 'textures': {'side': 'cabane:block/' + id, 'top': faces, 'bottom': faces}})
    ecrire(f'assets/cabane/blockstates/{id}.json', {'variants': {'': {'model': 'cabane:block/' + id}}})
    ecrire(f'assets/cabane/items/{id}.json', {'model': {'type': 'minecraft:model', 'model': 'cabane:block/' + id}})

def roche(g, base, var, graine):
    r = random.Random(graine); im = Image.new('RGBA', (16, 16)); P = palette(g)
    for y in range(16):
        for x in range(16):
            d = r.randint(-var, var) if (x + y) % 2 else r.randint(-var // 2, var // 2)
            im.putpixel((x, y), tuple(max(0, min(255, q + d)) for q in base) + (255,))
    for cx, cy in [(3, 3), (10, 2), (6, 8), (12, 8), (3, 12), (10, 13)]:
        for dx, dy, k in [(0, 0, '4'), (1, 0, '3'), (0, 1, '3'), (1, 1, '2'), (2, 1, '1'), (1, 2, '1'), (-1, 1, '2'), (0, -1, '2')]:
            if 0 <= cx + dx < 16 and 0 <= cy + dy < 16: im.putpixel((cx + dx, cy + dy), P[k])
    return im

def armure(g):
    P = palette(g); r = random.Random(g + 'armure')
    def plaque(im, x, y, w, hh, clair=0):
        for j in range(hh):
            for i in range(w):
                bord = i in (0, w - 1) or j in (0, hh - 1)
                k = '1' if bord and (j == hh - 1 or i == w - 1) else '4' if bord and j == 0 else '3' if (j < hh / 2) ^ (r.random() < .15) else '2'
                im.putpixel((x + i, y + j), P[k])
    a = Image.new('RGBA', (64, 32)); b = Image.new('RGBA', (64, 32))
    plaque(a, 8, 0, 8, 8)
    for x in (0, 16, 24): plaque(a, x, 8, 8, 7)
    plaque(a, 8, 8, 8, 3)
    for y in range(11, 15): a.putpixel((8, y), P['2']); a.putpixel((15, y), P['1'])
    for y in range(11, 13): a.putpixel((11, y), P['3']); a.putpixel((12, y), P['2'])
    plaque(a, 20, 16, 8, 4)
    for x, w in ((16, 4), (20, 8), (28, 4), (32, 8)): plaque(a, x, 20, w, 11)
    for x, y, k in ((23, 23, '4'), (24, 23, '4'), (22, 24, '4'), (25, 24, '1'), (23, 24, '3'), (24, 24, '3'), (23, 25, '1'), (24, 25, '1')): a.putpixel((x, y), P[k])
    plaque(a, 44, 16, 4, 4)
    for x in (40, 44, 48, 52): plaque(a, x, 20, 4, 5); plaque(a, x, 28, 4, 3)
    for x in (0, 4, 8, 12): plaque(a, x, 26, 4, 6); plaque(b, x, 20, 4, 9)
    plaque(a, 8, 16, 4, 4); plaque(b, 4, 16, 4, 4)
    for x, w in ((16, 4), (20, 8), (28, 4), (32, 8)): plaque(b, x, 27, w, 5)
    image(a, f'entity/equipment/humanoid/{g}'); image(b, f'entity/equipment/humanoid_leggings/{g}')
    couches = {'humanoid': [{'texture': 'cabane:' + g}], 'humanoid_leggings': [{'texture': 'cabane:' + g}]}
    ecrire(f'assets/cabane/equipment/{g}.json', {'layers': couches})
    if g == 'astrium': ecrire('assets/cabane/equipment/astrium_aile.json', {'layers': {**couches, 'wings': [{'texture': 'minecraft:elytra', 'use_player_texture': True}]}})

def machine(face):
    im = Image.new('RGBA', (16, 16), h('#5a5650'))
    for y in range(16):
        for x in range(16):
            if x in (0, 15) or y in (0, 15): im.putpixel((x, y), h('#2f2c29'))
            elif x == 1 or y == 1: im.putpixel((x, y), h('#7d776e'))
    for x, y, w, hh, c in face:
        for i in range(x, x + w):
            for j in range(y, y + hh): im.putpixel((i, j), h(c))
    return im

NOMS = {'ambrine': "en ambrine", 'givrine': "en givrine", 'braisite': "en braisite", 'astrium': "en astrium"}
PIECES = {  # nom, motif de craft
 'epee': ("Épée", ['X', 'X', '#']), 'pioche': ("Pioche", ['XXX', ' # ', ' # ']), 'hache': ("Hache", ['XX', 'X#', ' #']), 'pelle': ("Pelle", ['X', '#', '#']), 'marteau': ("Marteau", ['XXX', 'X#X', ' # ']),
 'casque': ("Casque", ['XXX', 'X X']), 'plastron': ("Plastron", ['X X', 'XXX', 'XXX']), 'jambieres': ("Jambières", ['XXX', 'X X', 'X X']), 'bottes': ("Bottes", ['X X', 'X X'])}
TAGS = {'epee': 'swords', 'pioche': 'pickaxes', 'marteau': 'pickaxes', 'hache': 'axes', 'pelle': 'shovels', 'casque': 'head_armor', 'plastron': 'chest_armor', 'jambieres': 'leg_armor', 'bottes': 'foot_armor'}
fr, tags, minerais = {}, {}, {}
sans = lambda im: im
for g in G:
    P = palette(g)
    for n, L in T.items():
        im = Image.new('RGBA', (16, 16))
        for y, l in enumerate(L):
            for x, k in enumerate(l):
                if k != '.': im.putpixel((x, y), P[k])
        id = f'{n}_{g}'
        objet(id, im, n in ('epee', 'pioche', 'hache', 'pelle', 'marteau'))
        if n in PIECES:
            fr['item.cabane.' + id] = f'{PIECES[n][0]} {NOMS[g]}'
            m = PIECES[n][1]
            ecrire(f'data/cabane/recipe/{id}.json', {'type': 'minecraft:crafting_shaped', 'category': 'equipment', 'key': {'X': 'cabane:lingot_' + g, **({'#': 'minecraft:stick'} if any('#' in l for l in m) else {})}, 'pattern': m, 'result': {'id': 'cabane:' + id}})
            tags.setdefault(f'minecraft/tags/item/{TAGS[n]}', []).append('cabane:' + id)
    d = "d'ambrine" if g == 'ambrine' else "d'astrium" if g == 'astrium' else 'de ' + g
    fr[f'item.cabane.lingot_{g}'] = 'Lingot ' + d; fr[f'item.cabane.brut_{g}'] = g.capitalize() + (' brut' if g == 'astrium' else ' brute')
    for t, s in (('smelting', 200), ('blasting', 100)):
        ecrire(f'data/cabane/recipe/lingot_{g}_{t}.json', {'type': 'minecraft:' + t, 'cookingtime': s, 'experience': 1.0, 'ingredient': 'cabane:brut_' + g, 'result': {'id': 'cabane:lingot_' + g}})
    tags[f'cabane/tags/item/lingots/{g}'] = ['cabane:lingot_' + g]
    armure(g)
    pour = [(f'minerai_{g}', *R[g])] + ([('minerai_ambrine_profond', (78, 78, 84), 14)] if g == 'ambrine' else [])
    for id, base, var in pour:
        bloc(id, roche(g, base, var, id))
        fr['block.cabane.' + id] = 'Minerai ' + d + (' des profondeurs' if 'profond' in id else '')
        ecrire(f'data/cabane/loot_table/blocks/{id}.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:alternatives', 'children': [
            {'type': 'minecraft:item', 'condition': 'minecraft:tool/can_silk_touch', 'name': 'cabane:' + id},
            {'type': 'minecraft:item', 'modifier': [{'type': 'minecraft:apply_bonus', 'enchantment': 'minecraft:fortune', 'formula': 'minecraft:ore_drops'}, {'type': 'minecraft:explosion_decay'}], 'name': 'cabane:brut_' + g}]}]}]})
        tags.setdefault('minecraft/tags/block/mineable/pickaxe', []).append('cabane:' + id)
        tags.setdefault('c/tags/block/ores', []).append('cabane:' + id)
        tags.setdefault('minecraft/tags/block/needs_' + {'ambrine': 'stone', 'givrine': 'iron'}.get(g, 'diamond') + '_tool', []).append('cabane:' + id)
objet('plastron_aile', Image.open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'plastron-aile.png')).convert('RGBA').resize((16, 16), 0))
fr['item.cabane.plastron_aile'] = 'Plastron ailé'
tags['minecraft/tags/item/chest_armor'].append('cabane:plastron_aile')
# Machines
lisse = machine([])
image(lisse, 'block/machine')
bloc('broyeur', machine([(3, 3, 10, 7, '#1d1a18')] + [(3 + i * 2, 3, 1, 2 + i % 2, '#c9c4b8') for i in range(5)] + [(4 + i * 2, 8 - i % 2, 1, 2 + i % 2, '#c9c4b8') for i in range(5)] + [(3, 12, 3, 2, '#f2b84b'), (8, 12, 5, 1, '#8fc255')]), 'cabane:block/machine')
bloc('forge', machine([(3, 6, 10, 7, '#1d1a18'), (4, 10, 8, 3, '#c22f2f'), (5, 9, 2, 3, '#f2664a'), (9, 8, 2, 4, '#f2a03d'), (5, 11, 6, 2, '#ffe0a3'), (3, 3, 10, 2, '#8a5a33')]), 'cabane:block/machine')
fr.update({'block.cabane.broyeur': 'Broyeur', 'block.cabane.forge': 'Forge', 'creativeTab.cabane': 'La Cabane', 'key.cabane.menu': 'Ouvrir le menu', 'key.category.cabane.cabane': 'Cabane'})
for id, cle, m in (('broyeur', {'I': 'minecraft:iron_ingot', 'P': 'minecraft:piston', 'F': 'minecraft:furnace', 'A': 'cabane:lingot_ambrine'}, ['IPI', 'AFA', 'III']), ('forge', {'I': 'minecraft:iron_ingot', 'E': 'minecraft:anvil', 'F': 'minecraft:blast_furnace', 'A': 'cabane:lingot_ambrine'}, ['AEA', 'IFI', 'III'])):
    ecrire(f'data/cabane/recipe/{id}.json', {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'key': cle, 'pattern': m, 'result': {'id': 'cabane:' + id}})
    ecrire(f'data/cabane/loot_table/blocks/{id}.json', {'type': 'minecraft:block', 'pools': [{'condition': {'type': 'minecraft:survives_explosion'}, 'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': 'cabane:' + id}]}]})
    tags['minecraft/tags/block/mineable/pickaxe'].append('cabane:' + id)
import objets; objets.ajouter(ecrire, fr, tags)
for k, v in tags.items(): ecrire(f'data/{k}.json', {'values': v})
for l in ('fr_fr', 'en_us'): ecrire(f'assets/cabane/lang/{l}.json', fr)
# Placement dans le monde
tag = lambda t: {'predicate_type': 'minecraft:tag_match', 'tag': 'minecraft:' + t}
haut = lambda t, a, b: {'type': 'minecraft:height_range', 'height': {'type': 'minecraft:' + t, 'min_inclusive': a, 'max_inclusive': b}}
y = lambda v: {'absolute': v}
# Un filon « ore » de taille 3 ne pose presque rien : les minerais rares sont semés un par un, comme les débris antiques.
def filon(nom, cibles, taille, cache, count, hauteur, pose=None, epars=False):
    if cibles: ecrire(f'data/cabane/worldgen/feature/{nom}.json', {'type': 'minecraft:scattered_ore' if epars else 'minecraft:ore', 'discard_chance_on_air_exposure': cache, 'size': taille, 'targets': [{'state': 'cabane:' + s, 'target': c} for s, c in cibles]})
    ecrire(f'data/cabane/worldgen/placed_feature/{pose or nom}.json', {'feature': 'cabane:' + nom, 'placement': [{'type': 'minecraft:count', 'count': count}, {'type': 'minecraft:in_square'}, hauteur, {'type': 'minecraft:biome'}]})
filon('ambrine', [('minerai_ambrine', tag('stone_ore_replaceables')), ('minerai_ambrine_profond', tag('deepslate_ore_replaceables'))], 6, 0.0, 7, haut('trapezoid', y(-40), y(80)))
filon('givrine', [('minerai_givrine', tag('deepslate_ore_replaceables'))], 4, 0.3, 3, haut('trapezoid', y(-90), y(0)))
filon('givrine', None, 0, 0, 7, haut('uniform', y(-60), y(0)), 'givrine_gelee')
filon('braisite', [('minerai_braisite', tag('base_stone_nether'))], 3, 0.6, 3, haut('uniform', {'above_bottom': 8}, {'below_top': 8}), epars=True)
filon('astrium', [('minerai_astrium', {'predicate_type': 'minecraft:block_match', 'block': 'minecraft:end_stone'})], 3, 0.6, 4, haut('uniform', y(10), y(65)), epars=True)
print(len(fr), 'noms')
