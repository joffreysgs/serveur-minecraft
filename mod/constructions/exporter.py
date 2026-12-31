"""Écrit pour le mod l'archipel, les Cryptes et les arènes des boss : une ligne de noms de blocs, puis x+128, y+128, z+128, numéro de bloc, un octet chacun.
Un « ! » après le nom : lanterne suspendue. Écrit aussi Places.java : où se tient chacun, calculé sur la construction."""
import gzip, math, os, random, sys
sys.dont_write_bytecode = True
ICI = os.path.dirname(os.path.abspath(__file__)); os.chdir(os.path.join(ICI, 'croquis')); sys.path[:0] = ['.', '..']
from archipel import archipel, ile, cristal, pin, arbre, bruit, Chantier, melange

VRAI = {'ecume': 'water', 'pink_leaves': 'cherry_leaves', 'deep_pink': 'cherry_leaves', 'tall': 'short_grass', 'quartz': 'quartz_block', 'cyan_glass': 'cyan_stained_glass', 'pink_glass': 'pink_stained_glass', 'chiseled': 'chiseled_stone_bricks', 'polished_blackstone': 'polished_blackstone'}

def ecrire(nom, c, coule=False):
    """coule : là où rien n'empêche les liquides de couler, seul le haut d'une chute est posé."""
    for k, b in list(c.items()):
        if callable(b): b = b(*k)
        c[k] = VRAI.get(b, b)
    if coule:
        for x, y, z in [k for k, b in c.items() if b == 'lava' and (k[0], k[1] - 1, k[2]) not in c or b == 'lava' and c.get((k[0], k[1] + 1, k[2])) == 'lava']: c[(x, y, z)] = 'air' if c.get((x, y + 1, z)) in ('lava', 'air') else 'lava'
    for (x, y, z), b in list(c.items()):
        if b not in ('lantern', 'soul_lantern'): continue
        bas, haut = c.get((x, y - 1, z)), c.get((x, y + 1, z))
        if bas and haut or not bas and not haut: c[(x, y, z)] = 'ochre_froglight' if b == 'lantern' else 'verdant_froglight'
        elif haut: c[(x, y, z)] = b + '!'
    noms = sorted(set(c.values())); assert len(noms) < 256
    brut = (','.join(noms) + '\n').encode() + bytes(v for (x, y, z), b in sorted(c.items(), key=lambda k: (k[0][1], k[0])) for v in (x + 128, y + 128, z + 128, noms.index(b)))
    with open(os.path.join(ICI, f'../src/main/resources/data/cabane/{nom}.gz'), 'wb') as f: f.write(gzip.compress(brut, 9, mtime=0))
    print(nom, len(c), 'blocs', *[(min(k[i] for k in c), max(k[i] for k in c)) for i in range(3)])

MOU = {'air', 'short_grass', 'poppy', 'dandelion', 'allium', 'cornflower', 'light_blue_stained_glass', 'orange_stained_glass', 'lime_stained_glass', 'purple_stained_glass'}
def libre(c, x, y, z, r=6, ciel=False):
    """La place libre la plus proche où tenir debout : un sol plein, trois blocs de vide, et le ciel au-dessus si on le demande."""
    for a, b, d in sorted(((a, b, d) for a in range(-r, r + 1) for b in range(-3, 4) for d in range(-r, r + 1)), key=lambda q: q[0] ** 2 + 2 * q[1] ** 2 + q[2] ** 2):
        X, Y, Z = x + a, y + b, z + d
        if c.get((X, Y - 1, Z), 'air') not in MOU | {'water', 'lava', 'magma_block'} and all(c.get((X, Y + h, Z), 'air') in MOU for h in range(24 if ciel else 3)): return X, Y, Z
    raise SystemExit(f'pas de place en {x} {y} {z}')

# --- l'archipel
i = archipel()
for k, b in list(i.items()):
    if b == 'lava': i[k] = 'shroomlight'
