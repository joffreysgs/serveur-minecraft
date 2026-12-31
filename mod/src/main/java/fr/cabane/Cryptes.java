package fr.cabane;

import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

/** Les Cryptes : cinq salles, une équipe de 1 à 4, chacune dans sa propre copie. On y perd des vies, jamais ses objets. */
final class Cryptes {
	record Niveau(String id, String nom, double vie, double degats, int pieces, String metal, int bruts, String couleur) {}

	static final List<Niveau> NIVEAUX = List.of(new Niveau("facile", "Facile", 1, 1, 300, "ambrine", 8, "#8fc255"), new Niveau("normal", "Normal", 1.8, 1.6, 700, "givrine", 5, "#f2b84b"), new Niveau("cauchemar", "Cauchemar", 3, 2.4, 1500, "astrium", 3, "#d5573f"));

	/** Coins de chaque salle, point de retour quand on y tombe, et grille qui ferme la suivante, comptés depuis le centre du hall. */
	private record Salle(String nom, int x, int z, int r, double rx, double rz, int yaw, int[] grille) {}
	private static final Salle[] SALLES = {
		new Salle("Le hall", 0, 0, 8, 0.5, 5.5, 180, new int[] {8, -1, 8, 1}), new Salle("Le nid", 21, 0, 8, 11.5, 0.5, -90, new int[] {20, -8, 22, -8}), new Salle("Le pont de lave", 21, -21, 8, 21.5, -9.5, 180, new int[] {29, -22, 29, -20}),
		new Salle("La crypte gelée", 42, -21, 8, 31.5, -20.5, -90, new int[] {41, -29, 43, -29}), new Salle("Le trône", 45, -48, 13, 42.5, -31.5, 180, null)};
	private static final int[][] NIDS = {{17, -4}, {25, -3}, {20, 4}};
	private static final int PLACES = 4, MAX = 4, VIES = 3, DUREE = 30 * 60, Z = 4000, Y = Arene.SOL;
	private static final Random hasard = new Random();

	private static final class Equipe {
		int place, salle = -1, temps = 30, depuis, vague;
		Niveau niveau;
		boolean partie, finie;
		String chef, boss;
		final Map<ServerPlayer, Integer> vies = new LinkedHashMap<>();
		final Map<BlockPos, Integer> nids = new HashMap<>();

		int cx() { return place * 300; }

		AABB zone() { return new AABB(cx() - 10, Y - 4, Z - 64, cx() + 62, Y + 16, Z + 10); }

		String tous() { return "@a[tag=cabane_crypte" + place + "]"; }
	}

	private static final List<Equipe> equipes = new ArrayList<>();
	private static final Set<Integer> baties = new HashSet<>();

	static void vider() { equipes.clear(); baties.clear(); }

	private static Equipe de(ServerPlayer p) {
		for (Equipe e : equipes) if (e.vies.containsKey(p)) return e;
		return null;
	}

	static boolean occupe(ServerPlayer p) { Equipe e = de(p); return e != null && e.partie; }

	private static Equipe appel() {
		for (Equipe e : equipes) if (!e.partie) return e;
		return null;
	}

