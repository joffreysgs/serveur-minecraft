package fr.cabane;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Pièces, boutique, métiers, quêtes du jour et cadeau. */
final class Economie {
	/** Prix pour une unité. 0 = pas proposé. L'achat reste toujours bien au-dessus de la vente. */
	record Article(String objet, String nom, int achat, int vente) {}

	static final List<Article> BOUTIQUE = List.of(
		new Article("bread", "Pain", 6, 1), new Article("cooked_beef", "Steak", 10, 0), new Article("golden_apple", "Pomme dorée", 160, 0),
		new Article("torch", "Torche", 2, 0), new Article("oak_log", "Bûche de chêne", 10, 2), new Article("arrow", "Flèche", 4, 0),
		new Article("coal", "Charbon", 14, 3), new Article("iron_ingot", "Lingot de fer", 40, 8), new Article("gold_ingot", "Lingot d'or", 50, 10),
		new Article("redstone", "Redstone", 10, 2), new Article("lapis_lazuli", "Lapis-lazuli", 14, 3), new Article("diamond", "Diamant", 400, 60),
		new Article("cabane:lingot_ambrine", "Ambrine", 0, 15), new Article("cabane:lingot_givrine", "Givrine", 0, 45), new Article("cabane:lingot_braisite", "Braisite", 0, 70), new Article("cabane:lingot_astrium", "Astrium", 0, 120),
		new Article("wheat", "Blé", 0, 2), new Article("carrot", "Carotte", 0, 1), new Article("potato", "Patate", 0, 1),
		new Article("leather", "Cuir", 0, 4), new Article("string", "Ficelle", 0, 2), new Article("bone", "Os", 0, 2),
		new Article("gunpowder", "Poudre à canon", 25, 4), new Article("ender_pearl", "Perle de l'Ender", 70, 10), new Article("experience_bottle", "Fiole d'expérience", 30, 0),
		new Article("name_tag", "Étiquette", 120, 0), new Article("saddle", "Selle", 150, 0), new Article("spyglass", "Longue-vue", 80, 0), new Article("slime_ball", "Boule de slime", 30, 3), new Article("glass_bottle", "Fiole vide", 5, 0));
	static final int PLAFOND_VENTES = 2000; // par jour, sinon une ferme automatique rend les pièces inutiles

	static final String[] METIERS = {"Mineur", "Bûcheron", "Fermier", "Chasseur", "Forgeron", "Runiste"};

	record Quete(String fait, String texte, int cible, int gain) {}

	private static final List<Quete> QUETES = List.of(
		new Quete("pierre", "Casser 128 pierres", 128, 80), new Quete("minerai", "Miner 40 minerais", 40, 120), new Quete("fer", "Miner 16 minerais de fer", 16, 100),
		new Quete("diamant", "Trouver 3 diamants", 3, 200), new Quete("buche", "Couper 64 bûches", 64, 80), new Quete("recolte", "Récolter 64 plants mûrs", 64, 80),
		new Quete("monstre", "Battre 25 monstres", 25, 110), new Quete("creeper", "Battre 4 creepers", 4, 90), new Quete("squelette", "Battre 8 squelettes", 8, 80),
		new Quete("duel", "Jouer un duel", 1, 60), new Quete("boss", "Vaincre un boss", 1, 250), new Quete("forge", "Améliorer ou réparer 2 pièces", 2, 100), new Quete("crypte", "Finir les Cryptes", 1, 250));

	static final int NIVEAU_MAX = 20;
	/** Exigence par métier, réglée pour viser environ 25 h jusqu'au niveau 20 (estimations : 900, 1 500, 2 500 et 450 xp par heure). */
	private static final int[] EXIGENCE = {55, 95, 155, 30, 8, 8};

	static int niveau(int metier, int xp) { return Math.min(NIVEAU_MAX, (int) Math.sqrt(xp / (double) EXIGENCE[metier])); }

	static int palier(int metier, int niveau) { return niveau * niveau * EXIGENCE[metier]; }

	static void gagner(ServerPlayer p, long n) { Donnees.de(p).pieces += n; }

	static boolean payer(ServerPlayer p, long n) {
		Donnees.Joueur j = Donnees.de(p);
		if (n < 0 || j.pieces < n) return false;
		j.pieces -= n;
		return true;
	}

	static void travailler(ServerPlayer p, int metier, int xp) {
		Donnees.Joueur j = Donnees.de(p);
		int avant = j.metiers.getOrDefault(METIERS[metier], 0), n = niveau(metier, avant);
		j.metiers.put(METIERS[metier], avant + xp);
		if (niveau(metier, avant + xp) > n) {
			int gain = 20 + 10 * (n + 1);
			gagner(p, gain);
			p.sendSystemMessage(Outils.texte(METIERS[metier] + " niveau " + (n + 1) + ". Tu gagnes " + gain + " pièces." + Metiers.message(metier, n + 1), "#8fc255"));
			Outils.son(Outils.nom(p), "entity.player.levelup");
		}
	}