# La forge et le broyeur du forgeron, au marché.
MX, MY, MZ = -14, -4, 82
for x, b in ((MX + 9, 'cabane:forge'), (MX + 11, 'cabane:broyeur')): i[(x, MY + 1, MZ + 12)] = b; i[(x, MY, MZ + 12)] = 'polished_andesite'; [i.pop((x, MY + h, MZ + 12), None) for h in (2, 3)]
ecrire('archipel', i)
P = {}
P['ARRIVEE'] = (*libre(i, 0, 1, 24), 180)
PNJ = [('marchande', 'Rosalie', 'boutique', MX + 2, MY + 1, MZ - 3, 180), ('forgeron', 'Bertil', 'quetes', MX + 10, MY + 1, MZ + 10, 180), ('capitaine', 'Capitaine Aldric', 'duels', -62 + 12, 15, -62 + 1, -90), ('mage', 'Ozwin', 'cryptes', 22 + 4, 5, -84 + 11, 0), ('mage', 'Le Passeur', 'lieux', -86 + 5, 4, 20 - 2, -90)]
COINS = [('Partir en survie', 'aventure', -95, 9, 13, 3), ('Les boss', 'boss', -97, 9, 22, 3), ('Les Cryptes', 'cryptes', -90, 9, 7, 3), ('Lieux publics', 'lieux', -92, 9, 30, 3), ('Entrée des Cryptes', 'cryptes', 22, 6, -78, 3), ("L'arène du boss", 'boss', 80, 0, -22, 4), ('Duels', 'duels', 64, -7, 56, 5)]
LIEUX = [('marche', MX + 6, MY + 1, MZ + 1, 200), ('chateau', -62 + 19, 15, -62 + 10, 90), ('cryptes', 22 - 1, 5, -84 + 14, 180), ('boss', 80 - 3, -2, -24 + 13, 180), ('arene', 64 - 12, -8, 56 - 12, 0), ('portails', -86 + 8, 4, 20, 90)]
L = [f'\tstatic final Place ARRIVEE = new Place("", "", {P["ARRIVEE"][0]}, {P["ARRIVEE"][1]}, {P["ARRIVEE"][2]}, {P["ARRIVEE"][3]});']
L.append('\t/** Personnage, nom, page ouverte : « genre/nom ». */\n\tstatic final Place[] PNJ = {' + ', '.join('new Place("%s/%s", "%s", %d, %d, %d, %d)' % (g, n, p, *libre(i, x, y, z), a) for g, n, p, x, y, z, a in PNJ) + '};')
L.append('\t/** Endroits où entrer ouvre une page ; le dernier nombre est le rayon. */\n\tstatic final Place[] COINS = {' + ', '.join('new Place("%s", "%s", %d, %d, %d, %d)' % q for q in COINS) + '};')
L.append('\tstatic final Place[] LIEUX = {' + ', '.join('new Place("%s", "", %d, %d, %d, %d)' % (n, *libre(i, x, y, z, ciel=True), a) for n, x, y, z, a in LIEUX) + '};')

# --- les Cryptes
from cryptes import cryptes
c = cryptes()
c.boite(39, -7, -45, 46, -7, -38, 'stone_bricks'); c.boite(41, -10, -43, 43, -8, -40, 'deepslate_bricks')  # du pont à la sortie
# Le nid n'avait que trois lanternes : des champignons lumineux au sol, espacés.
for x in range(-11, 12, 4):
    for z in range(-47, -25, 4):
        if c.get((x, -7, z)) in ('moss_block', 'mossy_cobblestone', 'deepslate') and (x, -6, z) not in c: c.b(x, -7, z, 'shroomlight' if (x + z) % 3 else 'verdant_froglight')
ecrire('crypte', c, True)
# Depuis l'entrée on doit atteindre les cinq salles à pied, et aucun trou ne doit donner sur le vide.
def marche(depart):
    vus, file = set(), [depart]
    while file:
        x, y, z = q = file.pop()
        if q in vus: continue
        vus.add(q)
        # d'un pas, ou d'un saut par-dessus les trous du pont
        for a, b in [(a, b) for a in range(-3, 4) for b in range(-3, 4) if 0 < abs(a) + abs(b) < 4]:
            for h in (1, 0, -1, -2, -3) if abs(a) + abs(b) == 1 else (0,):
                n = (x + a, y + h, z + b)
                if c.get((n[0], n[1] - 1, n[2]), 'air') not in MOU | {'lava', 'water'} and all(c.get((n[0], n[1] + k, n[2]), 'air') in MOU for k in range(2)): file.append(n); break
    return vus