	/** Une demande : « facile », « normal », « cauchemar » pour former une équipe, « rejoindre », « partir » ou « quitter ». */
	static void demander(ServerPlayer p, String quoi) {
		Equipe e = de(p);
		if (quoi.equals("quitter")) {
			if (e == null) return;
			if (e.partie) sortir(e, p, "Tu quittes les Cryptes", ""); else { e.vies.remove(p); if (e.vies.isEmpty()) equipes.remove(e); Outils.dire(p, "Tu quittes l'équipe."); }
			return;
		}
		if (quoi.equals("partir")) { if (e != null && !e.partie && e.chef.equals(Outils.nom(p))) e.temps = 1; return; }
		if (e != null || !Lieux.libre(p, true)) return;
		if (Zone.enCombat(p)) { Outils.refuser(p, "Tu es en plein combat."); return; }
		Equipe a = appel();
		if (quoi.equals("rejoindre")) {
			if (a == null) { Outils.refuser(p, "Aucune équipe ne se prépare."); return; }
			if (a.vies.size() >= MAX) { Outils.refuser(p, "Cette équipe est complète."); return; }
			a.vies.put(p, VIES);
			for (ServerPlayer x : a.vies.keySet()) Outils.dire(x, Outils.nom(p) + " rejoint l'équipe des Cryptes.");
			return;
		}
		Niveau n = null;
		for (Niveau x : NIVEAUX) if (x.id.equals(quoi)) n = x;
		if (n == null) return;
		if (a != null) { Outils.refuser(p, "L'équipe de " + a.chef + " se prépare déjà. Rejoins-la, ou attends son départ."); return; }
		int place = 0;
		while (prise(place)) place++;
		if (place >= PLACES) { Outils.refuser(p, "Toutes les Cryptes sont occupées. Réessaie dans quelques minutes."); return; }
		Equipe neuve = new Equipe();
		neuve.place = place;
		neuve.niveau = n;
		neuve.chef = Outils.nom(p);
		neuve.vies.put(p, VIES);
		equipes.add(neuve);
		Outils.annoncer(Outils.texte(neuve.chef + " part dans les Cryptes en " + n.nom + ". Départ dans 30 secondes.", n.couleur).append(Outils.bouton("Rejoindre", "/cryptes rejoindre")));
	}

	private static boolean prise(int n) {
		for (Equipe e : equipes) if (e.place == n) return true;
		return false;
	}

	private static void run(String s) { Outils.run("execute in " + Arene.DIM + " run " + s); }

	private static void grille(Equipe e, int salle, String bloc) {
		int[] g = SALLES[salle].grille;
		if (g != null) run("fill " + (e.cx() + g[0]) + " " + (Y + 1) + " " + (Z + g[1]) + " " + (e.cx() + g[2]) + " " + (Y + 4) + " " + (Z + g[3]) + " minecraft:" + bloc);
	}

	private static void commencer(Equipe e) {
		e.vies.keySet().removeIf(p -> p.hasDisconnected() || !Lieux.libre(p, false));
		if (e.vies.isEmpty()) { equipes.remove(e); return; }
		ServerLevel l = Arene.monde();
		for (int x = (e.cx() - 12) >> 4; x <= (e.cx() + 64) >> 4; x++) for (int z = (Z - 66) >> 4; z <= (Z + 12) >> 4; z++) l.getChunk(x, z);
		if (baties.add(e.place)) Construction.poser(l, "crypte", e.cx(), Y, Z);
		nettoyer(e);
		for (int i = 0; i < 4; i++) grille(e, i, "iron_bars");
		for (int[] n : NIDS) {
			BlockPos b = new BlockPos(e.cx() + n[0], Y + 1, Z + n[1]);
			run("setblock " + b.getX() + " " + b.getY() + " " + b.getZ() + " minecraft:spawner");
			e.nids.put(b, 4);
		}
		e.partie = true;
		e.temps = DUREE;
		e.salle = 0;
		for (ServerPlayer p : e.vies.keySet()) {
			Arene.entrer(p, false);
			Outils.run("tag " + Outils.nom(p) + " add cabane_crypte" + e.place);
			revenir(e, p);
		}
		Outils.titre(e.tous(), "Les Cryptes", e.niveau.nom + ", " + VIES + " vies chacun", e.niveau.couleur);
		Outils.son(e.tous(), "ambient.cave");
		e.depuis = -3;
	}

	private static void nettoyer(Equipe e) {
		for (Mob m : Arene.monde().getEntitiesOfClass(Mob.class, e.zone(), m -> true)) m.discard();
		run("bossbar remove cabane:crypte" + e.place);
		e.boss = null;
	}

