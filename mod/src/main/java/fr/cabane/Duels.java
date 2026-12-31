package fr.cabane;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;

/** Combats à deux, avec mise et équipement prêté. Personne n'y perd ses objets. */
final class Duels {
	record Demande(UUID de, String kit, int mise, long fin) {}

	static final class Duel {
		ServerPlayer a, b;
		int arene, mise, attente = 5, temps = 300;
		String kit;
	}

	static final Map<String, String> KITS = Map.of("chevalier", "Chevalier", "archer", "Archer", "berserker", "Berserker", "perso", "Mon équipement");
	static final int[] MISES = {0, 50, 200, 1000};
	private static final int R = 18;
	private static final String[][] DECORS = {
		{"grass_block", "moss_block", "stripped_oak_log", "lantern"}, {"nether_bricks", "magma_block", "polished_blackstone_bricks", "glowstone"},
		{"packed_ice", "blue_ice", "snow_block", "sea_lantern"}, {"sandstone", "cut_sandstone", "red_sandstone", "ochre_froglight"}};

	private static final Map<UUID, Demande> demandes = new HashMap<>();
	private static final List<Duel> duels = new ArrayList<>();
	private static final Set<Integer> baties = new HashSet<>();
	private static ServerPlayer enFile;
	private static String kitFile;

	static void vider() { demandes.clear(); duels.clear(); baties.clear(); enFile = null; }

	static Duel de(ServerPlayer p) {
		for (Duel d : duels) if (d.a == p || d.b == p) return d;
		return null;
	}

	static boolean occupe(ServerPlayer p) { return de(p) != null; }

	static void defier(ServerPlayer p, String nom, String kit, int mise) {
		ServerPlayer c = Outils.enLigne(nom);
		if (c == null || c == p) { Outils.refuser(p, "Ce joueur n'est pas en ligne."); return; }
		if (!KITS.containsKey(kit) || mise < 0 || mise > 100_000) return;
		if (!Lieux.libre(p, true)) return;
		if (Donnees.de(p).pieces < mise) { Outils.refuser(p, "Tu n'as pas assez de pièces pour cette mise."); return; }
		demandes.put(c.getUUID(), new Demande(p.getUUID(), kit, mise, System.currentTimeMillis() + 60_000));
		Outils.dire(p, "Défi envoyé à " + Outils.nom(c) + ". Il a une minute pour répondre.");
		c.sendSystemMessage(Outils.texte(Outils.nom(p) + " te défie en duel. Équipement : " + KITS.get(kit) + (mise > 0 ? ". Mise : " + mise + " pièces." : "."), "#f2b84b")
			.append(Outils.bouton("Accepter", "/duel accepter")).append(Outils.bouton("Refuser", "/duel refuser")));
		Outils.son(Outils.nom(c), "block.note_block.bell");
	}

	static void repondre(ServerPlayer p, boolean oui) {
		Demande d = demandes.remove(p.getUUID());
		ServerPlayer c = d == null ? null : Outils.serveur.getPlayerList().getPlayer(d.de);
		if (c == null || d.fin < System.currentTimeMillis()) { Outils.refuser(p, "Tu n'as pas de défi en attente."); return; }
		if (!oui) { Outils.dire(c, Outils.nom(p) + " refuse le duel."); return; }
		lancer(c, p, d.kit, d.mise);
	}

	static void file(ServerPlayer p, String kit) {
		if (!KITS.containsKey(kit)) return;
		if (enFile == p) { enFile = null; Outils.dire(p, "Tu quittes la file d'attente."); return; }
		if (!Lieux.libre(p, true)) return;
		if (enFile == null) {
			enFile = p;
			kitFile = kit;
			Outils.annoncer(Outils.texte(Outils.nom(p) + " cherche un adversaire en duel.", "#f2b84b").append(Outils.bouton("Relever", "/duel file")));
			return;
		}
		ServerPlayer c = enFile;
		enFile = null;
		lancer(c, p, kitFile, 0);
	}

	private static void lancer(ServerPlayer a, ServerPlayer b, String kit, int mise) {
		if (!Lieux.libre(a, true) || !Lieux.libre(b, true)) { Outils.refuser(a, "Le duel est annulé : l'un de vous est occupé."); Outils.refuser(b, "Le duel est annulé : l'un de vous est occupé."); return; }
		int n = 0;
		while (prise(n)) n++;
		if (n >= DECORS.length) { Outils.refuser(a, "Toutes les arènes sont prises."); Outils.refuser(b, "Toutes les arènes sont prises."); return; }
		if (Donnees.de(a).pieces < mise || Donnees.de(b).pieces < mise) { Outils.refuser(a, "L'un de vous n'a plus assez de pièces."); Outils.refuser(b, "L'un de vous n'a plus assez de pièces."); return; }
		if (enFile == a || enFile == b) enFile = null;
		Duel d = new Duel();
		d.a = a; d.b = b; d.arene = n; d.kit = kit; d.mise = mise;
		int cx = n * 200;
		if (baties.add(n)) Arene.batir(cx, 0, R, DECORS[n][0], DECORS[n][1], DECORS[n][2], DECORS[n][3]);
		for (ServerPlayer p : List.of(a, b)) Arene.entrer(p, !kit.equals("perso"));
		Economie.payer(a, mise);
		Economie.payer(b, mise);
		duels.add(d);
		Donnees.sauver();
		int i = 0;
		for (ServerPlayer p : List.of(a, b)) {
			int z = i == 0 ? -12 : 12;
			Outils.run("execute in " + Arene.DIM + " run tp " + Outils.nom(p) + " " + (cx + 0.5) + " " + Arene.SOL + " " + (z + 0.5) + " " + (i == 0 ? 0 : 180) + " 0");
			equiper(Outils.nom(p), kit);
			Outils.immobiliser(Outils.nom(p), true);
			i++;
		}
		Outils.annoncer(Outils.texte("Duel : " + Outils.nom(a) + " contre " + Outils.nom(b) + ".", "#d9c6a3"));
	}

