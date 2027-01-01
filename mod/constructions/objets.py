"""Recettes, noms, étiquettes, butin et placement des matériaux, armes, sticks et machines. Appelé par minerais.py."""
_ = None
V = {'or': 'gold_ingot', 'fer': 'iron_ingot', 'bois': 'stick', 'ficelle': 'string', 'glace': 'blue_ice', 'blaze': 'blaze_powder', 'tigeblaze': 'blaze_rod', 'blocmagma': 'magma_block', 'sucre': 'sugar', 'slime': 'slime_ball', 'melon': 'glistering_melon_slice', 'obsidienne': 'obsidian',
     'membrane': 'phantom_membrane', 'vent': 'wind_charge', 'breeze': 'breeze_rod', 'barreaux': 'iron_bars', 'cuir': 'leather', 'mousse': 'moss_block', 'diamant': 'diamond', 'perle': 'ender_pearl', 'longuevue': 'spyglass', 'piston': 'piston', 'redstone': 'redstone', 'coffre': 'chest'}
A, G, B, S = ('lingot_' + m for m in ('ambrine', 'givrine', 'braisite', 'astrium'))
# id, nom, grille de 9, quantité
CRAFTS = [('manche_runique', 'Manche runique', [_, 'or', _, 'cristal_araignee', 'bois', 'cristal_araignee', _, 'or', _], 2), ('coeur_magma', 'Cœur de magma', [_, 'os_calcine', _, 'blaze', 'blocmagma', 'blaze', _, 'os_calcine', _], 1),
    ('epee_seve', 'Lame de sève', [_, A, 'seve', 'seve', A, _, 'cuir', 'bois', 'cuir'], 1), ('marteau_racines', 'Masse des racines', [A, 'coeur_bete', A, A, 'bois', A, 'mousse', 'bois', 'mousse'], 1),
    ('epee_hiver', "Croc de l'hiver", [G, 'eclat_gele', G, _, G, _, 'glace', 'bois', 'glace'], 1), ('arc_blizzard', 'Arc du blizzard', [_, G, 'ficelle', 'plume_reine', _, 'ficelle', _, G, 'ficelle'], 1),
    ('hache_magma', 'Hache de magma', [B, B, _, B, 'os_calcine', _, _, 'tigeblaze', _], 1), ('epee_volcan', 'Fendoir du volcan', [_, B, _, B, 'coeur_magma', B, 'obsidienne', 'os_calcine', 'obsidienne'], 1),
    ('baton_celeste', 'Bâton céleste', ['poussiere_etoile', S, 'poussiere_etoile', 'perle', 'flamme_spectre', 'perle', _, 'manche_runique', _], 1), ('epee_etoile', "Éclat d'étoile", [_, S, _, 'poussiere_etoile', S, 'poussiere_etoile', 'diamant', 'ame_seigneur', 'diamant'], 1),
    ('lanterne', 'Lanterne à âmes', [_, 'or', _, 'barreaux', 'cristal_araignee', 'barreaux', _, 'fer', _], 1), ('spawner', 'Spawner vide', [A, 'barreaux', A, 'barreaux', 'cristal_araignee', 'barreaux', A, 'barreaux', A], 1),
    ('attrape_etoiles', 'Attrape-étoiles', ['or', 'poussiere_etoile', 'or', _, 'longuevue', _, 'or', _, 'or'], 1), ('foreuse', 'Foreuse', ['redstone', 'piston', 'redstone', A, 'piston', A, 'redstone', _, 'redstone'], 1),
    ('stick_god', 'Stick GOD', ['stick_vitesse', 'stick_force', 'stick_saut', 'stick_soin', 'ame_seigneur', 'stick_resistance', 'stick_ombre', 'stick_gel', 'stick_elan'], 1)]
for s, n, cote, haut in (('vitesse', 'de vitesse', 'sucre', G), ('force', 'de force', 'blaze', B), ('saut', 'de saut', 'slime', A), ('soin', 'de soin', 'melon', 'seve'), ('resistance', 'de résistance', 'obsidienne', 'plaque_garde'), ('ombre', "d'ombre", 'membrane', 'flamme_spectre'), ('gel', 'de gel', 'glace', 'eclat_gele'), ('elan', "d'élan", 'vent', 'breeze')):
    CRAFTS.append(('stick_' + s, 'Stick ' + n, [cote, haut, cote, _, 'manche_runique', _, _, _, _], 1))
