package fr.cabane;

import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

/** Boss à plusieurs, dans sa propre arène. On y va avec ses armes, on y perd le combat mais jamais ses objets. */
final class Boss {
	record Modele(String nom, String entite, double taille, int vie, double degats, double vitesse, String equipement, String sbire, String couleurBarre, String couleur) {}

	private static final List<Modele> MODELES = List.of(
		new Modele("Le Roi des Os", "wither_skeleton", 2.4, 290, 9, 0.28, "equipment:{mainhand:{id:\"minecraft:golden_axe\",count:1},head:{id:\"minecraft:golden_helmet\",count:1}},", "skeleton", "yellow", "#f2b84b"),
		new Modele("La Bête des Bois", "ravager", 1.5, 390, 12, 0.33, "", "wolf", "green", "#8fc255"),
		new Modele("La Reine du Givre", "stray", 2.4, 260, 6, 0.27, "equipment:{mainhand:{id:\"minecraft:bow\",count:1,components:{\"minecraft:enchantments\":{\"minecraft:power\":2}}},head:{id:\"minecraft:diamond_helmet\",count:1}},", "stray", "blue", "#6fc3d8"));
	private static final int R = 28, CZ = 2000, REPOS = 45 * 60;
	private static final UUID ID = new UUID(0x0ca0ba00L << 32, 0x0b055L);
	private static final String MOI = "@e[tag=cabane_boss,limit=1]", TOUS = "@a[tag=cabane_combat]";

	private enum Phase { LIBRE, APPEL, COMBAT }

	private static Phase phase = Phase.LIBRE;
	private static Modele modele;
	private static int temps, repos;
	private static boolean bati, rage;
	private static final Set<ServerPlayer> equipe = new LinkedHashSet<>();
	private static final Random hasard = new Random();

	static void vider() { phase = Phase.LIBRE; equipe.clear(); repos = 0; bati = false; }

	static boolean occupe(ServerPlayer p) { return phase == Phase.COMBAT && equipe.contains(p); }

	static void rejoindre(ServerPlayer p) {
		if (!Lieux.libre(p, true)) return;
		if (phase == Phase.COMBAT) { Outils.refuser(p, "Le combat a déjà commencé."); return; }
		if (phase == Phase.LIBRE) {
			if (repos > 0) { Outils.refuser(p, "Le prochain boss se réveille dans " + (repos / 60 + 1) + " min."); return; }
			modele = MODELES.get(hasard.nextInt(MODELES.size()));
			phase = Phase.APPEL;
			temps = 45;
			Outils.annoncer(Outils.texte(modele.nom + " se réveille. Départ dans 45 secondes.", modele.couleur).append(Outils.bouton("Y aller", "/boss")));
			Outils.son("@a", "entity.wither.spawn");
		}
		if (equipe.add(p)) Outils.dire(p, "Tu es dans l'équipe. Prends tes armes et à manger, tu ne perdras rien si tu tombes.");
	}

	static void seconde() {
		if (repos > 0) repos--;
		if (phase == Phase.LIBRE) return;
		temps--;
		if (phase == Phase.APPEL) {
			if (temps <= 0) commencer();
			return;
		}
		Outils.run("execute store result bossbar cabane:boss value run data get entity " + MOI + " Health");
		if (equipe.isEmpty()) { terminer(false); return; }
		if (temps <= 0) { terminer(false); return; }
		if (temps % 7 == 0) attaquer();
		LivingEntity b = entite();
		if (b != null && !rage && b.getHealth() < b.getMaxHealth() / 2) {
			rage = true;
			Outils.titre(TOUS, "Il enrage", "", "#d5573f");
			Outils.run("effect give " + MOI + " minecraft:speed infinite 0 true");
			Outils.run("effect give " + MOI + " minecraft:strength infinite 0 true");
			sbires(2 + equipe.size());
		}
		// Un boss sorti de l'arène ou disparu ne doit pas bloquer les joueurs.
		if (b == null && temps < 585) terminer(false);
	}

	private static LivingEntity entite() { return Arene.monde().getEntity(ID) instanceof LivingEntity l ? l : null; }