	private static void revenir(Equipe e, ServerPlayer p) {
		Salle s = SALLES[Math.max(0, e.salle)];
		run(String.format(Locale.ROOT, "tp %s %.1f %d %.1f %d 0", Outils.nom(p), e.cx() + s.rx, Y + 1, Z + s.rz, s.yaw));
	}

	private static List<Mob> monstres(Equipe e) { return Arene.monde().getEntitiesOfClass(Mob.class, e.zone(), LivingEntity::isAlive); }

	static void seconde() {
		for (Equipe e : new ArrayList<>(equipes)) {
			e.temps--;
			if (!e.partie) { if (e.temps <= 0) commencer(e); continue; }
			if (e.vies.isEmpty()) { finir(e, false); continue; }
			if (e.temps <= 0) { finir(e, false); continue; }
			e.depuis++;
			for (Map.Entry<ServerPlayer, Integer> x : new ArrayList<>(e.vies.entrySet())) {
				ServerPlayer p = x.getKey();
				Outils.run("title " + Outils.nom(p) + " actionbar " + Outils.json(SALLES[e.salle].nom + ", salle " + (e.salle + 1) + " sur 5. Vies : " + x.getValue() + ". Encore " + (e.temps / 60 + 1) + " min", "#d9c6a3"));
				// Hors de la Crypte ou dans la lave du pont : retour au début de la salle.
				if (!e.zone().contains(p.position())) revenir(e, p);
				else if (e.salle == 2 && p.getY() < Y + 0.95 && p.getZ() < Z - 13 && p.getX() < e.cx() + 29) { p.clearFire(); revenir(e, p); Outils.run("damage " + Outils.nom(p) + " 6 minecraft:generic"); }
			}
			if (e.boss != null) run("execute store result bossbar cabane:crypte" + e.place + " value run data get entity @e[tag=cabane_gardien" + e.place + ",limit=1] Health");
			salle(e);
		}
	}

	private static void salle(Equipe e) {
		boolean fini = false;
		int n = e.vies.size();
		List<Mob> m = monstres(e);
		switch (e.salle) {
			case 0 -> {
				if (e.depuis == 0 || e.vague == 1 && m.isEmpty() && e.depuis > 3) {
					for (int i = 0; i < 3 + 2 * n; i++) monstre(e, i % 2 == 0 ? "zombie" : "skeleton", hasard.nextInt(11) - 5, hasard.nextInt(6) - 6);
					e.vague++;
					e.depuis = 1;
				} else fini = e.vague == 2 && m.isEmpty() && e.depuis > 3;
			}
			case 1 -> {
				if (e.depuis % 5 == 1 && m.size() < 4 + 3 * n) for (BlockPos b : e.nids.keySet()) {
					run("particle minecraft:flame " + b.getX() + ".5 " + (b.getY() + 1) + " " + b.getZ() + ".5 0.4 0.4 0.4 0.02 20");
					monstre(e, hasard.nextInt(3) == 0 ? "cave_spider" : "spider", b.getX() - e.cx() + 1, b.getZ() - Z + 1);
				}
				if (e.depuis == 1) for (ServerPlayer p : e.vies.keySet()) Outils.dire(p, "Frappe quatre fois chaque générateur pour le casser.");
				fini = e.nids.isEmpty() && m.isEmpty();
			}
			case 2 -> {
				for (ServerPlayer p : e.vies.keySet()) if (p.getX() > e.cx() + 26 && p.getZ() < Z - 19 && p.getZ() > Z - 23 && p.onGround()) fini = true;
			}
			case 3 -> {
				if (e.depuis == 1) {
					gardien(e, "Le Gardien gelé", "husk", 1.8, 145, 7, 0.27, 42, -24, "mainhand:{id:\"minecraft:diamond_sword\",count:1},head:{id:\"minecraft:diamond_helmet\",count:1},chest:{id:\"minecraft:diamond_chestplate\",count:1}", "blue", "#6fc3d8");
					for (int i = 0; i < 1 + n; i++) monstre(e, "stray", 38 + i * 2, -26);
				}
				fini = e.depuis > 4 && m.isEmpty();
			}
			default -> trone(e, m, n);
		}
		if (!fini) return;
		if (e.boss != null) { run("bossbar remove cabane:crypte" + e.place); e.boss = null; }
		grille(e, e.salle, "air");
		e.salle++;
		e.vague = 0;
		e.depuis = 0;
		// Souffler un peu entre deux salles.
		Outils.run("effect give " + e.tous() + " minecraft:regeneration 6 1 true");
		Outils.titre(e.tous(), SALLES[e.salle].nom, "La grille est ouverte", "#8fc255");
		Outils.son(e.tous(), "block.iron_door.open");
	}

