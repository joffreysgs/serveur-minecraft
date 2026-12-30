"""Écrit les fichiers du menu /ff. À relancer après une modification : python3 generer.py

/ff et /ffm sont visibles de tous mais ne font que relayer vers /ffx, qui exige la permission ff.modo.
Passer par /ffm évite l'écran de confirmation que Minecraft affiche pour un bouton lié à une commande protégée.
Les pseudos sont des mots simples (string word) : aucun texte de joueur ne peut s'injecter dans les fonctions.
"""
import json, pathlib, shutil
ici = pathlib.Path(__file__).parent
J = lambda o: json.dumps(o, ensure_ascii=False)
def ecrire(p, t):
    p = ici / "fichiers" / p; p.parent.mkdir(parents=True, exist_ok=True); p.write_text(t, encoding="utf-8")
shutil.rmtree(ici / "fichiers", ignore_errors=True)
PACK = "world/datapacks/ff/"

# --- commandes ---
relais = lambda c: {"command": c, "as_console": False, "silent": False}
modo = lambda c: {"command": c, "as_console": False, "op_level": 3, "silent": False}
fonction = lambda n: 'function ff:%s {p:"${pseudo}"}' % n
ACTIONS = {
    "menu": fonction("menu"), "sanctions": fonction("sanctions"), "gel": fonction("gel"), "soin": fonction("soin"),
    "tp": "tp @s ${pseudo}", "ici": "tp ${pseudo} @s",
    "inv": modo("view inv ${pseudo}"), "coffre": modo("view echest ${pseudo}"), "demute": modo("unmute ${pseudo}"),
}
RAISON = {"avertir": "warn ${pseudo} ${raison}", "expulser": "kick ${pseudo} ${raison}"}
DUREE = {"mute": ("mute", "tempmute"), "ban": ("ban", "tempban")}
SEUL = {"invisible": modo("vanish"), "spectateur": "function ff:spectateur"}
mot = lambda i, **k: {"id": i, "type": "brigadier:string word", **k}
def arbre(racine, acte):
    raison = lambda c: {"id": "raison", "type": "brigadier:string greedy", "executes": [acte(c)]}
    lits = [{"id": n, "executes": [acte(c)]} for n, c in SEUL.items()]
    lits += [{"id": n, "arguments": [mot("pseudo", executes=[acte(c)])]} for n, c in ACTIONS.items()]
    lits += [{"id": n, "arguments": [mot("pseudo", arguments=[raison(modo(c))])]} for n, c in RAISON.items()]
    lits += [{"id": n, "arguments": [mot("pseudo",
              literals=[{"id": "definitif", "arguments": [raison(modo(f + " ${pseudo} ${raison}"))]}],
              arguments=[mot("duree", arguments=[raison(modo(t + " ${pseudo} ${duree} ${raison}"))])])]} for n, (f, t) in DUREE.items()]
    return {"id": racine, "literals": lits}
def relayer(n):
    """Copie de l'arbre dont chaque exécution renvoie la même saisie vers /ffx."""
    def go(x, chemin):
        moi = chemin + ([x["id"]] if "type" not in x else ["${%s}" % x["id"]])
        r = {k: v for k, v in x.items() if k in ("id", "type")}
        if "executes" in x: r["executes"] = [relais(" ".join(moi))]
        for k in ("literals", "arguments"):
            if k in x: r[k] = [go(e, moi) for e in x[k]]
        return r
    r = go(n, []); r["id"] = "ffm"; return r