	private static void commencer() {
		equipe.removeIf(p -> p.hasDisconnected() || !Lieux.libre(p, false));
		if (equipe.isEmpty()) { phase = Phase.LIBRE; return; }
		if (!bati) { Arene.batir(0, CZ, R, "mossy_cobblestone", "chiseled_stone_bricks", "deepslate_bricks", "shroomlight"); bati = true; }
		phase = Phase.COMBAT;
		temps = 600;
		rage = false;
		int i = 0;
		for (ServerPlayer p : equipe) {
			Arene.entrer(p, false);
			double a = Math.PI * 2 * i++ / equipe.size();
			Outils.run(String.format(java.util.Locale.ROOT, "execute in %s run tp %s %.1f %d %.1f", Arene.DIM, Outils.nom(p), Math.cos(a) * 16, Arene.SOL, CZ + Math.sin(a) * 16));
			Outils.run("tag " + Outils.nom(p) + " add cabane_combat");
		}
		int vie = Math.min(1000, modele.vie + 130 * (equipe.size() - 1));
		int[] u = {(int) (ID.getMostSignificantBits() >> 32), (int) ID.getMostSignificantBits(), (int) (ID.getLeastSignificantBits() >> 32), (int) ID.getLeastSignificantBits()};
		Outils.run("execute in " + Arene.DIM + " run summon minecraft:" + modele.entite + " 0.5 " + Arene.SOL + " " + CZ + ".5 {UUID:[I;" + u[0] + "," + u[1] + "," + u[2] + "," + u[3] + "],Tags:[\"cabane_boss\"],"
			+ "PersistenceRequired:1b,CustomName:" + Outils.json(modele.nom, modele.couleur) + "," + modele.equipement
			+ "drop_chances:{mainhand:0f,head:0f},active_effects:[{id:\"minecraft:fire_resistance\",duration:-1,show_particles:0b}],"
			+ "attributes:[" + attribut("max_health", vie) + "," + attribut("scale", modele.taille) + "," + attribut("attack_damage", modele.degats) + "," + attribut("movement_speed", modele.vitesse)
			+ "," + attribut("follow_range", 60) + "," + attribut("knockback_resistance", 0.8) + "," + attribut("step_height", 1.5) + "],Health:" + vie + "f}");
		Outils.run("bossbar remove cabane:boss");
		Outils.run("bossbar add cabane:boss " + Outils.json(modele.nom, modele.couleur));
		Outils.run("bossbar set cabane:boss max " + vie);
		Outils.run("bossbar set cabane:boss value " + vie);
		Outils.run("bossbar set cabane:boss color " + modele.couleurBarre);
		Outils.run("bossbar set cabane:boss style notched_10");
		Outils.run("bossbar set cabane:boss players " + TOUS);
		Outils.titre(TOUS, modele.nom, "Battez-le en moins de 10 minutes", modele.couleur);
		Outils.son(TOUS, "entity.ender_dragon.growl");
	}

	private static String attribut(String nom, double v) { return "{id:\"minecraft:" + nom + "\",base:" + v + "d}"; }

	private static void sbires(int n) {
		for (int i = 0; i < n; i++) {
			int x = hasard.nextInt(30) - 15, z = CZ + hasard.nextInt(30) - 15;
			// Le loup n'attaque que s'il est en colère : on prend alors une araignée à la place.
			String e = modele.sbire.equals("wolf") ? "spider" : modele.sbire;
			Outils.run("execute in " + Arene.DIM + " run summon minecraft:" + e + " " + x + " " + Arene.SOL + " " + z + " {Tags:[\"cabane_sbire\"],DeathLootTable:\"minecraft:empty\",equipment:{mainhand:{id:\"minecraft:bow\",count:1},head:{id:\"minecraft:leather_helmet\",count:1}},drop_chances:{mainhand:0f,head:0f},attributes:[" + attribut("follow_range", 60) + "]}");
		}
	}