	private static void trone(Equipe e, List<Mob> m, int n) {
		// Le boss attend que quelqu'un entre.
		if (e.vague == 0) {
			for (ServerPlayer p : e.vies.keySet()) if (p.getZ() < Z - 38) e.vague = 1;
			if (e.vague == 1) {
				e.depuis = 1;
				gardien(e, "Le Seigneur des Cryptes", "piglin_brute", 2, 310, 9, 0.31, 45, -54, "mainhand:{id:\"minecraft:golden_axe\",count:1},head:{id:\"minecraft:golden_helmet\",count:1}", "red", "#d5573f");
				Outils.son(e.tous(), "entity.wither.spawn");
			}
			return;
		}
		LivingEntity b = null;
		for (Mob x : m) if (x.getMaxHealth() > 200) b = x;
		if (b == null) { if (e.depuis > 3) finir(e, true); return; }
		int palier = b.getHealth() < b.getMaxHealth() / 3 ? 3 : b.getHealth() < b.getMaxHealth() * 2 / 3 ? 2 : 1;
		if (palier > e.vague) {
			e.vague = palier;
			Outils.titre(e.tous(), "", palier == 3 ? "Il enrage" : "Il appelle ses gardes", "#d5573f");
			for (int i = 0; i < 1 + n; i++) monstre(e, "wither_skeleton", 40 + i * 2, -44);
			if (palier == 3) run("effect give @e[tag=cabane_gardien" + e.place + "] minecraft:speed infinite 0 true");
		}
		if (e.depuis % 8 == 0) {
			String ou = "execute as @e[tag=cabane_gardien" + e.place + ",limit=1] at @s run ";
			run(ou + "particle minecraft:explosion ~ ~1 ~ 3 0.3 3 0 20 force");
			run(ou + "playsound minecraft:entity.generic.explode hostile @a ~ ~ ~ 1 0.6");
			run(ou + "execute as " + e.tous().replace("]", ",distance=..6]") + " run damage @s " + Math.round(5 * e.niveau.degats) + " minecraft:mob_attack by @e[tag=cabane_gardien" + e.place + ",limit=1]");
			run(ou + "effect give " + e.tous().replace("]", ",distance=..6]") + " minecraft:levitation 1 5 true");
		}
	}

	private static String attribut(String nom, double v) { return String.format(Locale.ROOT, "{id:\"minecraft:%s\",base:%.2fd}", nom, v); }

	private static final Map<String, double[]> MONSTRES = Map.of("zombie", new double[] {20, 3, 0.24}, "skeleton", new double[] {18, 2, 0.25}, "spider", new double[] {14, 2, 0.3}, "cave_spider", new double[] {10, 2, 0.3}, "stray", new double[] {20, 2, 0.25}, "wither_skeleton", new double[] {22, 4, 0.26});