	static List<Quete> quetes(UUID id) {
		Random r = new Random(LocalDate.now().toEpochDay() * 31 + id.hashCode());
		List<Quete> reste = new ArrayList<>(QUETES), choix = new ArrayList<>();
		for (int i = 0; i < 3; i++) choix.add(reste.remove(r.nextInt(reste.size())));
		return choix;
	}

	private static Donnees.Joueur aujourdhui(ServerPlayer p) {
		Donnees.Joueur j = Donnees.de(p);
		if (!j.jourQuetes.equals(Outils.jour())) {
			j.jourQuetes = Outils.jour();
			j.progres = new int[3];
			j.recues = new boolean[3];
		}
		return j;
	}

	static void fait(ServerPlayer p, String quoi) {
		Donnees.Joueur j = aujourdhui(p);
		List<Quete> q = quetes(p.getUUID());
		for (int i = 0; i < 3; i++) {
			if (!q.get(i).fait.equals(quoi) || j.progres[i] >= q.get(i).cible) continue;
			if (++j.progres[i] == q.get(i).cible) {
				p.sendSystemMessage(Outils.texte("Quête finie : " + q.get(i).texte + ".", "#8fc255").append(Outils.bouton("Récompense", "/quetes")));
				Outils.son(Outils.nom(p), "entity.experience_orb.pickup");
			}
		}
	}

	/** La première quête du jour encore à finir, pour l'écran de jeu, ou null. */
	static JsonObject queteEnCours(ServerPlayer p) {
		Donnees.Joueur j = aujourdhui(p);
		List<Quete> q = quetes(p.getUUID());
		for (int i = 0; i < 3; i++) if (j.progres[i] < q.get(i).cible) {
			JsonObject o = new JsonObject();
			o.addProperty("texte", q.get(i).texte);
			o.addProperty("fait", j.progres[i]);
			o.addProperty("cible", q.get(i).cible);
			return o;
		}
		return null;
	}

	static void recevoirQuete(ServerPlayer p, int i) {
		Donnees.Joueur j = aujourdhui(p);
		if (i < 0 || i > 2) return;
		Quete q = quetes(p.getUUID()).get(i);
		if (j.recues[i] || j.progres[i] < q.cible) return;
		j.recues[i] = true;
		gagner(p, q.gain);
		Outils.dire(p, "Tu reçois " + q.gain + " pièces.");
	}

	static boolean cadeauPret(Donnees.Joueur j) { return !j.jourCadeau.equals(Outils.jour()); }

	static void cadeau(ServerPlayer p) {
		Donnees.Joueur j = Donnees.de(p);
		if (!cadeauPret(j)) { Outils.refuser(p, "Tu as déjà pris ton cadeau. Reviens demain."); return; }
		j.serie = j.jourCadeau.equals(LocalDate.now().minusDays(1).toString()) ? Math.min(j.serie + 1, 7) : 1;
		j.jourCadeau = Outils.jour();
		int n = 40 + 20 * j.serie;
		gagner(p, n);
		if (j.serie == 7) Outils.run("give " + Outils.nom(p) + " minecraft:diamond 2");
		Donnees.sauver();
		Outils.dire(p, "Jour " + j.serie + " d'affilée : " + n + " pièces" + (j.serie == 7 ? " et 2 diamants." : ". Au 7e jour, il y a des diamants."));
		Outils.son(Outils.nom(p), "entity.player.levelup");
	}

	private static Item item(String id) { return BuiltInRegistries.ITEM.getValue(Identifier.parse(id)); }

	private static Article article(String id) {
		for (Article a : BOUTIQUE) if (a.objet.equals(id)) return a;
		return null;
	}

	private static int compter(Inventory inv, Item it) {
		int n = 0;
		for (int i = 0; i < 36; i++) if (vendable(inv.getItem(i), it)) n += inv.getItem(i).getCount();
		return n;
	}

	/** Seulement l'objet simple : jamais un objet renommé ou modifié. */
	private static boolean vendable(ItemStack s, Item it) { return s.is(it) && ItemStack.isSameItemSameComponents(s, new ItemStack(it)); }

	static void acheter(ServerPlayer p, String id, int n) {
		Article a = article(id);
		if (a == null || a.achat == 0 || n < 1 || n > 64) return;
		long prix = (long) a.achat * n;
		if (!payer(p, prix)) { Outils.refuser(p, "Il te manque " + Outils.nombre(prix - Donnees.de(p).pieces) + " pièces."); return; }
		Outils.run("give " + Outils.nom(p) + " minecraft:" + id + " " + n);
		Outils.son(Outils.nom(p), "entity.villager.yes");
	}