	private static void attaquer() {
		String ou = "execute as " + MOI + " at @s run ";
		switch (hasard.nextInt(3)) {
			case 0 -> {
				Outils.run(ou + "particle minecraft:explosion ~ ~1 ~ 3 0.3 3 0 25 force");
				Outils.run(ou + "playsound minecraft:entity.generic.explode hostile @a ~ ~ ~ 1.5 0.7");
				Outils.run(ou + "execute as @a[tag=cabane_combat,distance=..7] run damage @s 7 minecraft:mob_attack by " + MOI);
				Outils.run(ou + "effect give @a[tag=cabane_combat,distance=..7] minecraft:levitation 1 6 true");
			}
			case 1 -> { if (equipe.size() > 1 || rage) sbires(1 + equipe.size() / 2); }
			default -> {
				Outils.run("execute at @r[tag=cabane_combat] run particle minecraft:flame ~ ~0.2 ~ 1.5 0.1 1.5 0.02 60 force");
				Outils.run("execute as @r[tag=cabane_combat] at @s run effect give @a[tag=cabane_combat,distance=..3] minecraft:slowness 3 1");
			}
		}
	}

	/** Un joueur est tombé : il ressort, les autres continuent. */
	static void tomber(ServerPlayer p) {
		equipe.remove(p);
		quitter(p);
		Outils.titre(Outils.nom(p), "Tu es tombé", "Les autres continuent", "#d9c6a3");
		if (equipe.isEmpty()) terminer(false);
	}

	private static void quitter(ServerPlayer p) {
		Outils.run("tag " + Outils.nom(p) + " remove cabane_combat");
		Arene.sortir(p);
	}

	static void mort(LivingEntity e) { if (phase == Phase.COMBAT && e.getUUID().equals(ID)) terminer(true); }

	private static void terminer(boolean gagne) {
		phase = Phase.LIBRE;
		repos = gagne ? REPOS : 10 * 60;
		List<ServerPlayer> reste = new ArrayList<>(new HashSet<>(equipe));
		equipe.clear();
		if (gagne) {
			StringBuilder noms = new StringBuilder();
			for (ServerPlayer p : reste) noms.append(noms.isEmpty() ? "" : ", ").append(Outils.nom(p));
			Outils.annoncer(Outils.texte("Victoire contre " + modele.nom + " : " + noms + ".", modele.couleur));
		} else Outils.annoncer(Outils.texte(modele.nom + " a gagné. De retour dans 10 minutes.", "#d9c6a3"));
		for (ServerPlayer p : reste) {
			quitter(p);
			if (!gagne) continue;
			Donnees.de(p).boss++;
			Economie.gagner(p, 400);
			Economie.fait(p, "boss");
			String n = Outils.nom(p);
			Outils.run("give " + n + " minecraft:diamond " + (3 + hasard.nextInt(4)));
			Outils.run("give " + n + " minecraft:golden_apple 2");
			Outils.run("give " + n + " minecraft:experience_bottle 16");
			Machines.donner(p, new net.minecraft.world.item.ItemStack(Materiaux.objet("brut_astrium"), 1 + hasard.nextInt(2)));
			if (hasard.nextInt(4) == 0) Outils.run("give " + n + " minecraft:netherite_scrap 1");
			Outils.titre(n, "Victoire", "400 pièces et du butin", "#8fc255");
		}
		Outils.run("bossbar remove cabane:boss");
		Outils.run("execute in " + Arene.DIM + " run kill @e[tag=cabane_sbire]");
		if (!gagne) Outils.run("execute in " + Arene.DIM + " run kill " + MOI);
		Outils.run("execute in " + Arene.DIM + " positioned 0 " + Arene.SOL + " " + CZ + " run kill @e[type=item,distance=..60]");
		Donnees.sauver();
	}

	static void depart(ServerPlayer p) {
		if (occupe(p)) { equipe.remove(p); quitter(p); if (equipe.isEmpty()) terminer(false); }
		else equipe.remove(p);
	}

	static void remplir(ServerPlayer p, JsonObject o) {
		o.addProperty("phase", phase.name());
		o.addProperty("temps", phase == Phase.LIBRE ? repos : temps);
		o.addProperty("boss", phase == Phase.LIBRE ? "" : modele.nom);
		o.addProperty("inscrit", equipe.contains(p));
		o.addProperty("equipe", equipe.size());
		o.addProperty("vaincus", Donnees.de(p).boss);
	}
}
