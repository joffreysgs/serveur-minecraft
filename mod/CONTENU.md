# Contenu décidé, pas encore codé

## Minerais
| Minerai | Où | Niveau | Effet des outils et armes |
|---|---|---|---|
| Ambrine | grottes | au-dessus du fer | mine plus vite |
| Givrine | profondeurs, montagnes gelées | diamant | ralentit la cible |
| Braisite | Nether | netherite | fond les minerais minés |
| Astrium | End, boss, Cryptes en Cauchemar | le meilleur | petit saut dans les airs |

## Pouvoirs par pièce d'armure
- Bottes en givrine : Semelles givrantes (frost walker).
- Plastron en braisite : résistance au feu.
- Casque en astrium : vision nocturne et Affinité aquatique (aqua affinity).
- Plastron ailé : plastron en astrium + élytres + 4 lingots d'astrium à la Forge, séparables. Vol coupé en duel et en guerre.

## Machines et outils
Broyeur (2 lingots par minerai), Forge, Marteau (3 x 3).

## Lieux
Spawn (constructions/spawn.py) : île posée haut dans le vrai monde (pas une dimension à part). On saute de l'île pour aller s'installer, sans dégâts de chute jusqu'au premier atterrissage.
Zone sûre : 64 blocs (4 chunks) autour du centre, sur toute la hauteur. Joueurs invincibles, faim figée, aucun PvP (ni depuis la zone vers l'extérieur), aucune construction ni destruction, pas de monstres, pas de parcelle ni de faction. Entrée et /spawn refusés pendant 15 s après un combat. Construction bloquée pour tous : poser, casser, seaux, feu, TNT et creepers, pistons et liquides venant de l'extérieur. Portes, boutons et boutiques restent utilisables. Seuls Fondateur et Admin peuvent construire, après avoir activé /batir. Les duels et les boss gardent leurs propres règles dans leur monde d'arènes.
Cryptes (constructions/donjon.py) : 5 salles, 1 à 4 joueurs, 3 difficultés, une instance par équipe.

## Factions
Guerres sur rendez-vous par défaut, tant que rien d'autre n'est demandé.

## Métiers (proposé, planche 9 des croquis)
20 niveaux, un déblocage aux niveaux 5, 10, 15 et 20. Mineur : broyeur, marteau, braisite, astrium. Bûcheron : abattage, scierie, pépinière, hache légendaire. Fermier : replantage, récolte 3x3, cuisine, faux 7x7. Chasseur : vie des monstres, primes, trophées, Cryptes en Cauchemar. Forgeron : réparation, givrine, braisite, plastron ailé.
Minage de filon : gratuit pour tous, seulement accroupi, 32 blocs au plus.