	private static boolean prise(int n) {
		for (Duel d : duels) if (d.arene == n) return true;
		return false;
	}

	private static void equiper(String n, String kit) {
		switch (kit) {
			case "chevalier" -> {
				armure(n, "iron");
				Outils.run("item replace entity " + n + " weapon.offhand with minecraft:shield");
				donner(n, "iron_sword", "cooked_beef 8", "golden_apple 2");
			}
			case "archer" -> {
				armure(n, "chainmail");
				donner(n, "bow[enchantments={\"minecraft:power\":1}]", "stone_sword", "arrow 48", "cooked_beef 8", "golden_apple 1");
			}
			case "berserker" -> {
				Outils.run("item replace entity " + n + " armor.legs with minecraft:diamond_leggings");
				Outils.run("item replace entity " + n + " armor.feet with minecraft:diamond_boots");
				donner(n, "diamond_axe", "golden_apple 3", "cooked_beef 8");
			}
			default -> { }
		}
	}

	private static void armure(String n, String m) {
		String[][] p = {{"head", "helmet"}, {"chest", "chestplate"}, {"legs", "leggings"}, {"feet", "boots"}};
		for (String[] x : p) Outils.run("item replace entity " + n + " armor." + x[0] + " with minecraft:" + m + "_" + x[1]);
	}

	private static void donner(String n, String... objets) { for (String o : objets) Outils.run("give " + n + " minecraft:" + o); }

	/** Toutes les secondes. */
	static void seconde() {
		for (Duel d : new ArrayList<>(duels)) {
			String deux = "@a[name=" + Outils.nom(d.a) + "]", autre = "@a[name=" + Outils.nom(d.b) + "]";
			if (d.attente > 0) {
				d.attente--;
				for (String c : List.of(deux, autre)) {
					if (d.attente > 0) { Outils.titre(c, "" + d.attente, "Prépare-toi", "#f2b84b"); Outils.son(c, "block.note_block.hat"); }
					else { Outils.titre(c, "Combat !", "", "#d5573f"); Outils.son(c, "event.raid.horn"); }
				}
				if (d.attente == 0) { Outils.immobiliser(Outils.nom(d.a), false); Outils.immobiliser(Outils.nom(d.b), false); }
				continue;
			}
			if (--d.temps <= 0) finir(d, null);
		}
	}

	static void perdre(ServerPlayer p) {
		Duel d = de(p);
		if (d != null) finir(d, d.a == p ? d.b : d.a);
	}

	private static void finir(Duel d, ServerPlayer gagnant) {
		if (!duels.remove(d)) return;
		if (gagnant == null) {
			Economie.gagner(d.a, d.mise);
			Economie.gagner(d.b, d.mise);
			Outils.annoncer(Outils.texte("Match nul entre " + Outils.nom(d.a) + " et " + Outils.nom(d.b) + ".", "#d9c6a3"));
		} else {
			ServerPlayer perdant = gagnant == d.a ? d.b : d.a;
			Economie.gagner(gagnant, 2L * d.mise);
			Donnees.de(gagnant).victoires++;
			Donnees.de(perdant).defaites++;
			Outils.annoncer(Outils.texte(Outils.nom(gagnant) + " bat " + Outils.nom(perdant) + " en duel" + (d.mise > 0 ? " et gagne " + 2 * d.mise + " pièces." : "."), "#f2b84b"));
		}
		for (ServerPlayer p : List.of(d.a, d.b)) {
			Economie.fait(p, "duel");
			Arene.sortir(p);
			Outils.titre(Outils.nom(p), gagnant == null ? "Match nul" : p == gagnant ? "Victoire" : "Défaite", "", p == gagnant ? "#8fc255" : "#d9c6a3");
		}
	}

	static void depart(ServerPlayer p) {
		if (enFile == p) enFile = null;
		demandes.remove(p.getUUID());
		perdre(p);
	}

	static void remplir(ServerPlayer p, JsonObject o) {
		JsonArray adversaires = new JsonArray(), podium = new JsonArray();
		for (ServerPlayer c : Outils.serveur.getPlayerList().getPlayers()) {
			if (c == p) continue;
			JsonObject x = new JsonObject();
			x.addProperty("nom", Outils.nom(c));
			x.addProperty("libre", !occupe(c) && !Boss.occupe(c) && !Cryptes.occupe(c));
			x.addProperty("v", Donnees.de(c).victoires);
			x.addProperty("d", Donnees.de(c).defaites);
			adversaires.add(x);
		}
		Donnees.tout.joueurs.values().stream().filter(j -> j.victoires > 0).sorted(Comparator.comparingInt(j -> -j.victoires)).limit(5).forEach(j -> {
			JsonObject x = new JsonObject();
			x.addProperty("nom", j.nom);
			x.addProperty("v", j.victoires);
			podium.add(x);
		});
		Demande d = demandes.get(p.getUUID());
		o.add("adversaires", adversaires);
		o.add("podium", podium);
		o.addProperty("enFile", enFile == p);
		o.addProperty("fileOccupee", enFile != null && enFile != p);
		o.addProperty("defi", d != null && d.fin > System.currentTimeMillis());
		o.addProperty("v", Donnees.de(p).victoires);
		o.addProperty("d", Donnees.de(p).defaites);
	}
}