	private static void monstre(Equipe e, String type, int x, int z) {
		double[] v = MONSTRES.get(type);
		String arme = type.equals("skeleton") || type.equals("stray") ? "mainhand:{id:\"minecraft:bow\",count:1,components:{\"minecraft:enchantments\":{\"minecraft:power\":" + (1 + NIVEAUX.indexOf(e.niveau)) + "}}}," : type.equals("wither_skeleton") ? "mainhand:{id:\"minecraft:stone_sword\",count:1}," : "";
		run("summon minecraft:" + type + " " + (e.cx() + x) + ".5 " + (Y + 1) + " " + (Z + z) + ".5 {PersistenceRequired:1b,DeathLootTable:\"minecraft:empty\",equipment:{" + arme + "head:{id:\"minecraft:iron_helmet\",count:1}},drop_chances:{mainhand:0f,head:0f},Health:" + (int) (v[0] * e.niveau.vie) + "f,attributes:["
			+ attribut("max_health", v[0] * e.niveau.vie) + "," + attribut("attack_damage", v[1] * e.niveau.degats) + "," + attribut("movement_speed", v[2]) + "," + attribut("follow_range", 40) + "]}");
	}

	private static void gardien(Equipe e, String nom, String type, double taille, int vie, double degats, double vitesse, int x, int z, String equipement, String barre, String couleur) {
		int pv = (int) Math.min(1000, vie * e.niveau.vie * (1 + 0.45 * (e.vies.size() - 1)));
		e.boss = nom;
		run("summon minecraft:" + type + " " + (e.cx() + x) + ".5 " + (Y + 1) + " " + (Z + z) + ".5 {Tags:[\"cabane_gardien" + e.place + "\"],PersistenceRequired:1b,IsImmuneToZombification:1b,DeathLootTable:\"minecraft:empty\",CustomName:" + Outils.json(nom, couleur) + ",equipment:{" + equipement
			+ "},drop_chances:{mainhand:0f,head:0f,chest:0f},Health:" + pv + "f,attributes:[" + attribut("max_health", pv) + "," + attribut("scale", taille) + "," + attribut("attack_damage", degats * e.niveau.degats) + "," + attribut("movement_speed", vitesse) + "," + attribut("follow_range", 50) + "," + attribut("knockback_resistance", 0.8) + "," + attribut("step_height", 1.5) + "]}");
		String id = "cabane:crypte" + e.place;
		run("bossbar add " + id + " " + Outils.json(nom, couleur));
		run("bossbar set " + id + " max " + pv);
		run("bossbar set " + id + " color " + barre);
		run("bossbar set " + id + " players " + e.tous());
		Outils.titre(e.tous(), nom, "", couleur);
	}

	/** Coup porté à un bloc : rend vrai si c'était un générateur des Cryptes. */
	static boolean frapper(ServerPlayer p, BlockPos pos) {
		Equipe e = de(p);
		if (e == null || !e.partie || !e.nids.containsKey(pos)) return false;
		int reste = e.nids.merge(pos, -1, Integer::sum);
		String ou = pos.getX() + " " + pos.getY() + " " + pos.getZ();
		run("particle minecraft:crit " + ou + " 0.6 0.6 0.6 0.1 15");
		Outils.son(Outils.nom(p), "block.anvil.land");
		if (reste <= 0) {
			e.nids.remove(pos);
			Arene.monde().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
			for (ServerPlayer x : e.vies.keySet()) Outils.dire(x, e.nids.isEmpty() ? "Plus de générateur. Finis les araignées." : "Générateur cassé. Encore " + e.nids.size() + ".");
		}
		return true;
	}

	/** Le joueur devait mourir : il perd une vie et repart du début de la salle. */
	static void tomber(ServerPlayer p) {
		Equipe e = de(p);
		if (e == null) return;
		int v = e.vies.merge(p, -1, Integer::sum);
		if (v <= 0) { sortir(e, p, "Plus de vie", e.vies.size() > 1 ? "Les autres continuent" : ""); return; }
		Arene.soigner(p);
		Outils.run("effect clear " + Outils.nom(p));
		Outils.run("effect give " + Outils.nom(p) + " minecraft:resistance 3 4 true");
		revenir(e, p);
		Outils.titre(Outils.nom(p), "", v == 1 ? "Dernière vie" : "Encore " + v + " vies", "#ffb59e");
	}