# Chaque coffre se fabrique avec le précédent.
for id, nom, m, coin, avant in (('ambrine', "Coffre d'ambrine", A, 'fer', 'coffre'), ('givrine', 'Coffre de givrine', G, 'glace', 'coffre_ambrine'), ('braisite', 'Coffre de braisite', B, 'obsidienne', 'coffre_givrine'), ('astrium', "Coffre d'astrium", S, 'poussiere_etoile', 'coffre_braisite')):
    CRAFTS.append(('coffre_' + id, nom, [coin, m, coin, m, avant, m, coin, m, coin], 1))
CRAFTS.append(('rune', 'Rune de réparation', [_, 'cristal_araignee', _, 'or', 'diamant', 'or', _, 'cristal_araignee', _], 1))
NOMS = {'seve': 'Sève ancienne', 'os_calcine': 'Os calciné', 'poussiere_etoile': "Poussière d'étoile", 'cristal_araignee': "Cristal d'araignée", 'flamme_spectre': 'Flamme de spectre', 'plaque_garde': 'Plaque de garde', 'eclat_gele': 'Éclat gelé', 'coeur_bete': 'Cœur de la Bête', 'plume_reine': 'Plume de la Reine', 'ame_seigneur': 'Âme du Seigneur'}
BLOCS = {'spawner': 0, 'attrape_etoiles': 0, 'foreuse': 0, 'pousse_ancienne': 0, 'coffre_ambrine': 0, 'coffre_givrine': 0, 'coffre_braisite': 0, 'coffre_astrium': 0}
AIDE = {'rune': "Dans un coffre à runes : 250 de solidité rendus, puis elle se recharge", 'coffre_ambrine': '27 cases, 4 runes. Recharge 30 min', 'coffre_givrine': '36 cases, 4 runes. Recharge 20 min', 'coffre_braisite': '45 cases, 5 runes. Recharge 15 min', 'coffre_astrium': '54 cases, 5 runes. Recharge 10 min', 'seve': 'Vieilles souches des forêts, avec une fiole vide', 'os_calcine': 'Squelettes noirs du Nether, Roi des Os', 'poussiere_etoile': 'Étoiles filantes, la nuit', 'cristal_araignee': 'Araignées de cristal, dans les Cryptes', 'flamme_spectre': 'Spectres, dans les Cryptes', 'plaque_garde': 'Gardes des Cryptes, frappés dans le dos',
    'eclat_gele': 'Gardien gelé, dans les Cryptes', 'coeur_bete': "Bête des Bois, sur l'île des boss", 'plume_reine': "Reine du Givre, sur l'île des boss", 'ame_seigneur': 'Seigneur des Cryptes', 'manche_runique': 'La base de tous les sticks', 'coeur_magma': 'Il bat dans le Fendoir du volcan',
    'epee_seve': "Te soigne d'un cœur à chaque ennemi vaincu", 'marteau_racines': 'Mine 3 x 3 et étourdit', 'epee_hiver': 'Trois coups de suite gèlent la cible', 'arc_blizzard': 'Ses flèches gèlent une seconde', 'hache_magma': "Abat l'arbre d'un coup, enflamme", 'epee_volcan': 'Accroupi et clic droit : onde de feu',
    'baton_celeste': 'Clic droit : trait de lumière', 'epee_etoile': 'Accroupi et clic droit : la lame part et traverse', 'lanterne': 'Prend les âmes des spawners', 'spawner': "Reçoit l'âme d'une lanterne. 3 niveaux", 'attrape_etoiles': "Une poussière d'étoile par nuit, sous le ciel", 'foreuse': "Sur l'ambrine ou la givrine, avec du charbon", 'pousse_ancienne': '2 sèves toutes les 20 minutes',
    'stick_vitesse': 'Vitesse II, 8 s. Recharge 25 s', 'stick_force': 'Force, 6 s. Recharge 35 s', 'stick_saut': 'Grand saut, 6 s. Recharge 20 s', 'stick_soin': '3 cœurs. Recharge 30 s', 'stick_resistance': 'Résistance II, 4 s. Recharge 40 s', 'stick_ombre': 'Invisible, 6 s. Recharge 45 s', 'stick_gel': "Gèle 2 s jusqu'à 8 blocs. Recharge 40 s", 'stick_elan': 'Bond en avant. Recharge 20 s', 'stick_god': 'Tous les effets, 5 s. 10 utilisations. Recharge 3 min'}