V_ = marche(libre(c, 0, 1, 12))
for q in ((0, -6, -26), (22, -6, -36), (42, -12, -62), (14, -18, -74), (-6, -18, -74)): assert libre(c, *q) in V_, ('salle inaccessible', q)
bord = [(min(k[i] for k in c), max(k[i] for k in c)) for i in range(3)]
assert all(b[0][0] < q[0] < b[0][1] and b[2][0] < q[2] < b[2][1] and q[1] > b[1][0] for b in [bord] for q in V_), 'les Cryptes ont un trou'
def sol(x, y, z): return '{%d, %d, %d}' % libre(c, x, y, z)
L.append('\t/** Cryptes : retour dans chaque salle, nids à casser, points d\'apparition par salle. */\n\tstatic final int[][] RETOURS = {' + ', '.join(sol(*q) for q in ((0, 1, 12), (0, -6, -26), (22, -6, -36), (42, -12, -62), (14, -18, -74))) + '};')
L.append('\tstatic final int[][] NIDS = {' + ', '.join(sol(*q) for q in ((-6, -6, -40), (6, -6, -42), (7, -6, -32))) + '};')
L.append('\tstatic final int[][][] APPARITIONS = {' + ', '.join('{' + ', '.join(sol(*q) for q in s) + '}' for s in (((-3, 1, 0), (3, 1, 0), (0, 1, -4), (-3, 1, -9), (3, 1, -9)), ((-4, -6, -38), (4, -6, -40), (0, -6, -44)), ((24, -6, -36), (33, -6, -36), (42, -6, -36)), ((42, -12, -76), (37, -12, -73), (47, -12, -73)), ((-6, -18, -74), (1, -18, -70), (1, -18, -78), (-3, -18, -69), (-3, -18, -79)))) + '};')
with open(os.path.join(ICI, '../src/main/java/fr/cabane/Places.java'), 'w') as f: f.write('package fr.cabane;\n\n/** Écrit par constructions/exporter.py : ne pas modifier à la main. */\nfinal class Places {\n\trecord Place(String nom, String page, int x, int y, int z, int a) {}\n\n' + '\n'.join(L) + '\n}\n')

# --- les arènes des boss : une île dans le vide, entourée de quoi ne pas en tomber
r = random.Random(8)
def arene(nom, herbe, sol_, decor):
    c = Chantier(); ile(c, 0, 0, 0, 28, 20, 3, relief=0, herbe=herbe)
    for x in range(-27, 28):
        for z in range(-27, 28):
            if math.hypot(x, z) < 27.5: c.b(x, 0, z, sol_(x, z))
    decor(c)
    for h in range(1, 21): c.disque(0, h, 0, 28.2, lambda x, y, z, c=c: c.get((x, y, z), 'barrier'), 27.2)
    c.disque(0, 21, 0, 28.2, 'barrier'); ecrire(nom, c, True)
def tour_(n, r1, r2=None): return [(round((r1 + (r.random() * ((r2 or r1) - r1))) * math.cos(a * math.tau / n + .1)), round((r1 + (r.random() * ((r2 or r1) - r1))) * math.sin(a * math.tau / n + .1))) for a in range(n)]
def foret(c):
    for x, z in tour_(22, 24.5, 26): pin(c, x, 1, z, r.randint(9, 14))
    for a, (x, z) in enumerate(tour_(6, 19)): c.boite(x, 1, z, x + a % 2, 1 + a % 3, z + (a + 1) % 2, 'mossy_cobblestone'); c.b(x, 2 + a % 3, z, 'lantern')
    for x, z in tour_(40, 3, 21): c.setdefault((x, 1, z), r.choice(['short_grass', 'fern', 'red_mushroom', 'brown_mushroom']))
def glace(c):
    for a, (x, z) in enumerate(tour_(26, 22, 25)): cristal(c, x, 1, z, r.randint(6, 15), -x * .006, -z * .006, 'blue_ice' if a % 3 == 0 else 'packed_ice')
    for x, z in tour_(6, 19): c.boite(x, 1, z, x, 5, z, 'packed_ice'); c.b(x, 6, z, 'sea_lantern')
def volcan(c):
    for x in range(-27, 28):
        for z in range(-27, 28):
            if 20.5 < math.hypot(x, z) < 23.5: c.b(x, 0, z, 'lava'); c.b(x, -1, z, 'blackstone')
    for a, (x, z) in enumerate(tour_(18, 25)): c.boite(x, 1, z, x, r.randint(4, 11), z, 'basalt' if a % 2 else 'blackstone')
    for a in range(9):   # côtes de géant qui se referment au-dessus de l'arène
        q = a * math.tau / 9
        for t in range(24): R = 24.5 - 9 * (t / 23) ** 2.2; c.b(round(R * math.cos(q)), 1 + round(t * .72), round(R * math.sin(q)), 'bone_block')
    for x, z in tour_(5, 18): c.boite(x, 1, z, x, 3, z, 'polished_blackstone_bricks'); c.b(x, 4, z, 'shroomlight')
arene('arene_bete', 'grass_block', lambda x, z: 'moss_block' if bruit(x, z, 1) > .5 else 'podzol' if bruit(x, z, 4) > .6 else 'coarse_dirt' if bruit(x * 2, z * 2, 2) > 1 else 'grass_block', foret)
arene('arene_reine', 'snow_block', lambda x, z: 'blue_ice' if abs(math.hypot(x, z) - 9) < .7 or abs(bruit(x, z, 2)) < .08 else 'packed_ice' if bruit(x, z, 5) > .3 else 'snow_block', glace)
arene('arene_os', 'blackstone', lambda x, z: 'magma_block' if abs(bruit(x, z, 3)) < .07 else 'basalt' if bruit(x, z, 6) > .5 else 'blackstone', volcan)