ffx = arbre("ffx", lambda c: c)
ffx["require"] = {"type": "permission", "permission": "ff:modo", "operator": 3}
ff = {"id": "ff", "require": ffx["require"], "arguments": [{"id": "pseudo", "type": "minecraft:entity player", "executes": [relais("ffm menu ${pseudo}")]}]}
ecrire("config/melius-commands/commands/ff.json", json.dumps([ff, relayer(ffx), ffx], ensure_ascii=False, indent=1))
ecrire("config/melius-commands/modifiers/ff.json", json.dumps({
    "type": "node:starts_with", "paths": ["home", "tpa", "tpr", "tpahere", "tprhere", "tpaccept", "warp", "back"],
    "execution_modifiers": [{"type": "predicate:add",
        "predicate": {"type": "negate", "value": {"type": "entity", "value": {"minecraft:nbt": '{Tags:["ff_gele"]}'}}},
        "failure": ["tellraw @s " + J({"text": "Tu es gelé par un modérateur.", "color": "red"})]}]}, ensure_ascii=False, indent=1))

# --- fenêtres ---
def bouton(texte, action=None, aide=None, couleur=None, w=150):
    b = {"label": {"text": texte, **({"color": couleur} if couleur else {})}, "width": w}
    if aide: b["tooltip"] = aide
    if action: b["action"] = ({"type": "minecraft:dynamic/run_command", "template": action} if "$(" in action.replace("$(p)", "")
                              else {"type": "minecraft:run_command", "command": action})
    return b
def fenetre(titre, texte, boutons, sortie, **k):
    return {"type": "minecraft:multi_action", "title": titre, "pause": False, "after_action": "close", "columns": 2,
            "body": [{"type": "minecraft:item", "item": {"id": "minecraft:player_head", "components": {"minecraft:profile": {"name": "$(p)"}}},
                      "show_tooltip": False, "description": {"contents": texte, "width": 260}}],
            **k, "actions": boutons, "exit_action": sortie}
menu = fenetre({"text": "Modération : $(p)", "bold": True},
    ["", {"text": "$(p)", "bold": True, "color": "gold"}, "\nVie $(vie)/20   Faim $(faim)/20   $(mode)\n$(monde)   $(x) $(y) $(z)"],
    [bouton("Aller le voir", "ffm tp $(p)"), bouton("Le ramener ici", "ffm ici $(p)"),
     bouton("Inventaire", "ffm inv $(p)"), bouton("Coffre de l'Ender", "ffm coffre $(p)"),
     bouton("$(gel)", "ffm gel $(p)", "Il ne peut plus bouger, agir ni se téléporter. Il est protégé des dégâts.", "aqua"), bouton("Soigner et nourrir", "ffm soin $(p)", couleur="green"),
     bouton("Invisible oui/non", "ffm invisible", "Pour toi. Les joueurs ne te voient plus."), bouton("$(spec)", "ffm spectateur", "Pour toi. Tu voles et traverses les murs."),
     bouton("Retirer le mute", "ffm demute $(p)"), bouton("Sanctionner...", "ffm sanctions $(p)", couleur="red")],
    bouton("Fermer", w=200))
D = lambda i, t, **k: {"id": i, "display": t, **k}
sanctions = fenetre({"text": "Sanctionner $(p)", "bold": True},
    ["", {"text": "$(p)", "bold": True, "color": "gold"}, "\nLa durée compte pour le mute et le ban."],
    [bouton("Avertir", "ffm avertir $(p) @(raison)", couleur="yellow"), bouton("Expulser", "ffm expulser $(p) @(raison)", couleur="gold"),
     bouton("Rendre muet", "ffm mute $(p) @(duree) @(raison)", couleur="gold"), bouton("Bannir", "ffm ban $(p) @(duree) @(raison)", couleur="red")],
    bouton("Fermer", w=200),
    inputs=[{"type": "minecraft:single_option", "key": "raison", "label": "Raison", "width": 260,
             "options": [D("Grief", "Grief"), D("Vol", "Vol"), D("Triche", "Triche"), D("Insultes", "Insultes"), D("Spam", "Spam"), D("Non respect des règles", "Non respect des règles")]},
            {"type": "minecraft:single_option", "key": "duree", "label": "Durée", "width": 260,
             "options": [D("10m", "10 minutes"), D("1h", "1 heure", initial=True), D("1d", "1 jour"), D("7d", "7 jours"), D("30d", "30 jours"), D("definitif", "Définitif")]}])
