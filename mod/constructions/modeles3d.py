"""Exporte les modèles des croquis vers le jeu : objets tenus en 3D, icônes, blocs, créatures et armures."""
import json, math, os, sys
sys.dont_write_bytecode = True
ICI = os.path.dirname(os.path.abspath(__file__)); DEST = os.path.join(ICI, '../src/main/resources')
os.chdir(os.path.join(ICI, 'croquis')); sys.path.insert(0, '.'); os.makedirs('out', exist_ok=True)
import numpy as np
from PIL import Image
import modeles
from modeles import Modele, rot, rendre

# --- on note chaque boîte telle qu'elle est posée, en plus du dessin
_b = Modele.b
def b(s, x, y, z, w, h, d, m, r=(0, 0, 0), px=1.0, pivot=None, face=None):
    R, T = s.pile[-1]; piv = np.array(pivot if pivot is not None else (x + w / 2, y + h / 2, z + d / 2), float); Q = rot(*r); c = np.array((x + w / 2, y + h / 2, z + d / 2), float)
    k = np.linalg.norm(R[:, 0])
    if min(w, h, d) > 0: s.__dict__.setdefault('boites', []).append((R @ (Q @ (c - piv) + piv) + T, np.array((w, h, d), float) * k, R @ Q / k, m, s.pile[1] if len(s.pile) > 1 else None))
    _b(s, x, y, z, w, h, d, m, r, px, pivot, face)
Modele.b = b
import materiaux
from materiaux import *
import persos, armes, outils, coffres

def euler(R):
    """R = Rz Ry Rx, comme le jeu."""
    y = -math.asin(max(-1, min(1, R[2, 0])))
    if abs(R[2, 0]) > .99999: return math.degrees(math.atan2(-R[1, 2] * (1 if R[2, 0] < 0 else 1), R[1, 1])), math.degrees(y), 0.
    return math.degrees(math.atan2(R[2, 1], R[2, 2])), math.degrees(y), math.degrees(math.atan2(R[1, 0], R[0, 0]))
for a in ((10, 20, 30), (-70, 40, 120), (0, 90, 0), (30, -90, 0), (180, 0, 45)): assert np.allclose(rot(*euler(rot(*a))), rot(*a), atol=1e-4), a

def deplie(boites, densite=1.):
    """Range le dépliage de chaque boîte dans une texture et la peint. Rend les coins, la texture et sa partie lumineuse."""
    T = [(max(1, math.ceil(2 * (s[0] + s[2]) * densite)) + 1, max(1, math.ceil((s[1] + s[2]) * densite)) + 1) for _, s, *_ in boites]
    for W, H in ((64, 64), (128, 64), (128, 128), (256, 128), (256, 256), (512, 256), (512, 512), (1024, 512), (1024, 1024)):
        x = y = h = 0; P = {}
        for i in sorted(range(len(T)), key=lambda i: -T[i][1]):
            w_, h_ = T[i]
            if x + w_ > W: x, y, h = 0, y + h, 0
            if y + h_ > H or w_ > W: break
            P[i] = (x, y); x += w_; h = max(h, h_)
        if len(P) == len(T): break
    else: raise SystemExit('texture trop petite')
    im = np.zeros((H, W, 4), np.uint8); lu = np.zeros((H, W, 4), np.uint8); al = np.random.RandomState(4)
    for i, (c, (w, h, d), R, m, *_) in enumerate(boites):
        u, v = P[i]; w_, h_ = T[i]; q = al.randint(0, len(m.c), (h_, w_))
        # des taches de deux pixels, comme dans le jeu, plutôt qu'un bruit fin
        q = np.where(al.rand(h_, w_) < .5, np.repeat(np.repeat(q[::2, ::2], 2, 0), 2, 1)[:h_, :w_], q)
        f = 1 + (al.rand(h_, w_) - .5) * 2 * m.n * .8
        W_, H_, D_ = (v_ * densite for v_ in (w, h, d)); X, Y = np.meshgrid(np.arange(w_), np.arange(h_))
        for x0, y0, fw, fh in ((D_, 0, W_, D_), (D_ + W_, 0, W_, D_), (0, D_, D_, H_), (D_, D_, W_, H_), (D_ + W_, D_, D_, H_), (2 * D_ + W_, D_, W_, H_)):
            if fw < 2.5 or fh < 2.5: continue
            x0, y0, x1, y1 = round(x0), round(y0), round(x0 + fw), round(y0 + fh); k = (X >= x0) & (X < x1) & (Y >= y0) & (Y < y1)
            f = np.where(k & ((Y == y0) | (X == x1 - 1)), f * (1 + m.b * .8), f); f = np.where(k & ((Y == y1 - 1) | (X == x0)), f * (1 - m.b * 1.2), f)
        p = np.clip(np.array(m.c)[q] * f[..., None], 0, 255); im[v:v + h_, u:u + w_] = np.dstack([p, np.full((h_, w_), 255)]).astype(np.uint8)
        if m.l: lu[v:v + h_, u:u + w_] = im[v:v + h_, u:u + w_]
    return P, im, lu, W, H