	static void vendre(ServerPlayer p, String id, int max) {
		Article a = article(id);
		if (a == null || a.vente == 0 || max < 1 || Duels.occupe(p) || Boss.occupe(p) || Cryptes.occupe(p)) return;
		Donnees.Joueur j = Donnees.de(p);
		if (!j.jourVentes.equals(Outils.jour())) { j.jourVentes = Outils.jour(); j.ventes = 0; }
		Item it = item(id);
		Inventory inv = p.getInventory();
		int n = (int) Math.min(Math.min(max, compter(inv, it)), (PLAFOND_VENTES - j.ventes) / a.vente);
		if (n <= 0) {
			Outils.refuser(p, compter(inv, it) == 0 ? "Tu n'en as pas sur toi." : "Tu as atteint la limite de " + PLAFOND_VENTES + " pièces de ventes pour aujourd'hui.");
			return;
		}
		int reste = n;
		for (int i = 0; i < 36 && reste > 0; i++) {
			ItemStack s = inv.getItem(i);
			if (!vendable(s, it)) continue;
			int pris = Math.min(reste, s.getCount());
			s.shrink(pris);
			reste -= pris;
		}
		inv.setChanged();
		long gain = (long) n * a.vente;
		j.ventes += gain;
		gagner(p, gain);
		Outils.dire(p, n + " x " + a.nom + " vendus pour " + Outils.nombre(gain) + " pièces.");
		Outils.son(Outils.nom(p), "entity.villager.yes");
	}

	/** Ce que Rosalie accepte de troquer, trois contre un. Jamais les matériaux des boss. */
	static final List<String> TROC = List.of("seve", "os_calcine", "poussiere_etoile", "cristal_araignee", "flamme_spectre", "plaque_garde");

	static void troquer(ServerPlayer p, String donne, String recoit) {
		if (donne.equals(recoit) || !TROC.contains(donne) || !TROC.contains(recoit)) return;
		if (!Machines.retirer(p, Materiaux.objet(donne), 3)) { Outils.refuser(p, "Il t'en faut 3."); return; }
		Machines.donner(p, new ItemStack(Materiaux.objet(recoit)));
		Outils.son(Outils.nom(p), "entity.villager.yes");
	}

	static JsonArray troc(ServerPlayer p) {
		JsonArray l = new JsonArray();
		for (String t : TROC) { JsonObject o = new JsonObject(); o.addProperty("id", t); o.addProperty("ai", Machines.compter(p, Materiaux.objet(t))); l.add(o); }
		return l;
	}

	static JsonArray boutique(ServerPlayer p) {
		JsonArray l = new JsonArray();
		for (Article a : BOUTIQUE) {
			JsonObject o = new JsonObject();
			o.addProperty("objet", a.objet);
			o.addProperty("nom", a.nom);
			o.addProperty("achat", a.achat);
			o.addProperty("vente", a.vente);
			o.addProperty("ai", compter(p.getInventory(), item(a.objet)));
			l.add(o);
		}
		return l;
	}

	static void remplirProgres(ServerPlayer p, JsonObject o) {
		Donnees.Joueur j = aujourdhui(p);
		JsonArray m = new JsonArray(), q = new JsonArray();
		for (int i = 0; i < METIERS.length; i++) {
			String nom = METIERS[i];
			int xp = j.metiers.getOrDefault(nom, 0), n = niveau(i, xp);
			JsonObject x = new JsonObject();
			x.addProperty("nom", nom);
			x.addProperty("niveau", n);
			x.addProperty("part", n == NIVEAU_MAX ? 1f : (xp - palier(i, n)) / (float) (palier(i, n + 1) - palier(i, n)));
			m.add(x);
		}
		List<Quete> qs = quetes(p.getUUID());
		for (int i = 0; i < 3; i++) {
			JsonObject x = new JsonObject();
			x.addProperty("quoi", qs.get(i).fait);
			x.addProperty("texte", qs.get(i).texte);
			x.addProperty("fait", j.progres[i]);
			x.addProperty("cible", qs.get(i).cible);
			x.addProperty("gain", qs.get(i).gain);
			x.addProperty("recue", j.recues[i]);
			q.add(x);
		}
		o.add("metiers", m);
		o.addProperty("serie", j.jourCadeau.equals(Outils.jour()) || j.jourCadeau.equals(LocalDate.now().minusDays(1).toString()) ? j.serie : 0);
		o.add("quetes", q);
	}
}
