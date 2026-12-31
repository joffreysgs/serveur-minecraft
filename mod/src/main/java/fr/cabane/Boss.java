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
	/** entite : son modèle ; arene : la construction du même nom ; butin : le matériau qu'il est seul à donner. */
	record Modele(String id, String nom, double taille, int vie, double degats, double vitesse, String sbire, String butin, String couleur) {}

	static final List<Modele> MODELES = List.of(
		new Modele("bete", "La Bête des Bois", 1, 500, 12, .33, "spider", "coeur_bete", "#8fc255"),
		new Modele("reine", "La Reine du Givre", 1, 340, 7, .28, "stray", "plume_reine", "#8fe8ff"),
		new Modele("roi_os", "Le Roi des Os", 2.2, 380, 10, .29, "skeleton", "os_calcine", "#ff8a3a"));
	private static final int CRISTAUX = 8;
	// Les positions 2000 et 4000 du monde des arènes gardent les constructions d'avant Hautebrume.
	private static final int CZ = 3000, REPOS = 45 * 60;
	private static final UUID ID = new UUID(0x0ca0ba00L << 32, 0x0b055L);
	private static final String MOI = "@e[tag=cabane_boss,limit=1]", TOUS = "@a[tag=cabane_combat]";

	private enum Phase { LIBRE, APPEL, COMBAT }

	private static Phase phase = Phase.LIBRE;
	private static Modele modele;
	private static int temps, repos;
	private static boolean rage;
	private static final Set<String> batis = new HashSet<>();
	private static final Set<ServerPlayer> equipe = new LinkedHashSet<>();
	private static final Random hasard = new Random();

	static void vider() { phase = Phase.LIBRE; equipe.clear(); repos = 0; batis.clear(); }

	/** Chaque boss a son arène, à part des autres. */
	private static int cx() { return MODELES.indexOf(modele) * 300; }

	static boolean occupe(ServerPlayer p) { return phase == Phase.COMBAT && equipe.contains(p); }

	/** voulu : le boss choisi, ou null pour rejoindre le combat qui se prépare ou réveiller le prochain. */
	static void rejoindre(ServerPlayer p, String voulu) {
		if (!Lieux.libre(p, true)) return;
		if (phase == Phase.COMBAT) { Outils.refuser(p, "Le combat a déjà commencé."); return; }
		if (phase == Phase.LIBRE) {
			Modele m = MODELES.get(hasard.nextInt(MODELES.size()));
			for (Modele x : MODELES) if (x.id.equals(voulu)) m = x;
			if (repos > 0) {
				// L'autel : refaire tout de suite un boss déjà vaincu, contre des cristaux.
				if (voulu == null || !Donnees.de(p).bossJour.containsKey(m.id)) { Outils.refuser(p, "Le prochain boss se réveille dans " + (repos / 60 + 1) + " min."); return; }
				if (!Machines.retirer(p, Materiaux.objet("cristal_araignee"), CRISTAUX)) { Outils.refuser(p, "L'autel demande " + CRISTAUX + " cristaux d'araignée."); return; }
			}
			modele = m;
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
		if (equipe.isEmpty()) { terminer(false); return; }
		if (temps <= 0) { terminer(false); return; }
		if (quand > 0 && --quand == 0) frapper();
		if (temps % 6 == 0) attaquer();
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
		if (batis.add(modele.id)) {
			net.minecraft.server.level.ServerLevel l = Arene.monde();
			for (int x = (cx() - 32) >> 4; x <= (cx() + 32) >> 4; x++) for (int z = (CZ - 32) >> 4; z <= (CZ + 32) >> 4; z++) l.getChunk(x, z);
			Construction.poser(l, "arene_" + modele.id.replace("roi_", ""), cx(), Arene.SOL - 1, CZ);
		}
		phase = Phase.COMBAT;
		temps = 600;
		rage = false;
		int i = 0;
		for (ServerPlayer p : equipe) {
			Arene.entrer(p, false);
			double a = Math.PI * 2 * i++ / equipe.size();
			Outils.run(String.format(java.util.Locale.ROOT, "execute in %s run tp %s %.1f %d %.1f", Arene.DIM, Outils.nom(p), cx() + .5 + Math.cos(a) * 15, Arene.SOL, CZ + .5 + Math.sin(a) * 15));
			Outils.run("tag " + Outils.nom(p) + " add cabane_combat");
		}
		int vie = Math.min(1000, modele.vie + 130 * (equipe.size() - 1));
		int[] u = {(int) (ID.getMostSignificantBits() >> 32), (int) ID.getMostSignificantBits(), (int) (ID.getLeastSignificantBits() >> 32), (int) ID.getLeastSignificantBits()};
		Outils.run("execute in " + Arene.DIM + " run summon cabane:" + modele.id + " " + cx() + ".5 " + Arene.SOL + " " + CZ + ".5 {UUID:[I;" + u[0] + "," + u[1] + "," + u[2] + "," + u[3] + "],Tags:[\"cabane_boss\"],"
			+ "PersistenceRequired:1b,CustomName:" + Outils.json(modele.nom, modele.couleur) + ",active_effects:[{id:\"minecraft:fire_resistance\",duration:-1,show_particles:0b}],"
			+ "attributes:[" + attribut("max_health", vie) + "," + attribut("scale", modele.taille) + "," + attribut("attack_damage", modele.degats) + "," + attribut("movement_speed", modele.vitesse)
			+ "," + attribut("follow_range", 60) + "," + attribut("knockback_resistance", 0.8) + "," + attribut("step_height", 1.5) + "],Health:" + vie + "f}");
		Outils.titre(TOUS, modele.nom, "Battez-le en moins de 10 minutes", modele.couleur);
		Outils.son(TOUS, "entity.ender_dragon.growl");
	}

	private static String attribut(String nom, double v) { return "{id:\"minecraft:" + nom + "\",base:" + v + "d}"; }

	private static void sbires(int n) {
		for (int i = 0; i < n; i++) {
			int x = cx() + hasard.nextInt(30) - 15, z = CZ + hasard.nextInt(30) - 15;
			String e = modele.sbire;
			Outils.run("execute in " + Arene.DIM + " run summon minecraft:" + e + " " + x + " " + Arene.SOL + " " + z + " {Tags:[\"cabane_sbire\"],DeathLootTable:\"minecraft:empty\",equipment:{mainhand:{id:\"minecraft:bow\",count:1},head:{id:\"minecraft:leather_helmet\",count:1}},drop_chances:{mainhand:0f,head:0f},attributes:[" + attribut("follow_range", 60) + "]}");
		}
	}

	/** Endroits visés par le coup annoncé, et secondes avant qu'il tombe. */
	private static final List<net.minecraft.world.phys.Vec3> coups = new ArrayList<>();
	private static int quand;

	private static void frapper() {
		String effet = switch (modele.id) { case "bete" -> "slowness 3 3"; case "reine" -> "slowness 2 6"; default -> "wither 3 0"; }, grain = switch (modele.id) { case "bete" -> "crimson_spore"; case "reine" -> "item_snowball"; default -> "flame"; };
		for (net.minecraft.world.phys.Vec3 c : coups) {
			String ou = String.format(java.util.Locale.ROOT, "execute in %s positioned %.1f %.1f %.1f run ", Arene.DIM, c.x, c.y, c.z);
			Outils.run(ou + "particle minecraft:" + grain + " ~ ~0.6 ~ 1.2 0.6 1.2 0.05 90 force");
			Outils.run(ou + "execute as @a[tag=cabane_combat,distance=..2.6] run damage @s 8 minecraft:mob_attack by " + MOI);
			Outils.run(ou + "effect give @a[tag=cabane_combat,distance=..2.6] minecraft:" + effet);
			Outils.run(ou + "playsound minecraft:" + (modele.id.equals("reine") ? "block.glass.break" : "entity.generic.explode") + " hostile @a ~ ~ ~ 0.8 0.8");
		}
		coups.clear();
	}

	private static void attaquer() {
		String ou = "execute as " + MOI + " at @s run ";
		switch (hasard.nextInt(4)) {
			// Le coup propre à chacun, annoncé une seconde avant.
			case 2 -> {
				Outils.run("title " + TOUS + " actionbar " + Outils.json(switch (modele.id) { case "bete" -> "Des racines sortent du sol, bouge !"; case "reine" -> "Pluie d'éclats, bouge !"; default -> "Le sol brûle, bouge !"; }, "#ffb09a"));
				coups.clear();
				for (ServerPlayer p : equipe) { coups.add(p.position()); String g = switch (modele.id) { case "bete" -> "composter"; case "reine" -> "snowflake"; default -> "lava"; }; Outils.run("execute at " + Outils.nom(p) + " run particle minecraft:" + g + " ~ ~0.2 ~ 1.3 0.1 1.3 0.02 60 force"); }
				quand = 2;
			}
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
		Outils.titre(Outils.nom(p), "Tu es tombé", "Les autres continuent", "#b9c3dc");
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
		} else Outils.annoncer(Outils.texte(modele.nom + " a gagné. De retour dans 10 minutes.", "#b9c3dc"));
		for (ServerPlayer p : reste) {
			quitter(p);
			if (!gagne) continue;
			Donnees.Joueur j = Donnees.de(p);
			j.boss++;
			// Le matériau du boss : sûr une fois par jour, une chance sur quatre ensuite. Le Roi des Os en donne quatre, plus communs.
			boolean premiere = !Outils.jour().equals(j.bossJour.put(modele.id, Outils.jour()));
			int k = premiere || hasard.nextInt(4) == 0 ? modele.id.equals("roi_os") ? 4 : 1 : 0;
			if (k > 0) Machines.donner(p, new net.minecraft.world.item.ItemStack(Materiaux.objet(modele.butin), Metiers.pilleur(p) ? k * 2 : k));
			Economie.travailler(p, Metiers.CHASSEUR, 100);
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
		Outils.run("execute in " + Arene.DIM + " run kill @e[tag=cabane_sbire]");
		if (!gagne) Outils.run("execute in " + Arene.DIM + " run kill " + MOI);
		Outils.run("execute in " + Arene.DIM + " positioned " + cx() + " " + Arene.SOL + " " + CZ + " run kill @e[type=item,distance=..60]");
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
		com.google.gson.JsonArray l = new com.google.gson.JsonArray();
		for (Modele m : MODELES) {
			JsonObject x = new JsonObject();
			String jour = Donnees.de(p).bossJour.get(m.id);
			x.addProperty("id", m.id);
			x.addProperty("nom", m.nom);
			x.addProperty("butin", m.butin);
			x.addProperty("couleur", m.couleur);
			x.addProperty("vaincu", jour != null);
			x.addProperty("jour", Outils.jour().equals(jour));
			l.add(x);
		}
		o.add("liste", l);
		o.addProperty("cristaux", Machines.compter(p, Materiaux.objet("cristal_araignee")));
	}
}