def ecrire(chemin, o):
    p = os.path.join(DEST, chemin); os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, 'w') as f: json.dump(o, f, ensure_ascii=False, separators=(',', ':'))
def image(a, chemin):
    p = os.path.join(DEST, 'assets/cabane/textures', chemin + '.png'); os.makedirs(os.path.dirname(p), exist_ok=True); (a if isinstance(a, Image.Image) else Image.fromarray(a, 'RGBA')).save(p, optimize=True)
def faire(*fns):
    m = Modele()
    for f in fns: f(m)
    return m
r3 = lambda v: [round(float(q), 3) + 0. for q in v]

def cuboides(boites, k, o, tex, chemin, roche=None, **reste):
    """roche : côté et dessus d'un vrai bloc du jeu sous les boîtes, qui portent alors le nom de leur face. Écrit un modèle de bloc ou d'objet : k unités de jeu par unité de croquis, o l'endroit du modèle où tombe l'origine du croquis."""
    P, im, lu, W, H = deplie(boites); image(im, tex); E = []
    for i, (c, s, R, m, _) in enumerate(boites):
        u, v = P[i]; w, h, d = s; c = np.array(o) + c * k; a, z = c - s * k / 2, c + s * k / 2
        assert a.min() >= -16 and z.max() <= 32, (chemin, a, z)
        face = {'cullface': boites[i][4]} if roche else {}
        uv = lambda x, y, l, t: {'uv': r3(((u + x) * 16 / W, (v + y) * 16 / H, (u + x + l) * 16 / W, (v + y + t) * 16 / H)), 'texture': '#0', **face}
        e = {'from': r3(a), 'to': r3(z), 'faces': {'up': uv(d, 0, w, d), 'down': uv(d + w, 0, w, d), 'west': uv(0, d, d, h), 'south': uv(d, d, w, h), 'east': uv(d + w, d, d, h), 'north': uv(2 * d + w, d, w, h)}}
        x, y, q = euler(R)
        if max(abs(x), abs(y), abs(q)) > .05: e['rotation'] = {'origin': r3(c), 'x': round(x, 3), 'y': round(y, 3), 'z': round(q, 3)}
        if m.l: e['light_emission'] = 13; e['shade'] = False
        elif roche: e['light_emission'] = 4   # enfouies dans un bloc plein, elles ne reçoivent aucune lumière
        E.append(e)
    T = {'0': 'cabane:' + tex, 'particle': 'cabane:' + tex}
    if roche:
        T |= {'cote': 'minecraft:block/' + roche[0], 'haut': 'minecraft:block/' + roche[-1], 'particle': 'minecraft:block/' + roche[0]}
        E.insert(0, {'from': [0, 0, 0], 'to': [16, 16, 16], 'faces': {f: {'texture': '#haut' if f in ('up', 'down') else '#cote', 'cullface': f} for f in ('up', 'down', 'north', 'south', 'east', 'west')}})
    ecrire(f'assets/cabane/models/{chemin}.json', {'textures': T, 'elements': E, **reste})