	private static void sortir(Equipe e, ServerPlayer p, String titre, String sous) {
		e.vies.remove(p);
		Outils.run("tag " + Outils.nom(p) + " remove cabane_crypte" + e.place);
		Arene.sortir(p);
		Outils.titre(Outils.nom(p), titre, sous, "#d9c6a3");
		if (e.vies.isEmpty()) finir(e, false);
	}

	private static void finir(Equipe e, boolean gagne) {
		if (!equipes.remove(e)) return;
		List<ServerPlayer> reste = new ArrayList<>(e.vies.keySet());
		nettoyer(e);
		if (gagne) {
			StringBuilder noms = new StringBuilder();
			for (ServerPlayer p : reste) noms.append(noms.isEmpty() ? "" : ", ").append(Outils.nom(p));
			Outils.annoncer(Outils.texte("Cryptes finies en " + e.niveau.nom + " : " + noms + ", en " + ((DUREE - e.temps) / 60 + 1) + " min.", e.niveau.couleur));
		}
		for (ServerPlayer p : reste) {
			Outils.run("tag " + Outils.nom(p) + " remove cabane_crypte" + e.place);
			Arene.sortir(p);
			if (!gagne) { Outils.titre(Outils.nom(p), "Temps écoulé", "", "#d9c6a3"); continue; }
			Donnees.Joueur j = Donnees.de(p);
			boolean premiere = !Outils.jour().equals(j.cryptes.put(e.niveau.id, Outils.jour()));
			j.cryptesFinies++;
			Economie.fait(p, "crypte");
			int pieces = premiere ? e.niveau.pieces : e.niveau.pieces / 3;
			Economie.gagner(p, pieces);
			Machines.donner(p, new ItemStack(Materiaux.objet("brut_" + e.niveau.metal), (premiere ? e.niveau.bruts + hasard.nextInt(3) : 1) * (Metiers.pilleur(p) ? 2 : 1)));
			String n = Outils.nom(p);
			if (premiere && !e.niveau.id.equals("facile")) {
				String[] livres = {"protection:4", "sharpness:4", "efficiency:4", "unbreaking:3", "fortune:3", "mending:1", "feather_falling:4", "looting:3"};
				String[] l = livres[hasard.nextInt(livres.length)].split(":");
				Outils.run("give " + n + " minecraft:enchanted_book[stored_enchantments={\"minecraft:" + l[0] + "\":" + l[1] + "}]");
			}
			if (premiere && e.niveau.id.equals("cauchemar")) Outils.run("give " + n + " minecraft:wither_skeleton_skull[custom_name=" + Outils.json("Trophée des Cryptes", "#d5573f") + "]");
			Outils.titre(n, "Cryptes vaincues", Outils.nombre(pieces) + " pièces et du butin", "#8fc255");
			if (!premiere) Outils.dire(p, "Butin réduit : tu as déjà fini ce niveau aujourd'hui.");
		}
		Donnees.sauver();
	}

	static void depart(ServerPlayer p) {
		Equipe e = de(p);
		if (e == null) return;
		if (e.partie) sortir(e, p, "", ""); else { e.vies.remove(p); if (e.vies.isEmpty()) equipes.remove(e); }
	}

	static void remplir(ServerPlayer p, JsonObject o) {
		Equipe e = de(p), a = appel();
		Donnees.Joueur j = Donnees.de(p);
		o.addProperty("dedans", e != null && e.partie);
		o.addProperty("inscrit", e != null && !e.partie);
		o.addProperty("chef", a == null ? "" : a.chef);
		o.addProperty("niveau", a == null ? "" : a.niveau.nom);
		o.addProperty("equipe", a == null ? 0 : a.vies.size());
		o.addProperty("temps", a == null ? 0 : a.temps);
		o.addProperty("finies", j.cryptesFinies);
		JsonObject f = new JsonObject();
		for (Niveau n : NIVEAUX) f.addProperty(n.id, Outils.jour().equals(j.cryptes.get(n.id)));
		o.add("faites", f);
	}
}
