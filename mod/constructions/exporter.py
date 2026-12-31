"""Écrit l'île et les Cryptes pour le mod : une ligne de noms de blocs, puis x+64, y+64, z+64, numéro de bloc, un octet chacun."""
import gzip, os, sys
sys.dont_write_bytecode = True
from spawn import spawn
from donjon import donjon

def ecrire(nom, c):
    noms = sorted(set(c.values()))
    brut = (','.join(noms) + '\n').encode() + bytes(v for (x, y, z), b in sorted(c.items(), key=lambda k: (k[0][1], k[0])) for v in (x + 64, y + 64, z + 64, noms.index(b)))
    with open(os.path.join(os.path.dirname(os.path.abspath(__file__)), f'../src/main/resources/data/cabane/{nom}.gz'), 'wb') as f: f.write(gzip.compress(brut, 9, mtime=0))
    print(nom, len(c), 'blocs', *[(min(k[i] for k in c), max(k[i] for k in c)) for i in range(3)])

ile = spawn()
# Ce qui rend bien sur un croquis mais pas en jeu : verre aux fenêtres, pas de lave qui coule, une porte pour entrer dans la cabane.
for (x, y, z), b in list(ile.items()):
    if b == 'lava': ile[(x, y, z)] = 'shroomlight'
    if b == 'lantern' and 3 <= y <= 4 and -8 <= x <= 8 and -31 <= z <= -20: ile[(x, y, z)] = 'glass'
    if b == 'dark_oak_planks' and z == -21 and x == 0 and y < 4: del ile[(x, y, z)]
for x in (-3, 3): ile[(x, 6, -25)] = 'glowstone'
ecrire('ile', ile)

crypte = donjon()
crypte.boite(-1, 1, 8, 1, 4, 8, 'deepslate_bricks')  # l'entrée ne donne sur rien : on arrive par téléportation
# Une lanterne posée dans le vide ou accrochée à rien tomberait : lampes pleines à la place.
for k, b in list(crypte.items()):
    if b == 'lantern': crypte[k] = 'glowstone'
for x, z in ((13 + 2, 7), (27, -7)): crypte[(x, 7, z)] = 'glowstone'
for x, z in ((36, -15), (48, -27)): crypte[(x, 7, z)] = 'sea_lantern'
# Les couloirs du croquis n'avaient ni murs ni plafond.
for x1, z1, x2, z2 in ((8, -1, 13, 1), (20, -13, 22, -8), (29, -22, 34, -20), (41, -36, 43, -29)):
    dedans = {(x, y, z) for x in range(x1, x2 + 1) for y in range(1, 5) for z in range(z1, z2 + 1)}
    for x in range(x1 - 1, x2 + 2):
        for y in range(-1, 6):
            for z in range(z1 - 1, z2 + 2):
                long = x1 <= x <= x2 if x2 - x1 > z2 - z1 else z1 <= z <= z2
                if long and (x, y, z) not in dedans and (x, y, z) not in crypte: crypte[(x, y, z)] = 'deepslate_bricks'
for x in (39, 51):
    for z in (-42, -54): crypte[(x, 0, z)] = 'shroomlight'
crypte.vider(39, 1, -59, 40, 1, -59); crypte.vider(50, 1, -59, 51, 1, -59)  # le butin est donné directement
ecrire('crypte', crypte)