for b in sanctions["actions"]:
    t = b["action"].pop("command"); b["action"] = {"type": "minecraft:dynamic/run_command", "template": t}

# --- fonctions ---
F = PACK + "data/ff/function/"
ecrire(PACK + "pack.mcmeta", J({"pack": {"description": "Menu de modération /ff", "min_format": 129, "max_format": 129}}))
S = "data modify storage ff:t m."
si = lambda cond, champ, val: "execute if data entity %s run %s%s set value %s\n" % (cond, S, champ, J(val))
ecrire(F + "menu.mcfunction",
    '$execute unless entity $(p) run return run function ff:sanctions {p:"$(p)"}\n'
    + "data modify storage ff:t m set value " + J({"gel": "Geler", "spec": "Passer en spectateur", "mode": "Survie"}) + "\n"
    + '$' + S + 'p set value "$(p)"\n'
    + "".join("$execute store result storage ff:t m.%s int 1 run data get entity $(p) %s\n" % x for x in
              [("vie", "Health"), ("faim", "foodLevel"), ("x", "Pos[0]"), ("y", "Pos[1]"), ("z", "Pos[2]")])
    + "$" + S + "monde set from entity $(p) Dimension\n"
    + "".join("$" + si("$(p) " + c, k, v) for c, k, v in [
        ("{playerGameType:1}", "mode", "Créatif"), ("{playerGameType:2}", "mode", "Aventure"), ("{playerGameType:3}", "mode", "Spectateur"),
        ('{Dimension:"minecraft:overworld"}', "monde", "Surface"), ('{Dimension:"minecraft:the_nether"}', "monde", "Nether"), ('{Dimension:"minecraft:the_end"}', "monde", "End")])
    + "$execute as $(p) if entity @s[tag=ff_gele] run " + S + 'gel set value "Dégeler"\n'
    + si("@s {playerGameType:3}", "spec", "Revenir en survie")
    + "function ff:afficher with storage ff:t m\n")
ecrire(F + "afficher.mcfunction", "$dialog show @s " + J(menu) + "\n")
# $(raison) et $(duree) sont remplis par la fenêtre du joueur, pas par la fonction. On écrit donc @(raison), puis
# « $(s)(raison) » avec s='$', pour que la fonction laisse un vrai $(raison) dans la fenêtre.
ecrire(F + "sanctions.mcfunction", """$function ff:sanctions_afficher {p:"$(p)",s:'$'}\n""")
ecrire(F + "sanctions_afficher.mcfunction", "$dialog show @s " + J(sanctions).replace("@(", "$(s)(") + "\n")
ecrire(F + "gel.mcfunction",
    "$execute as $(p) if entity @s[tag=ff_gele] run return run function ff:degeler\n$execute as $(p) run function ff:geler\n")
ATTR = ["movement_speed", "flying_speed", "jump_strength", "block_interaction_range", "entity_interaction_range"]
ecrire(F + "geler.mcfunction", "tag @s add ff_gele\n"
    + "".join("attribute @s minecraft:%s modifier add ff:gel -1 add_multiplied_total\n" % a for a in ATTR)
    + "effect give @s minecraft:resistance infinite 4 true\ntitle @s title " + J({"text": "Tu es gelé", "color": "aqua"})
    + "\ntitle @s subtitle " + J("Un modérateur veut te parler") + "\n")
ecrire(F + "degeler.mcfunction", "tag @s remove ff_gele\n"
    + "".join("attribute @s minecraft:%s modifier remove ff:gel\n" % a for a in ATTR)
    + "effect clear @s minecraft:resistance\ntitle @s title " + J({"text": "Tu es libre", "color": "green"}) + "\n")
ecrire(F + "soin.mcfunction", "$effect give $(p) minecraft:instant_health 1 10 true\n$effect give $(p) minecraft:saturation 1 20 true\n")
ecrire(F + "spectateur.mcfunction", "execute if data entity @s {playerGameType:3} run return run gamemode survival @s\ngamemode spectator @s\n")