def icone32(id, nom):
    image(nom if isinstance(nom, Image.Image) else Image.open(f'../croquis/icones/{nom}.png').convert('RGBA'), 'item/' + id)
    ecrire(f'assets/cabane/models/item/{id}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'cabane:item/' + id}})

def objet(id, nom):
    icone32(id, nom); ecrire(f'assets/cabane/items/{id}.json', {'model': {'type': 'minecraft:model', 'model': 'cabane:item/' + id}})

def tenu(id, nom, fn, prise, taille, devant=False, haut=0):
    """Un objet long : plat dans l'inventaire, en volume dans la main. prise : hauteur de la main ; taille : échelle à la première personne ; devant : le tranchant regarde vers l'avant."""
    icone32(id, nom); B = faire(fn).boites
    coins = np.array([c + e * (R @ (s / 2)) for c, s, R, *_ in B for e in (-1, 1)]); y0, y1 = coins[:, 1].min(), coins[:, 1].max(); k = min(1, 40 / (y1 - y0)); o = np.array((8, 8 - k * (y0 + y1) / 2, 8))
    main = o + np.array((0, prise * k, 0)) - 8; D = {}
    for vue, t, angle, but in (('firstperson', taille * .85, 70, (-.4, -1.6 + haut, -2.2)), ('thirdperson', taille * 1.7, 100, (0, -2.5, 1.65))):
        z = angle - 90; r = (0, 90, -z) if devant else (0, -90, z); e = t / k; M = rot(0, r[1], 0) @ rot(0, 0, r[2]); p = np.array(but) - M @ (main * e)
        for cote in ('righthand', 'lefthand'): D[f'{vue}_{cote}'] = {'rotation': list(r), 'translation': r3(p), 'scale': r3((e, e, e))}
    cuboides(B, k, o, f'item/{id}_3d', f'item/{id}_3d', display=D)
    ecrire(f'assets/cabane/items/{id}.json', {'model': {'type': 'minecraft:select', 'property': 'minecraft:display_context', 'fallback': {'type': 'minecraft:model', 'model': 'cabane:item/' + id},
        'cases': [{'when': ['firstperson_righthand', 'firstperson_lefthand', 'thirdperson_righthand', 'thirdperson_lefthand'], 'model': {'type': 'minecraft:model', 'model': f'cabane:item/{id}_3d'}}]}})
    return len(B)

def bloc3d(id, fn, k, icone=None):
    cuboides(faire(fn).boites, k, (8, 0, 8), 'block/' + id, 'block/' + id, ambientocclusion=False)
    ecrire(f'assets/cabane/blockstates/{id}.json', {'variants': {'': {'model': 'cabane:block/' + id}}}); objet(id, icone or id)

def machine(id, fn, k):
    """Une machine dont la façade regarde le joueur qui la pose."""
    bloc3d(id, fn, k, outils.icone32(fn)); ecrire(f'assets/cabane/blockstates/{id}.json', {'variants': {f'facing={f}': {'model': 'cabane:block/' + id, **({'y': y} if y else {})} for f, y in (('south', 0), ('west', 90), ('north', 180), ('east', 270))}})

def coffre(metal):
    """Un coffre à runes : le même dessin à quatre angles du couvercle, et chaque rune allumée dans un morceau à part."""
    fn, n, z, y = coffres.COFFRES[metal]; id = 'coffre_' + metal; pose = dict(k=.86, o=(8, .5, 8)); E = []; vues = set()
    for i, angle in enumerate((0, 25, 50, 74)):
        cuboides(faire(fn(angle, (0,) * n)).boites, tex='block/' + id, chemin=f'block/{id}_{i}', ambientocclusion=False, **pose); vues.add(open(os.path.join(DEST, f'assets/cabane/textures/block/{id}.png'), 'rb').read())
        for r in range(n):
            m = Modele()
            with coffres.couvercle(m, angle): coffres.allumee(m, n, r, z, y)
            cuboides(m.boites, tex='block/rune_allumee', chemin=f'block/{id}_{i}_{r}', ambientocclusion=False, **pose)
        for f, t in (('south', 0), ('west', 90), ('north', 180), ('east', 270)):
            for r in (None, *range(n)):
                E.append({'when': {'facing': f, 'couvercle': str(i), **({} if r is None else {f'rune{r}': 'true'})}, 'apply': {'model': f'cabane:block/{id}_{i}' + ('' if r is None else f'_{r}'), **({'y': t} if t else {})}})
    assert len(vues) == 1, 'les quatre positions partagent la même texture'
    ecrire(f'assets/cabane/blockstates/{id}.json', {'multipart': E}); objet(id, outils.icone32(fn()))

def minerai(id, gangue, *roche):
    B = []
    for face, r in (('south', (0, 0, 0)), ('east', (0, 90, 0)), ('north', (0, 180, 0)), ('west', (0, 270, 0)), ('up', (-90, 0, 0)), ('down', (90, 0, 0))):
        m = Modele()
        with m.os((0, 8, 0), r), m.os((0, 0, 8)): gangue(m)
        B += [(*b_[:4], face) for b_ in m.boites]
    cuboides(B, 1, (8, 0, 8), 'block/' + id, 'block/' + id, roche, parent='minecraft:block/block')
    ecrire(f'assets/cabane/blockstates/{id}.json', {'variants': {'': {'model': 'cabane:block/' + id}}}); ecrire(f'assets/cabane/items/{id}.json', {'model': {'type': 'minecraft:model', 'model': 'cabane:block/' + id}})

JD, JG, BD, BG, T_E, CO = 'jambe_d', 'jambe_g', 'bras_d', 'bras_g', 'tete', 'corps'
# Le membre de chaque groupe d'os du croquis, dans l'ordre où il est dessiné ; ce qui manque ne bouge pas.
MEMBRES = {'seigneur': (JD, JG, CO, CO, BD, BG, T_E), 'gardien': (JD, JG, CO, BD, BG), 'reine': (CO,) * 16 + (BD, BG, T_E), 'bete': (JD, 'patte_d', JG, 'patte_g') + (CO,) * 8 + (T_E,), 'garde': (JD, JG, T_E, BG, BD),
    'araignee': (CO,) * 6 + (JD, JG) * 4, 'spectre': (T_E, BD, BG), 'marchande': (JD, JG, T_E, T_E), 'forgeron': (JD, JG, T_E, T_E), 'mage': (JD, JG, T_E, T_E), 'capitaine': (JD, JG, T_E, T_E), 'roi_os': (JD, JG, T_E, BG, BD)}

def roi_os():
    """Le garde des Cryptes en plus grand : basalte et lave, couronne d'os, hache de magma."""
    m = persos.garde(); change = {persos.id_(persos.FER): BR, persos.id_(persos.FERC): BRC, persos.id_(persos.CAPE): LAV}
    G = [];  [G.append(x[4]) for x in m.boites if x[4] and not any(x[4] is g for g in G)]
    bras_ = [x for x in m.boites if x[4] is G[3]]; jete = {persos.id_(x) for x in bras_[2:]}
    m.boites = [(c, s_, R, change.get(persos.id_(t), t), g) for x in m.boites if persos.id_(x) not in jete for c, s_, R, t, g in [x]]
    base = m.pile[0]
    m.pile = [base, G[2]]; [pic(m, 4.4 * math.sin(a * math.tau / 7), 8, 4.4 * math.cos(a * math.tau / 7), 2, 6 + a % 2 * 3, persos.OSF, n=3) for a in range(7)]; m.b(-4.9, 7, -4.9, 9.8, 1.8, 9.8, LAV)
    m.pile = [base, G[3]]
    with m.os((0, -9.5, 0), (112, 0, 0)): scale(m, .8, (0, 6, 0), armes.hache_braise)
    m.pile = [base]
    for s_ in (-1, 1): m.b(s_ * 6 - 3, 20.5, -3.2, 6, 4.4, 6.4, BR); [pic(m, s_ * 6.5, 24.5, z, 2, 5, LAV, (z * 5, 0, -s_ * 24), 3) for z in (-2, 2)]
    return m
persos.id_ = id; persos.roi_os = roi_os

def creature(nom, fn):
    B = fn().boites; P, im, lu, W, H = deplie(B); image(im, 'entity/' + nom)
    if lu.any(): image(lu, f'entity/{nom}_lueur')
    G = {0: {'nom': CO, 'p': [0, 24, 0], 'b': []}}; N = iter(MEMBRES[nom]); M = np.diag((1., -1, -1))
    for i, (c, s, R, m, g) in enumerate(B):
        cle = id(g[1]) if g else 0
        if cle not in G: G[cle] = {'nom': next(N, CO), 'p': r3(M @ g[1] + (0, 24, 0)), 'b': []}
        p = np.array(G[cle]['p']); G[cle]['b'].append(r3((*(M @ c + (0, 24, 0) - p), *s, *(math.radians(q) for q in euler(M @ R @ M)), *P[i])))
    # deux groupes d'un même membre (cape, cornes...) gardent chacun leur attache
    ecrire(f'assets/cabane/creatures/{nom}.json', {'l': W, 'h': H, 'lueur': bool(lu.any()), 'groupes': list(G.values())}); return len(B), [(g['nom'], len(g['b'])) for g in G.values()]

PIVOTS = {'tete': (0, 24, 0), 'corps': (0, 24, 0), 'bras_d': (-5, 22, 0), 'bras_g': (5, 22, 0), 'jambe_d': (-1.9, 12, 0), 'jambe_g': (1.9, 12, 0)}
ECART = {'jambe_d': -2.7, 'jambe_g': 2.7}
def armure(metal, fn, tissu, fort, lueur_):
    """Une armure portée : chaque boîte va à une pièce et suit un membre du joueur. Le mannequin du croquis est retiré."""
    base = len(armes.porteur().boites); P = {q: [] for q in ('casque', 'plastron', 'jambieres', 'bottes')}; M = np.diag((1., -1, -1)); I = np.eye(3)
    for c, s, R, m, g in fn().boites[base:]:
        x, y, z = c; cote = 'd' if x < 0 else 'g'
        if g and abs(g[1][0]) < .1 and g[1][1] == 24: piece, membre = 'casque', 'tete'
        elif g and abs(g[1][0]) == 6:   # le bras du croquis est tourné : on le remet droit
            q = np.sign(g[1][0]); piece, membre = 'plastron', 'bras_d' if q < 0 else 'bras_g'; c = g[0].T @ (c - g[1]) + (q * 6, 22, 0); R = g[0].T @ R
            if min(s) >= 3.8 and max(s) > 11: s = s + 1.05   # la manche couvre celle de la tenue du joueur
        elif z < -3.2 or g: piece, membre = 'plastron', 'corps'
        elif y < 6.6: piece, membre = 'bottes', 'jambe_' + cote
        elif y < 12.6: piece, membre = 'jambieres', 'corps' if abs(x) < .9 else 'jambe_' + cote
        elif abs(x) > 5.3 and y > 18: piece, membre = 'plastron', 'bras_' + cote
        else: piece, membre = 'plastron', 'corps'
        if piece == 'jambieres' and abs(x) >= .9 and s[0] > 4.5: s = s + .7   # les plaques des cuisses ressortent du tissu
        P[piece].append((c, s, R, m, None, membre))
    for q in (-1, 1): P['jambieres'].append((np.array((q * 2, 8.4, 0)), np.array((5., 7.4, 5.)), I, tissu, None, 'jambe_d' if q < 0 else 'jambe_g'))
    P['jambieres'].append((np.array((0, 13., 0)), np.array((9., 3.2, 5.)), I, tissu, None, 'corps'))
    # les icônes montrent les mêmes pièces ; seul le plastron ailé garde ses ailes
    for piece, l in P.items():
        aile = [b_ for b_ in l if b_[0][2] < -3.6]
        for id, garde_ in ((f'{piece}_{metal}', [b_ for b_ in l if not any(b_ is a for a in aile)] if piece == 'plastron' else l), *([('plastron_aile', l)] if piece == 'plastron' and metal == 'astrium' else [])):
            m = Modele()
            for c, s, R, t, _, membre in garde_:
                if piece in ('jambieres', 'bottes'):   # jambes écartées, sans le pan du milieu, pour qu'on lise la pièce
                    if s[1] > 12 or membre == 'corps' and t is not tissu: continue
                    c = c + np.array((ECART.get(membre, 0), 0, 0)); s = s + np.array((5, 0, 0)) if membre == 'corps' else s
                if piece == 'bottes': c, s = c * (1, 1.6, 1), s * (1, 1.6, 1)
                m.pile.append((R, c)); m.b(*(-s / 2), *s, t); m.pile.pop()
            if piece == 'bottes':
                for q in (-1, 1): x = q * 4.8 - 2.6; m.b(x, 0, 2.6, 5.2, 3.6, 3.4, fort); m.b(x - .3, 8.6, -3.3, 5.8, 1.8, 6.8, fort); m.b(x + 1.5, 4.6, 3, 2.2, 2.2, .9, lueur_, (0, 0, 45))
            if piece == 'jambieres': m.b(-7.3, 13.4, -2.9, 14.6, 2, 5.8, fort); m.b(-1.4, 13, 2.6, 2.8, 2.8, .9, lueur_, (0, 0, 45))
            objet(id, outils.icone32(m, ay=-24, ax=14))
    toutes = [b_ for l in P.values() for b_ in l]; coins, im, lu, W, H = deplie(toutes); image(im, 'entity/armure_' + metal); i = 0
    if lu.any(): image(lu, f'entity/armure_{metal}_lueur')
    J = {'l': W, 'h': H, 'lueur': bool(lu.any())}
    for piece, l in P.items():
        J[piece] = {}
        for c, s, R, m, _, membre in l: J[piece].setdefault(membre, []).append(r3((*(M @ (c - PIVOTS[membre])), *s, *(math.radians(q) for q in euler(M @ R @ M)), *coins[i]))); i += 1
    ecrire(f'assets/cabane/armures/{metal}.json', J); return {k: sum(map(len, v.values())) for k, v in J.items() if isinstance(v, dict)}

if __name__ == '__main__':
    os.makedirs('icones', exist_ok=True)
    if '--icones' in sys.argv:   # à refaire seulement quand un dessin change
        for n, fn in OBJETS.items(): icone(n, fn)
        for n, fn in LONGS.items(): icone(n, fn, tourne=-38, ay=-20, ax=8)
        for n, fn in (('souche', souche), ('pousse', pousse), ('attrape', attrape), ('foreuse', foreuse)): icone(n, fn)
        for n in (*OBJETS, *LONGS, 'souche', 'pousse', 'attrape', 'foreuse'):
            q = Image.open(f'out/i-{n}.webp').convert('RGBA').resize((32, 32), Image.LANCZOS); q.putalpha(q.split()[3].point(lambda v: 255 if v > 110 else 0)); q.save(f'icones/{n}.png')
    for i_, n in (('seve', 'seve'), ('os_calcine', 'os'), ('poussiere_etoile', 'poussiere'), ('cristal_araignee', 'cristal'), ('flamme_spectre', 'flamme'), ('plaque_garde', 'plaque'), ('eclat_gele', 'eclat'), ('coeur_bete', 'coeurbete'),
                  ('plume_reine', 'plume'), ('ame_seigneur', 'ame'), ('manche_runique', 'manche'), ('coeur_magma', 'magma'), ('lanterne', 'lanterne')): objet(i_, n)
    icone32('lanterne_pleine', 'a-spectre'); ecrire('assets/cabane/items/lanterne.json', {'model': {'type': 'minecraft:condition', 'property': 'minecraft:has_component', 'component': 'minecraft:custom_data', 'on_true': {'type': 'minecraft:model', 'model': 'cabane:item/lanterne_pleine'}, 'on_false': {'type': 'minecraft:model', 'model': 'cabane:item/lanterne'}}})
    for i_, n, fn, p, t, *d in (('epee_seve', 'ep-ambre', armes.ep_ambre, -4, .33), ('epee_hiver', 'ep-givre', armes.ep_givre, -4, .31), ('epee_volcan', 'ep-braise', armes.ep_braise, -5, .3), ('epee_etoile', 'ep-astre', armes.ep_astre, -4, .29),
        ('hache_magma', 'hache', armes.hache_braise, -12, .32, True), ('marteau_racines', 'marteau', armes.marteau_ambre, -12, .32), ('arc_blizzard', 'arc', armes.arc_givre, 0, .42, True, 3.4), ('baton_celeste', 'baton', armes.baton_astre, -8, .3),
        *((f'stick_{a}', f'st-{b_}', f, -10, .3) for a, b_, f in (('vitesse', 'vitesse', vitesse), ('force', 'force', force), ('saut', 'saut', saut), ('soin', 'soin', soin), ('resistance', 'resistance', resistance), ('ombre', 'invisible', invisible), ('gel', 'gel', gel), ('elan', 'elan', elan))), ('stick_god', 'st-god', god, -12, .23)):
        print(i_, tenu(i_, n, fn, p, t, *d), 'boîtes')
    for i_, fn in outils.OUTILS.items():
        sorte = i_.split('_')[0]; tenu(i_, outils.icone32(fn, -42, -20, 8), fn, -7 if sorte != 'epee' else -5, {'marteau': .23, 'pioche': .27}.get(sorte, .31), sorte in ('hache', 'pioche'))
    for i_, fn in outils.PETITS.items(): objet(i_, outils.icone32(fn))
    for i_, g, *roche in (('minerai_ambrine', 'ambrine', 'stone'), ('minerai_ambrine_profond', 'ambrine', 'deepslate', 'deepslate_top'), ('minerai_givrine', 'givrine', 'deepslate', 'deepslate_top'), ('minerai_braisite', 'braisite', 'netherrack'), ('minerai_astrium', 'astrium', 'end_stone')): minerai(i_, outils.GANGUES[g], *roche)
    machine('broyeur', broyeur, .86); machine('forge', forge_r, .8)
    for g in coffres.COFFRES: coffre(g)
    for i_, k in (('rune', 1.), ('rune_charge', .55), ('rune_vide', 0.)): icone32(i_, outils.icone32(coffres.rune(k), ay=-18, ax=8))
    # usure 0 : pleine ; au-delà des trois quarts, le signe est presque éteint
    ecrire('assets/cabane/items/rune.json', {'model': {'type': 'minecraft:range_dispatch', 'property': 'minecraft:damage', 'fallback': {'type': 'minecraft:model', 'model': 'cabane:item/rune'},
        'entries': [{'threshold': .0001, 'model': {'type': 'minecraft:model', 'model': 'cabane:item/rune_charge'}}, {'threshold': .75, 'model': {'type': 'minecraft:model', 'model': 'cabane:item/rune_vide'}}]}})
    bloc3d('spawner', cage(BARR, AMB), 1); bloc3d('attrape_etoiles', attrape, .45, 'attrape'); bloc3d('foreuse', lambda m: scale(m, 1, (0, 6, 0), foreuse), .42, 'foreuse'); bloc3d('souche', lambda m: scale(m, 1, (0, 2, 0), souche), .62); bloc3d('pousse_ancienne', lambda m: scale(m, 1, (0, 3, 0), pousse), .6, 'pousse')
    for n in ('seigneur', 'gardien', 'reine', 'bete', 'garde', 'araignee', 'spectre', 'marchande', 'forgeron', 'capitaine', 'mage', 'roi_os'): print(n, *creature(n, getattr(persos, n)))
    for n, fn, *t in (('ambrine', armes.ar_ambre, armes.BOI, armes.RES, armes.AMBL), ('givrine', armes.ar_givre, armes.AZ, armes.ARG, armes.GIL), ('braisite', armes.ar_braise, armes.BR, armes.BRC, armes.LAV), ('astrium', armes.ar_astre, armes.AS, armes.ORR, armes.ASL)): print(n, armure(n, fn, *t))
