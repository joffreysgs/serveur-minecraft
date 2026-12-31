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

	static final List<Niveau> NIVEAUX = List.of(new Niveau("facile", "Facile", 1, 1, 300, "ambrine", 8, "#8fc255"), new Niveau("normal", "Normal", 1.8, 1.6, 700, "givrine", 5, "#ffb84a"), new Niveau("cauchemar", "Cauchemar", 3, 2.4, 1500, "astrium", 3, "#d5573f"));

	/** Regard au retour dans la salle, et boîte où se ferme la grille vers la suivante. Les autres repères sont dans Places. */
	private record Salle(String nom, int yaw, int[] grille) {}
	private static final Salle[] SALLES = {
		new Salle("Le hall des gardes", 180, new int[] {-2, -2, -16, 2, 6, -16}), new Salle("Le nid de cristal", 180, new int[] {14, -7, -38, 14, 0, -34}), new Salle("Le pont de lave", -90, new int[] {40, -8, -47, 44, 0, -47}),
		new Salle("La crypte gelée", 180, new int[] {28, -14, -76, 28, -6, -72}), new Salle("La salle du trône", 90, null)};
	private static final int PLACES = 4, MAX = 4, VIES = 3, DUREE = 30 * 60, Z = 4000, Y = Arene.SOL - 1;
	private static final Random hasard = new Random();

	private static final class Equipe {
		int place, salle = -1, temps = 30, depuis, vague;
		Niveau niveau;
		boolean partie, releve;
		String chef, boss;
		final Map<ServerPlayer, Integer> vies = new LinkedHashMap<>();
		final Map<BlockPos, Integer> nids = new HashMap<>();

		int cx() { return place * 300; }

		AABB zone() { return new AABB(cx() - 22, Y - 24, Z - 94, cx() + 59, Y + 16, Z + 18); }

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

	private static void grille(Equipe e, int salle, boolean ferme) {
		int[] g = SALLES[salle].grille;
		if (g != null) run("fill " + (e.cx() + g[0]) + " " + (Y + g[1]) + " " + (Z + g[2]) + " " + (e.cx() + g[3]) + " " + (Y + g[4]) + " " + (Z + g[5]) + (ferme ? " minecraft:iron_bars replace minecraft:air" : " minecraft:air replace minecraft:iron_bars"));
	}

	private static void commencer(Equipe e) {
		e.vies.keySet().removeIf(p -> p.hasDisconnected() || !Lieux.libre(p, false));
		if (e.vies.isEmpty()) { equipes.remove(e); return; }
		ServerLevel l = Arene.monde();
		for (int x = (e.cx() - 24) >> 4; x <= (e.cx() + 60) >> 4; x++) for (int z = (Z - 96) >> 4; z <= (Z + 20) >> 4; z++) l.getChunk(x, z);
		if (baties.add(e.place)) Construction.poser(l, "crypte", e.cx(), Y, Z);
		nettoyer(e);
		for (int i = 0; i < 4; i++) grille(e, i, true);
		for (int[] n : Places.NIDS) {
			BlockPos b = new BlockPos(e.cx() + n[0], Y + n[1], Z + n[2]);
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
		e.boss = null;
	}

	private static void revenir(Equipe e, ServerPlayer p) {
		int n = Math.max(0, e.salle), t[] = Places.RETOURS[n];
		run("tp " + Outils.nom(p) + " " + (e.cx() + t[0]) + ".5 " + (Y + t[1]) + " " + (Z + t[2]) + ".5 " + SALLES[n].yaw + " 0");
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
				Outils.run("title " + Outils.nom(p) + " actionbar " + Outils.json(SALLES[e.salle].nom + ", salle " + (e.salle + 1) + " sur 5. Vies : " + x.getValue() + ". Encore " + (e.temps / 60 + 1) + " min", "#b9c3dc"));
				// Hors de la Crypte ou dans la lave du pont : retour au début de la salle.
				if (!e.zone().contains(p.position())) revenir(e, p);
				else if (e.salle == 2 && p.getY() < Y - 7.3 && p.getZ() > Z - 46 && p.getX() > e.cx() + 19) { p.clearFire(); revenir(e, p); Outils.run("damage " + Outils.nom(p) + " 6 minecraft:generic"); }
			}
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
					for (int i = 0; i < 2 + n; i++) monstre(e, "garde", 0, i);
					if (e.vague == 0) for (ServerPlayer p : e.vies.keySet()) Outils.dire(p, "Leur bouclier pare devant : frappe les gardes dans le dos.");
					e.vague++;
					e.depuis = 1;
				} else fini = e.vague == 2 && m.isEmpty() && e.depuis > 3;
			}
			case 1 -> {
				if (e.depuis % 5 == 1 && m.size() < 3 + 2 * n) {
					int i = 0;
					for (BlockPos b : e.nids.keySet()) { run("particle minecraft:witch " + b.getX() + ".5 " + (b.getY() + 1) + " " + b.getZ() + ".5 0.4 0.4 0.4 0.02 20"); monstre(e, "araignee", 1, i++); }
				}
				if (e.depuis == 1) for (ServerPlayer p : e.vies.keySet()) Outils.dire(p, "Frappe quatre fois chaque nid pour le casser.");
				fini = e.nids.isEmpty() && m.isEmpty();
			}
			case 2 -> {
				if (e.depuis == 1) for (int i = 0; i < 2 + n; i++) monstre(e, "spectre", 2, i);
				for (ServerPlayer p : e.vies.keySet()) if (p.getX() > e.cx() + 38 && p.getZ() < Z - 40 && p.onGround()) fini = true;
			}
			case 3 -> {
				if (e.depuis == 1) {
					gardien(e, "Le Gardien gelé", "gardien", 190, 7, 3, "#8fe8ff");
					for (int i = 0; i < n; i++) monstre(e, "garde", 3, 1 + i);
				}
				fini = e.depuis > 4 && m.isEmpty();
			}
			default -> trone(e, m, n);
		}
		if (!fini) return;
		e.boss = null;
		grille(e, e.salle, false);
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
			for (ServerPlayer p : e.vies.keySet()) if (p.getX() < e.cx() + 11 && p.getY() < Y - 14) e.vague = 1;
			if (e.vague == 1) {
				e.depuis = 1;
				gardien(e, "Le Seigneur des Cryptes", "seigneur", 400, 9, 4, "#b26bff");
				Outils.son(e.tous(), "entity.wither.spawn");
			}
			return;
		}
		LivingEntity b = null;
		for (Mob x : m) if (x.entityTags().contains("cabane_gardien" + e.place)) b = x;
		if (b == null) {
			if (e.depuis <= 3) return;
			// Il se relève une fois, avec un tiers de sa vie.
			if (e.releve) { finir(e, true); return; }
			e.releve = true;
			e.depuis = 1;
			gardien(e, "Le Seigneur des Cryptes", "seigneur", 135, 11, 4, "#b26bff");
			Outils.titre(e.tous(), "", "Il se relève", "#b26bff");
			Outils.son(e.tous(), "entity.wither.spawn");
			return;
		}
		int palier = b.getHealth() < b.getMaxHealth() / 3 ? 3 : b.getHealth() < b.getMaxHealth() * 2 / 3 ? 2 : 1;
		if (palier > e.vague) {
			e.vague = palier;
			Outils.titre(e.tous(), "", palier == 3 ? "Il enrage" : "Il appelle ses gardes", "#d5573f");
			for (int i = 0; i < 1 + n; i++) monstre(e, "garde", 4, 1 + i);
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

	private static final Map<String, double[]> MONSTRES = Map.of("garde", new double[] {24, 4, 0.25}, "araignee", new double[] {16, 3, 0.3}, "spectre", new double[] {18, 4, 0.27});

	/** Le n-ième point d'apparition d'une salle, dans le repère du monde. */
	private static String place(Equipe e, int salle, int n) {
		int[] a = Places.APPARITIONS[salle][n % Places.APPARITIONS[salle].length];
		return (e.cx() + a[0]) + ".5 " + (Y + a[1]) + " " + (Z + a[2]) + ".5";
	}

	private static void monstre(Equipe e, String type, int salle, int n) {
		double[] v = MONSTRES.get(type);
		run("summon cabane:" + type + " " + place(e, salle, n) + " {PersistenceRequired:1b,Tags:[\"cabane_monstre\"],Health:" + (int) (v[0] * e.niveau.vie) + "f,attributes:["
			+ attribut("max_health", v[0] * e.niveau.vie) + "," + attribut("attack_damage", v[1] * e.niveau.degats) + "," + attribut("movement_speed", v[2]) + "," + attribut("follow_range", 40) + "]}");
	}

	private static void gardien(Equipe e, String nom, String type, int vie, double degats, int salle, String couleur) {
		int pv = (int) Math.min(1000, vie * e.niveau.vie * (1 + 0.45 * (e.vies.size() - 1)));
		e.boss = nom;
		run("summon cabane:" + type + " " + place(e, salle, 0) + " {Tags:[\"cabane_gardien" + e.place + "\"],PersistenceRequired:1b,CustomName:" + Outils.json(nom, couleur) + ",Health:" + pv + "f,attributes:[" + attribut("max_health", pv) + "," + attribut("attack_damage", degats * e.niveau.degats) + "," + attribut("follow_range", 50) + "," + attribut("knockback_resistance", 0.8) + "]}");
		Outils.titre(e.tous(), nom, "", couleur);
	}

	private static final Map<String, String> BUTIN = Map.of("garde", "plaque_garde", "araignee", "cristal_araignee", "spectre", "flamme_spectre");

	/** Vrai si le coup vient de derrière. */
	static boolean dansLeDos(LivingEntity e, net.minecraft.world.entity.Entity qui) {
		net.minecraft.world.phys.Vec3 v = qui.position().subtract(e.position());
		double a = Math.toRadians(e.yBodyRot);
		return v.x * -Math.sin(a) + v.z * Math.cos(a) < 0;
	}

	/** Un monstre ou un boss des Cryptes tombe : son matériau va droit dans le sac. */
	static void tue(ServerPlayer p, LivingEntity m) {
		Equipe e = de(p);
		if (e == null || !e.partie) return;
		String n = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(m.getType()).getPath();
		if (n.equals("gardien") || n.equals("seigneur") && e.releve) {
			for (ServerPlayer x : e.vies.keySet()) {
				Donnees.Joueur j = Donnees.de(x);
				boolean premiere = !Outils.jour().equals(j.bossJour.put(n, Outils.jour()));
				if (premiere || hasard.nextInt(4) == 0) Machines.donner(x, new ItemStack(Materiaux.objet(n.equals("gardien") ? "eclat_gele" : "ame_seigneur"), Metiers.pilleur(x) ? 2 : 1));
				Economie.travailler(x, Metiers.CHASSEUR, 100);
			}
			return;
		}
		if (!BUTIN.containsKey(n)) return;
		Economie.travailler(p, Metiers.CHASSEUR, 6);
		double chance = n.equals("araignee") ? .5 : n.equals("garde") && !dansLeDos(m, p) ? .12 : .34;
		if (hasard.nextDouble() < chance * (Metiers.depeceur(p) ? 1.5 : 1)) Machines.donner(p, new ItemStack(Materiaux.objet(BUTIN.get(n))));
	}

	/** Coup porté à un bloc : rend vrai si c'était un nid des Cryptes. */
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
			for (ServerPlayer x : e.vies.keySet()) Outils.dire(x, e.nids.isEmpty() ? "Plus de nid. Finis les araignées." : "Nid cassé. Encore " + e.nids.size() + ".");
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
		Outils.titre(Outils.nom(p), titre, sous, "#b9c3dc");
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
			if (!gagne) { Outils.titre(Outils.nom(p), "Temps écoulé", "", "#b9c3dc"); continue; }
			Donnees.Joueur j = Donnees.de(p);
			boolean premiere = !Outils.jour().equals(j.cryptes.put(e.niveau.id, Outils.jour()));
			j.cryptesFinies++;
			Economie.fait(p, "crypte");
			int pieces = premiere ? e.niveau.pieces : e.niveau.pieces / 3;
			Economie.gagner(p, pieces);
			Machines.donner(p, new ItemStack(Materiaux.objet("brut_" + e.niveau.metal), premiere ? e.niveau.bruts + hasard.nextInt(3) : 1));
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