def ajouter(ecrire, fr, tags):
    for id, nom, g, n in CRAFTS:
        lignes = [g[i:i + 3] for i in (0, 3, 6)]
        while not any(lignes[-1]): lignes.pop()
        cles = {}; motif = [''.join(' ' if not o else cles.setdefault(o, 'ABCDEFGHI'[len(cles)]) for o in l) for l in lignes]
        ecrire(f'data/cabane/recipe/{id}.json', {'type': 'minecraft:crafting_shaped', 'category': 'equipment' if id.startswith(('epee', 'hache', 'marteau', 'arc', 'baton', 'stick')) else 'misc', 'key': {c: 'minecraft:' + V[o] if o in V else 'cabane:' + o for o, c in cles.items()}, 'pattern': motif, 'result': {'id': 'cabane:' + id, 'count': n}})
        fr[('block' if id in BLOCS else 'item') + '.cabane.' + id] = nom
    for id, nom in NOMS.items(): fr['item.cabane.' + id] = nom
    for id, t in AIDE.items(): fr['aide.cabane.' + id] = t
    fr.update({'block.cabane.pousse_ancienne': 'Pousse ancienne', 'block.cabane.souche': 'Vieille souche', 'creativeTab.cabane': 'Hautebrume'})
    for id, nom in {'garde': 'Garde des Cryptes', 'araignee': 'Araignée de cristal', 'spectre': 'Spectre', 'gardien': 'Gardien gelé', 'seigneur': 'Seigneur des Cryptes', 'bete': 'Bête des Bois', 'reine': 'Reine du Givre', 'roi_os': 'Roi des Os', 'marchande': 'Marchande', 'forgeron': 'Forgeron', 'capitaine': 'Capitaine', 'mage': 'Mage'}.items(): fr['entity.cabane.' + id] = nom
    for t, l in (('swords', ('epee_seve', 'epee_hiver', 'epee_volcan', 'epee_etoile')), ('axes', ('hache_magma',)), ('pickaxes', ('marteau_racines',)), ('enchantable/bow', ('arc_blizzard',)), ('enchantable/durability', ('arc_blizzard', 'baton_celeste'))): tags.setdefault('minecraft/tags/item/' + t, []).extend('cabane:' + i for i in l)
    for id in BLOCS:
        ecrire(f'data/cabane/loot_table/blocks/{id}.json', {'type': 'minecraft:block', 'pools': [{'condition': {'type': 'minecraft:survives_explosion'}, 'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': 'cabane:' + id}]}]})
        tags.setdefault('minecraft/tags/block/mineable/' + ('axe' if id == 'pousse_ancienne' else 'pickaxe'), []).append('cabane:' + id)
    ecrire('data/cabane/worldgen/feature/souche.json', {'type': 'minecraft:simple_block', 'to_place': {'id': 'cabane:souche'}})
    ecrire('data/cabane/worldgen/placed_feature/souche.json', {'feature': 'cabane:souche', 'placement': [{'type': 'minecraft:rarity_filter', 'chance': 5}, {'type': 'minecraft:in_square'}, {'type': 'minecraft:heightmap', 'heightmap': 'MOTION_BLOCKING_NO_LEAVES'}, {'type': 'minecraft:biome'},
        {'type': 'minecraft:block_predicate_filter', 'predicate': {'type': 'minecraft:all_of', 'predicates': [{'type': 'minecraft:replaceable'}, {'type': 'minecraft:matching_blocks', 'blocks': 'minecraft:grass_block', 'offset': [0, -1, 0]}]}}]})
