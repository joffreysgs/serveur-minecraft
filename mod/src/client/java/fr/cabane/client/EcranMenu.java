package fr.cabane.client;

import static fr.cabane.client.Dessin.*;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Le menu des joueurs et toutes ses pages : à gauche la navigation, à droite un décor et le contenu. */
final class EcranMenu extends Ecran {
	/** Panneau de droite, et colonne de gauche. */
	private static final int X = 178, Y = 42, W = 446, HAUT = 302, C = X + 14, LC = W - 28, CORPS = Y + 96, GX = 16, GL = 150;
	private static final String[][] PAGES = {{"menu", "Accueil", "minecraft:red_bed", "accueil"}, {"quetes", "Quêtes", "minecraft:writable_book", "quetes"}, {"metier0", "Métiers", "cabane:marteau_ambrine", "mineur"}, {"boutique", "Boutique", "minecraft:emerald", "boutique"},
		{"boss", "Boss", "cabane:coeur_bete", "boss"}, {"cryptes", "Cryptes", "cabane:plaque_garde", "cryptes"}, {"duels", "Duels", "cabane:epee_hiver", "duels"}, {"lieux", "Lieux publics", "minecraft:compass", "lieux"},
		{"amis", "Amis", "minecraft:player_head", "amis"}, {"parcelles", "Parcelles", "minecraft:grass_block", "parcelles"}, {"regles", "Aide", "minecraft:book", "aide"}};
	private static final String[] ICONES = {"cabane:marteau_ambrine", "cabane:hache_magma", "minecraft:wheat", "cabane:epee_hiver", "cabane:forge", "cabane:manche_runique"}, DECORS = {"mineur", "bucheron", "fermier", "chasseur", "forgeron", "runiste"},
		PHRASES = {"Creuse, et fais tourner tes foreuses.", "Le bois, et la sève des vieilles souches.", "À manger, et de quoi faire deux sticks.", "Les monstres, les Cryptes et les âmes.", "Tes armes, plus solides et moins chères.", "Les sticks, les spawners et les étoiles."};
	private static final int[] TEINTES = {0xFFF0A02A, 0xFF8FC255, 0xFFE8C25A, 0xFFFF7A6A, 0xFFFF9A4A, 0xFFC08AFF};
	private static final Map<String, String> IMAGES = Map.ofEntries(Map.entry("pierre", "minecraft:stone"), Map.entry("minerai", "cabane:brut_ambrine"), Map.entry("fer", "minecraft:raw_iron"), Map.entry("diamant", "minecraft:diamond"), Map.entry("buche", "minecraft:oak_log"), Map.entry("recolte", "minecraft:wheat"),
		Map.entry("monstre", "minecraft:zombie_head"), Map.entry("creeper", "minecraft:creeper_head"), Map.entry("squelette", "minecraft:skeleton_skull"), Map.entry("duel", "cabane:epee_hiver"), Map.entry("boss", "cabane:coeur_bete"), Map.entry("forge", "cabane:forge"), Map.entry("crypte", "cabane:plaque_garde"));
	private static final Map<String, String[]> LIEUX = Map.of("spawn", new String[] {"Le grand cerisier", "minecraft:cherry_sapling"}, "marche", new String[] {"Le marché", "minecraft:emerald"}, "chateau", new String[] {"Le château", "minecraft:oxidized_copper"}, "cryptes", new String[] {"La cathédrale", "cabane:plaque_garde"},
		"boss", new String[] {"L'île des boss", "minecraft:bone_block"}, "arene", new String[] {"Le colisée", "cabane:epee_hiver"}, "portails", new String[] {"Les portails", "minecraft:crying_obsidian"});
	private static final String[][] KITS = {{"chevalier", "Chevalier", "minecraft:iron_sword"}, {"archer", "Archer", "minecraft:bow"}, {"berserker", "Berserker", "minecraft:diamond_axe"}, {"perso", "Mes armes", "cabane:epee_hiver"}};
	private static final int[] MISES = {0, 50, 200, 1000};
	private JsonObject o;
	private String kit = "chevalier", donne;
	private int mise;
	private boolean oter;

	EcranMenu(JsonObject o) { super("Menu"); this.o = o; }

	void recevoir(JsonObject n) {
		if (!n.get("page").equals(o.get("page"))) { defile = 0; oter = false; }
		o = n;
	}

	private String s(String c) { return o.get(c).getAsString(); }

	private int n(String c) { return o.get(c).getAsInt(); }

	private boolean b(String c) { return o.get(c).getAsBoolean(); }

	private static Runnable dire(String action) { return () -> CabaneClient.envoyer(action); }

	private Runnable partir(String action) { return () -> { onClose(); CabaneClient.envoyer(action); }; }

	@Override
	void dessiner(GuiGraphicsExtractor g) {
		// Le fond déborde du plan : aucune bande vide si la fenêtre n'est pas en 16:9.
		bloc(g, -L, -H, 3 * L, 3 * H, 0xFF14151F);
		decor(g, "fond", 0, 0, L, H, 640, 360);
		String page = s("page");
		boolean machine = page.equals("forge") || page.equals("broyeur");
		ombre(g, machine ? page.equals("forge") ? "La forge" : "Le broyeur" : "Hautebrume", 18, 13, 2.2f, 0xFFFFFFFF);
		petit(g, "Fermer", L - 74, 13, 58, CLAIR, CREME, this::onClose);
		icone(g, "piece", L - 100, 15, 14);
		String p = nombre(o.get("pieces").getAsLong());
		ombre(g, p, L - 106 - Math.round(largeur(p) * 1.4f), 16, 1.4f, 0xFFFFE08A);
		if (machine) habitant(g, "forgeron", "Bertil", page.equals("forge") ? "Donne, je m'en occupe." : "Deux pour un, garanti.");
		else if (page.equals("metier")) metiers(g);
		else navigation(g, page);
		plaque(g, X, Y, W, HAUT, 0xF21D2333, CLAIR, 0xFF161B28);
		switch (page) {
			case "menu" -> accueil(g);
			case "lieux" -> lieux(g);
			case "amis" -> amis(g);
			case "boutique" -> boutique(g);
			case "troc" -> troc(g);
			case "quetes" -> quetes(g);
			case "metier" -> metier(g);
			case "duels" -> duels(g);
			case "boss" -> boss(g);
			case "parcelles" -> parcelles(g);
			case "cryptes" -> cryptes(g);
			case "broyeur" -> broyeur(g);
			case "forge" -> forge(g);
			case "grades" -> grades(g);
			case "regles" -> regles(g);
			default -> { }
		}
	}

	// --- colonne de gauche

	private void navigation(GuiGraphicsExtractor g, String page) {
		String ici = page.equals("troc") ? "boutique" : page.equals("grades") ? "regles" : page;
		for (int i = 0; i < PAGES.length; i++) {
			int y = Y + i * 27 + i / 2;
			boolean la = PAGES[i][0].equals(ici);
			carte(g, GX, y, GL, 25, la ? CLAIR : 0xE61D2333, la ? SURVOL : BOIS, la ? null : dire("ouvrir " + PAGES[i][0]));
			if (la) bloc(g, GX + 1, y + 1, 4, 23, AMBRE);
			objet(g, PAGES[i][2], GX + 10, y + 4, 1);
			texte(g, PAGES[i][1], GX + 34, y + 9, la ? 0xFFFFFFFF : CREME);
			if (i == 1 && b("cadeau")) bloc(g, GX + GL - 13, y + 10, 5, 5, AMBRE);
		}
	}

	private void metiers(GuiGraphicsExtractor g) {
		JsonArray m = o.getAsJsonArray("metiers");
		for (int i = 0; i < m.size(); i++) {
			JsonObject x = m.get(i).getAsJsonObject();
			int y = Y + i * 46;
			boolean la = n("metier") == i;
			carte(g, GX, y, GL, 43, la ? CLAIR : 0xE61D2333, la ? SURVOL : BOIS, la ? null : dire("ouvrir metier" + i));
			if (la) bloc(g, GX + 1, y + 1, 4, 41, TEINTES[i]);
			objet(g, ICONES[i], GX + 10, y + 9, 1.6f);
			grand(g, x.get("nom").getAsString(), GX + 44, y + 10, 1.2f, CREME);
			droite(g, "" + x.get("niveau").getAsInt(), GX + GL - 8, y + 11, 0xFFFFDC78);
			barre(g, GX + 44, y + 28, GL - 52, 4, x.get("part").getAsFloat(), 0xFF0C0E16, TEINTES[i], TEINTES[i]);
		}
		petit(g, "Retour au menu", GX, Y + 280, GL, CLAIR, CREME, dire("ouvrir menu"));
	}

	private void habitant(GuiGraphicsExtractor g, String portrait, String nom, String mot) {
		plaque(g, GX, Y, GL, HAUT, NUIT, CLAIR, 0xFF161B28);
		decor(g, "p-" + portrait, GX + 1, Y + 2, 148, 190, 296, 380);
		bloc(g, GX + 1, Y + 192, 148, 2, AMBRE);
		grand(g, nom, GX + 12, Y + 206, 1.6f, OR);
		texte(g, couper("« " + mot + " »", GL - 20), GX + 12, Y + 228, SABLE);
		petit(g, "Menu", GX + 12, Y + 272, GL - 24, CLAIR, CREME, dire("ouvrir menu"));
	}

	/** Bandeau du haut de la page. */
	private void bandeau(GuiGraphicsExtractor g, String decor, String titre, String sous) {
		decor(g, "b-" + decor, X + 1, Y + 2, 444, 84, 888, 168);
		g.fillGradient(X + 1, Y + 30, X + W - 1, Y + 86, 0x00121520, 0xF01D2333);
		ombre(g, titre, C, Y + 50, 1.9f, 0xFFFFFFFF);
		ombre(g, sous, C, Y + 73, 1, 0xFFDFE6F5);
	}

	// --- pages

	private void accueil(GuiGraphicsExtractor g) {
		decor(g, "b-accueil", X + 1, Y + 2, 444, 84, 888, 168);
		g.fillGradient(X + 1, Y + 30, X + W - 1, Y + 86, 0x00121520, 0xF01D2333);
		plaque(g, C, Y + 34, 46, 46, NUIT, OR, OCRE);
		if (minecraft.player != null) tete(g, minecraft.player.getUUID(), C + 3, Y + 37, 40);
		ombre(g, couper(s("nom"), 150), C + 56, Y + 44, 1.9f, 0xFFFFFFFF);
		int e = etiquette(g, s("grade"), C + 56, Y + 67, s("fond"), s("encre"));
		ombre(g, n("heures") + " h de jeu, " + n("amis") + " autre" + (n("amis") > 1 ? "s" : "") + " en ligne", C + 64 + e, Y + 68, 1, 0xFFDFE6F5);

		int w = 200, x2 = C + w + 14, w2 = LC - w - 14;
		JsonArray m = o.getAsJsonArray("maisons");
		grand(g, "Mes maisons", C, CORPS, 1.2f, CREME);
		if (!m.isEmpty()) petit(g, oter ? "Terminé" : "Supprimer", C + w - 62, CORPS - 4, 62, CLAIR, SABLE, () -> oter = !oter);
		int i = 0;
		for (JsonElement x : m) {
			String nom = x.getAsString();
			int y = CORPS + 18 + i++ * 31;
			carte(g, C, y, w, 28, oter ? 0xFF6E2A2C : BOIS, oter ? VIF : CLAIR, oter ? dire("oter " + nom) : partir("maison " + nom));
			objet(g, "minecraft:red_bed", C + 7, y + 6, 1);
			texte(g, couper(nom, 100), C + 31, y + 10, CREME);
			droite(g, oter ? "Supprimer" : "Y aller", C + w - 9, y + 10, oter ? 0xFFFFB09A : AMBRE);
		}
		if (i < n("maximum")) {
			int y = CORPS + 18 + i * 31;
			boolean s = carte(g, C, y, w, 28, 0xFF181D2B, CLAIR, dire("poser"));
			milieu(g, "+ Enregistrer cet endroit", C, y, w, 28, s ? CREME : SABLE);
		}

		dore(g, "Partir en survie", x2, CORPS, w2, 40, partir("ouvrir aventure"));
		carte(g, x2, CORPS + 46, (w2 - 6) / 2, 28, BOIS, CLAIR, partir("lieu spawn"));
		milieu(g, "Spawn", x2, CORPS + 46, (w2 - 6) / 2, 28, CREME);
		carte(g, x2 + (w2 + 6) / 2, CORPS + 46, (w2 - 6) / 2, 28, BOIS, CLAIR, partir("lieu marche"));
		milieu(g, "Marché", x2 + (w2 + 6) / 2, CORPS + 46, (w2 - 6) / 2, 28, CREME);
		plaque(g, x2, CORPS + 82, w2, 58, 0xFF181D2B, AMBRE, 0xFF161B28);
		if (o.has("quete")) {
			JsonObject q = o.getAsJsonObject("quete");
			int fait = q.get("fait").getAsInt(), cible = q.get("cible").getAsInt();
			texte(g, "Quête du jour", x2 + 10, CORPS + 91, OR);
			texte(g, couper(q.get("texte").getAsString(), w2 - 20), x2 + 10, CORPS + 104, CREME);
			barre(g, x2 + 10, CORPS + 121, w2 - 74, 6, fait / (float) cible, 0xFF0C0E16, 0xFFFFC83A, 0xFFFFF0B0);
			droite(g, fait + " sur " + cible, x2 + w2 - 10, CORPS + 119, SABLE);
		} else milieu(g, "Toutes tes quêtes sont finies", x2, CORPS + 82, w2, 58, VERT);
		boolean c = b("cadeau");
		if (c) dore(g, "Ouvrir mon cadeau du jour", x2, CORPS + 148, w2, 28, dire("cadeau"));
		else { plaque(g, x2, CORPS + 148, w2, 28, ETEINT, CLAIR, 0xFF161B28); milieu(g, "Prochain cadeau demain", x2, CORPS + 148, w2, 28, 0xFF7C89AD); }
	}

	private void lieux(GuiGraphicsExtractor g) {
		bandeau(g, "lieux", "Lieux publics", "Un clic et tu y es.");
		JsonArray l = o.getAsJsonArray("lieux");
		if (l.isEmpty()) texte(g, "Aucun lieu pour l'instant. Un admin en crée avec /setwarp nom.", C, CORPS + 4, SABLE);
		int w = (LC - 16) / 3;
		defile = Math.min(defile, Math.max(0, (l.size() + 2) / 3 - 4));
		for (int i = defile * 3; i < l.size() && i < defile * 3 + 12; i++) {
			int v = i - defile * 3, x = C + v % 3 * (w + 8), y = CORPS + v / 3 * 48;
			String id = l.get(i).getAsString();
			String[] d = LIEUX.getOrDefault(id, new String[] {id, "minecraft:compass"});
			boolean s = carte(g, x, y, w, 42, BOIS, CLAIR, partir("lieu " + id));
			objet(g, d[1], x + 9, y + 9, 1.5f);
			texte(g, couper(d[0], w - 48), x + 42, y + 11, CREME);
			texte(g, "Y aller", x + 42, y + 24, s ? OR : AMBRE);
		}
	}

	private void amis(GuiGraphicsExtractor g) {
		bandeau(g, "amis", "Amis", "Demande à rejoindre quelqu'un, il doit accepter.");
		JsonArray l = o.getAsJsonArray("amis");
		if (l.isEmpty()) { milieu(g, "Personne d'autre n'est en ligne.", C, CORPS + 50, LC, 20, SABLE); return; }
		int w = (LC - 8) / 2;
		defile = Math.min(defile, Math.max(0, (l.size() + 1) / 2 - 5));
		for (int i = defile * 2; i < l.size() && i < defile * 2 + 10; i++) {
			int v = i - defile * 2, x = C + v % 2 * (w + 8), y = CORPS + v / 2 * 39;
			String nom = l.get(i).getAsString();
			carte(g, x, y, w, 34, BOIS, CLAIR, null);
			var p = minecraft.getConnection() == null ? null : minecraft.getConnection().getPlayerInfo(nom);
			if (p != null) tete(g, p.getProfile().id(), x + 7, y + 7, 20);
			texte(g, couper(nom, w - 110), x + 35, y + 13, CREME);
			petit(g, "Rejoindre", x + w - 70, y + 8, 62, AMBRE, ENCRE, partir("rejoindre " + nom));
		}
	}

	private void boutique(GuiGraphicsExtractor g) {
		bandeau(g, "boutique", "Le marché de Rosalie", "Majuscule enfoncée : par 16. Molette pour la suite.");
		petit(g, "Troc de matériaux", X + W - 122, Y + 62, 108, AMBRE, ENCRE, dire("ouvrir troc"));
		JsonArray l = o.getAsJsonArray("articles");
		boolean maj = minecraft.hasShiftDown();
		int w = (LC - 20) / 3, q = maj ? 16 : 1, rangs = (l.size() + 2) / 3;
		defile = Math.min(defile, Math.max(0, rangs - 4));
		for (int i = defile * 3; i < l.size() && i < defile * 3 + 12; i++) {
			JsonObject a = l.get(i).getAsJsonObject();
			int v = i - defile * 3, x = C + v % 3 * (w + 6), y = CORPS - 2 + v / 3 * 49, achat = a.get("achat").getAsInt(), vente = a.get("vente").getAsInt(), ai = a.get("ai").getAsInt();
			String id = a.get("objet").getAsString();
			plaque(g, x, y, w, 46, BOIS, CLAIR, 0xFF161B28);
			objet(g, id.contains(":") ? id : "minecraft:" + id, x + 7, y + 5, 1.1f);
			texte(g, couper(a.get("nom").getAsString(), w - 34), x + 30, y + 6, CREME);
			texte(g, "Tu en as " + ai, x + 30, y + 16, SABLE);
			int bw = achat > 0 && vente > 0 ? (w - 18) / 2 : w - 14;
			if (achat > 0) petit(g, "Achat " + achat * q, x + 7, y + 26, bw, AMBRE, ENCRE, o.get("pieces").getAsLong() >= (long) achat * q ? dire("acheter " + id + " " + q) : null);
			if (vente > 0) petit(g, "Vente " + vente * q, x + w - 7 - bw, y + 26, bw, MOUSSE, 0xFFFFFFFF, ai > 0 ? dire("vendre " + id + " " + q) : null);
		}
		int h = 193, b = Math.max(16, h * 4 / Math.max(4, rangs));
		bloc(g, C + LC - 5, CORPS - 2, 4, h, 0xFF0C0E16);
		bloc(g, C + LC - 5, CORPS - 2 + (rangs <= 4 ? 0 : (h - b) * defile / (rangs - 4)), 4, b, SURVOL);
	}

	/** Trois matériaux contre un. */
	private void troc(GuiGraphicsExtractor g) {
		bandeau(g, "boutique", "Le troc de Rosalie", "Trois contre un, sauf les matériaux des boss.");
		petit(g, "Retour à la boutique", X + W - 122, Y + 62, 108, CLAIR, CREME, dire("ouvrir boutique"));
		JsonArray l = o.getAsJsonArray("troc");
		int w = (LC - 25) / 6;
		for (int s = 0; s < 2; s++) {
			int haut = CORPS + s * 98;
			grand(g, s == 0 ? "Tu donnes 3" : "Tu reçois 1", C, haut, 1.2f, OR);
			for (int i = 0; i < l.size(); i++) {
				JsonObject x = l.get(i).getAsJsonObject();
				String id = x.get("id").getAsString();
				int ai = x.get("ai").getAsInt(), px = C + i * (w + 5), py = haut + 15;
				boolean pris = s == 0 && id.equals(donne), la = s == 0 ? ai >= 3 : donne != null && !donne.equals(id);
				carte(g, px, py, w, 74, pris ? CLAIR : la ? BOIS : 0xFF181D2B, pris ? OR : CLAIR, !la ? null : s == 0 ? () -> donne = id : dire("troquer " + donne + " " + id));
				objet(g, "cabane:" + id, px + (w - 32) / 2, py + 7, 2);
				String[] n = objet("cabane:" + id).getHoverName().getString().split(" ", 2);
				milieu(g, n[0], px, py + 41, w, 10, la || pris ? CREME : 0xFF7C89AD);
				milieu(g, n.length > 1 ? n[1] : "", px, py + 50, w, 10, la || pris ? CREME : 0xFF7C89AD);
				milieu(g, "x " + ai, px, py + 61, w, 10, ai >= 3 ? VERT : SABLE);
			}
		}
	}

	private void quetes(GuiGraphicsExtractor g) {
		bandeau(g, "quetes", "Quêtes du jour", "Trois nouvelles chaque matin.");
		JsonArray q = o.getAsJsonArray("quetes");
		for (int i = 0; i < q.size(); i++) {
			JsonObject x = q.get(i).getAsJsonObject();
			int y = CORPS - 2 + i * 45, fait = x.get("fait").getAsInt(), cible = x.get("cible").getAsInt();
			boolean fini = fait >= cible, recue = x.get("recue").getAsBoolean();
			plaque(g, C, y, LC, 41, recue ? 0xFF181D2B : BOIS, fini && !recue ? OR : CLAIR, 0xFF161B28);
			objet(g, IMAGES.getOrDefault(x.get("quoi").getAsString(), "minecraft:paper"), C + 10, y + 8, 1.6f);
			grand(g, x.get("texte").getAsString(), C + 46, y + 8, 1.15f, recue ? SABLE : CREME);
			barre(g, C + 46, y + 25, 190, 7, fait / (float) cible, 0xFF0C0E16, fini ? VERT : 0xFFFFC83A, fini ? 0xFFD8FF9A : 0xFFFFF0B0);
			texte(g, fait + " sur " + cible, C + 244, y + 25, SABLE);
			if (recue) droite(g, "Reçue", C + LC - 14, y + 16, VERT); else dore(g, x.get("gain").getAsInt() + " pièces", C + LC - 96, y + 8, 86, 25, fini ? dire("quete " + i) : null);
		}
		int y = CORPS + 138, serie = n("serie");
		boolean c = b("cadeau");
		grand(g, "Cadeau du jour", C, y, 1.2f, OR);
		texte(g, "Reviens 7 jours de suite pour des diamants.", C + 110, y + 1, SABLE);
		for (int j = 0; j < 7; j++) {
			int x = C + j * 41;
			boolean pris = j < serie;
			plaque(g, x, y + 16, 37, 40, pris ? 0xFF2F4A34 : BOIS, pris ? VERT : j == 6 ? OR : CLAIR, 0xFF161B28);
			objet(g, j == 6 ? "minecraft:diamond" : "minecraft:gold_nugget", x + 10, y + 20, 1);
			milieu(g, "" + (60 + 20 * j), x, y + 40, 37, 10, pris ? VERT : CREME);
		}
		dore(g, c ? "Ouvrir" : "Demain", C + 295, y + 20, LC - 295, 32, c ? dire("cadeau") : null);
	}

	private void metier(GuiGraphicsExtractor g) {
		int k = n("metier"), niveau = n("niveau"), xp = n("xp"), haut = n("haut"), bas = n("bas"), t = TEINTES[k];
		decor(g, "b-" + DECORS[k], X + 1, Y + 2, 444, 84, 888, 168);
		g.fillGradient(X + 1, Y + 24, X + W - 1, Y + 86, 0x00121520, 0xF01D2333);
		losange(g, C + 28, Y + 52, 27);
		String v = "" + niveau;
		grand(g, v, C + 29 - Math.round(largeur(v) * .9f), Y + 46, 1.8f, 0xFFFFF0C0);
		ombre(g, s("titre"), C + 66, Y + 42, 1.9f, 0xFFFFFFFF);
		ombre(g, PHRASES[k], C + 66, Y + 65, 1, 0xFFDFE6F5);
		texte(g, haut == 0 ? "Niveau maximum" : "Encore " + nombre(haut - xp) + " avant le niveau " + (niveau + 1), C, CORPS - 4, CREME);
		if (haut > 0) droite(g, "+ " + n("gain") + " pièces", C + LC, CORPS - 4, 0xFFFFE08A);
		barre(g, C, CORPS + 9, LC, 7, haut == 0 ? 1 : (xp - bas) / (float) (haut - bas), 0xFF0C0E16, t, t);
		JsonArray b = o.getAsJsonArray("bonus"), r = o.getAsJsonArray("rapporte");
		int w = (LC - 18) / 4;
		for (int i = 0; i < 4; i++) {
			int x = C + i * (w + 6), y = CORPS + 24, palier = 5 + 5 * i;
			boolean ok = niveau >= palier;
			plaque(g, x, y, w, 90, ok ? BOIS : 0xFF161B28, ok ? t : CLAIR, 0xFF161B28);
			bloc(g, x + 2, y + 1, w - 4, 3, ok ? t : CLAIR);
			texte(g, ok ? "Débloqué" : "Niveau " + palier, x + 8, y + 11, ok ? VERT : SABLE);
			grand(g, couper(b.get(i * 2).getAsString(), w - 14), x + 8, y + 25, 1.1f, ok ? 0xFFFFFFFF : 0xFFD3DAEA);
			lignes(g, b.get(i * 2 + 1).getAsString(), x + 8, y + 41, w - 14, SABLE);
		}
		texte(g, "Ce qui le fait monter", C, CORPS + 124, SABLE);
		for (int i = 0; i * 2 < r.size(); i++) {
			int x = C + i % 2 * (LC / 2 + 4), y = CORPS + 138 + i / 2 * 26;
			plaque(g, x, y, LC / 2 - 4, 22, BOIS, CLAIR, 0xFF161B28);
			texte(g, r.get(i * 2).getAsString(), x + 9, y + 7, CREME);
			droite(g, r.get(i * 2 + 1).getAsString(), x + LC / 2 - 13, y + 7, 0xFFFFDC78);
		}
	}

	/** Texte sur plusieurs lignes. */
	private static void lignes(GuiGraphicsExtractor g, String s, int x, int y, int w, int c) {
		String l = "";
		for (String m : s.split(" ")) {
			if (!l.isEmpty() && largeur(l + " " + m) > w) { texte(g, l, x, y, c); y += 11; l = m; } else l = l.isEmpty() ? m : l + " " + m;
		}
		texte(g, l, x, y, c);
	}

	private void duels(GuiGraphicsExtractor g) {
		bandeau(g, "duels", "Duels", n("v") + " victoires, " + n("d") + " défaites. Tes objets sont mis à l'abri.");
		int w = (LC - 18) / 4;
		for (int i = 0; i < 4; i++) {
			String id = KITS[i][0];
			boolean c = id.equals(kit);
			int x = C + i * (w + 6);
			carte(g, x, CORPS - 4, w, 40, c ? CLAIR : BOIS, c ? OR : CLAIR, () -> kit = id);
			objet(g, KITS[i][2], x + 8, CORPS + 4, 1.5f);
			texte(g, KITS[i][1], x + 38, CORPS + 12, c ? OR : CREME);
		}
		texte(g, "Mise", C, CORPS + 46, SABLE);
		for (int i = 0; i < 4; i++) {
			int v = MISES[i];
			petit(g, v == 0 ? "Sans mise" : v + " pièces", C + 32 + i * 97, CORPS + 41, 93, v == mise ? AMBRE : CLAIR, v == mise ? ENCRE : CREME, () -> mise = v);
		}
		if (b("defi")) {
			plaque(g, C, CORPS + 66, LC, 30, 0xFF4A2B2F, VIF, 0xFF161B28);
			grand(g, "On te défie en duel !", C + 12, CORPS + 76, 1.2f, OR);
			dore(g, "Accepter", C + LC - 156, CORPS + 69, 74, 24, partir("repondre oui"));
			petit(g, "Refuser", C + LC - 76, CORPS + 72, 68, ROUGE, 0xFFFFFFFF, partir("repondre non"));
		} else {
			boolean f = b("enFile");
			dore(g, f ? "En attente d'un adversaire. Cliquer pour annuler." : b("fileOccupee") ? "Un adversaire t'attend. Le rejoindre." : "Trouver un adversaire", C, CORPS + 66, LC, 30, dire("file " + kit));
		}
		JsonArray a = o.getAsJsonArray("adversaires"), po = o.getAsJsonArray("podium");
		int lw = 264, y0 = CORPS + 108;
		texte(g, "Défier quelqu'un", C, y0, SABLE);
		if (a.isEmpty()) { plaque(g, C, y0 + 12, lw, 24, 0xFF181D2B, CLAIR, 0xFF161B28); milieu(g, "Personne d'autre n'est en ligne.", C, y0 + 12, lw, 24, SABLE); }
		defile = Math.min(defile, Math.max(0, a.size() - 3));
		for (int i = defile; i < a.size() && i < defile + 3; i++) {
			JsonObject x = a.get(i).getAsJsonObject();
			int y = y0 + 12 + (i - defile) * 26;
			String nom = x.get("nom").getAsString();
			plaque(g, C, y, lw, 24, BOIS, CLAIR, 0xFF161B28);
			texte(g, couper(nom, 110), C + 9, y + 8, CREME);
			texte(g, x.get("v").getAsInt() + " victoires", C + 124, y + 8, SABLE);
			petit(g, x.get("libre").getAsBoolean() ? "Défier" : "Occupé", C + lw - 66, y + 3, 60, VIF, 0xFFFFFFFF, x.get("libre").getAsBoolean() ? partir("defier " + nom + " " + kit + " " + mise) : null);
		}
		int px = C + lw + 10, pw = LC - lw - 10;
		texte(g, "Les meilleurs", px, y0, SABLE);
		plaque(g, px, y0 + 12, pw, 76, 0xFF181D2B, OR, 0xFF161B28);
		if (po.isEmpty()) milieu(g, "La place est libre.", px, y0 + 12, pw, 76, CREME);
		for (int i = 0; i < po.size() && i < 4; i++) {
			JsonObject x = po.get(i).getAsJsonObject();
			texte(g, (i + 1) + ". " + couper(x.get("nom").getAsString(), pw - 50), px + 9, y0 + 20 + i * 16, i == 0 ? OR : CREME);
			droite(g, "" + x.get("v").getAsInt(), px + pw - 9, y0 + 20 + i * 16, SABLE);
		}
	}

	private void boss(GuiGraphicsExtractor g) {
		String ph = s("phase");
		int t = n("temps");
		String etat = switch (ph) { case "APPEL" -> s("boss") + " se réveille. " + n("equipe") + " dans l'équipe, départ dans " + t + " s."; case "COMBAT" -> s("boss") + " combat, " + n("equipe") + " joueurs debout."; default -> t > 0 ? "Ils dorment encore " + (t / 60 + 1) + " min. L'autel peut en réveiller un déjà vaincu." : "Choisis ton boss. Les autres auront 45 secondes pour venir."; };
		bandeau(g, "boss", "L'île des boss", etat);
		JsonArray l = o.getAsJsonArray("liste");
		int w = 134;
		boolean appel = ph.equals("APPEL"), ins = b("inscrit");
		for (int i = 0; i < l.size(); i++) {
			JsonObject x = l.get(i).getAsJsonObject();
			int px = C + i * (w + 8), c = hex(x.get("couleur").getAsString());
			String id = x.get("id").getAsString();
			boolean vaincu = x.get("vaincu").getAsBoolean(), jour = x.get("jour").getAsBoolean(), autel = t > 0;
			plaque(g, px, CORPS - 2, w, 168, BOIS, c, 0xFF161B28);
			decor(g, "c-" + id, px + 1, CORPS, 132, 70, 284, 150);
			bloc(g, px + 1, CORPS + 70, w - 2, 2, c);
			grand(g, couper(x.get("nom").getAsString(), w - 30), px + 9, CORPS + 80, 1.15f, CREME);
			objet(g, "cabane:" + x.get("butin").getAsString(), px + 8, CORPS + 96, 1.4f);
			texte(g, jour ? "Déjà pris" : "Garanti", px + 38, CORPS + 98, jour ? SABLE : VERT);
			texte(g, jour ? "1 chance sur 4" : "aujourd'hui", px + 38, CORPS + 109, SABLE);
			dore(g, !autel ? "Réveiller" : vaincu ? "8 cristaux" : "Il dort", px + 8, CORPS + 132, w - 16, 26, !ph.equals("LIBRE") || autel && (!vaincu || n("cristaux") < 8) ? null : dire("boss " + id));
		}
		if (appel) dore(g, ins ? "Tu es inscrit, prépare tes armes" : "Rejoindre l'équipe", C, CORPS + 172, LC, 24, ins ? null : dire("boss"));
		else {
			texte(g, "Si tu tombes, tu ressors avec toutes tes affaires.", C, CORPS + 176, SABLE);
			droite(g, "Vaincus : " + n("vaincus") + "   Cristaux : " + n("cristaux"), C + LC, CORPS + 176, CREME);
		}
	}

	private void parcelles(GuiGraphicsExtractor g) {
		bandeau(g, "parcelles", "Parcelles", "Ta base, à l'abri des autres.");
		String p = s("parcelle");
		plaque(g, C, CORPS, LC, 62, BOIS, p.isEmpty() ? CLAIR : VERT, 0xFF161B28);
		objet(g, "minecraft:grass_block", C + 12, CORPS + 12, 2.3f);
		texte(g, "Ici", C + 62, CORPS + 14, SABLE);
		grand(g, p.isEmpty() ? "Terrain libre" : p, C + 62, CORPS + 28, 1.6f, p.isEmpty() ? CREME : VERT);
		dore(g, "Protéger ce carré", C + LC - 140, CORPS + 9, 128, 22, p.isEmpty() ? dire("parcelle proteger") : null);
		petit(g, "Libérer ce carré", C + LC - 140, CORPS + 35, 128, CLAIR, CREME, p.equals("Chez toi") ? dire("parcelle liberer") : null);
		String[][] l = {{"minecraft:map", "Un carré fait 16 blocs sur 16, du sol au ciel."}, {"minecraft:chest", "Les autres ne peuvent ni casser, ni ouvrir tes coffres."}, {"minecraft:compass", "Sur la carte (touche M), clic droit pour en protéger plusieurs."}, {"minecraft:name_tag", "Un ami : /openpac-parties create, puis member invite Pseudo"}};
		for (int i = 0; i < l.length; i++) { objet(g, l[i][0], C + 4, CORPS + 74 + i * 26, 1); texte(g, l[i][1], C + 30, CORPS + 79 + i * 26, CREME); }
	}

	private void cryptes(GuiGraphicsExtractor g) {
		bandeau(g, "cryptes", "Les Cryptes", "Cinq salles, deux boss, trois vies. Finies : " + n("finies"));
		if (b("dedans")) {
			plaque(g, C, CORPS, LC, 70, BOIS, VIF, 0xFF161B28);
			grand(g, "Tu es dans les Cryptes", C + 14, CORPS + 14, 1.4f, CREME);
			petit(g, "Abandonner", C + 14, CORPS + 40, 120, ROUGE, 0xFFFFFFFF, partir("crypte quitter"));
			return;
		}
		String chef = s("chef");
		String[][] l = {{"facile", "Facile", "Fer ou ambrine", "300", "Ambrine", "cabane:brut_ambrine"}, {"normal", "Normal", "Diamant ou givrine", "700", "Givrine, un livre", "cabane:brut_givrine"}, {"cauchemar", "Cauchemar", "Braisite, en équipe", "1 500", "Astrium, trophée", "cabane:brut_astrium"}};
		int[] c = {VERT, AMBRE, VIF};
		int w = 134;
		for (int i = 0; i < 3; i++) {
			int x = C + i * (w + 8);
			boolean fait = o.getAsJsonObject("faites").get(l[i][0]).getAsBoolean();
			plaque(g, x, CORPS - 2, w, 156, BOIS, c[i], 0xFF161B28);
			decor(g, "c-" + l[i][0], x + 1, CORPS, 132, 70, 284, 150);
			bloc(g, x + 1, CORPS + 58, w - 2, 14, BOIS);
			bloc(g, x + 1, CORPS + 58, w - 2, 2, c[i]);
			grand(g, l[i][1], x + 9, CORPS + 66, 1.3f, CREME);
			texte(g, l[i][2], x + 9, CORPS + 81, SABLE);
			icone(g, "piece", x + 10, CORPS + 95, 11);
			texte(g, l[i][3], x + 27, CORPS + 97, 0xFFFFE08A);
			objet(g, l[i][5], x + 7, CORPS + 107, 1);
			texte(g, l[i][4], x + 27, CORPS + 112, CREME);
			dore(g, fait ? "Refaire" : "Former l'équipe", x + 8, CORPS + 127, w - 16, 22, chef.isEmpty() ? dire("crypte " + l[i][0]) : null);
		}
		int y = CORPS + 162;
		if (chef.isEmpty()) {
			objet(g, "cabane:eclat_gele", C, y + 2, 1.4f);
			objet(g, "cabane:ame_seigneur", C + 26, y + 2, 1.4f);
			texte(g, "Garantis une fois par jour, au Gardien et au Seigneur.", C + 58, y + 5, CREME);
			texte(g, "Tu y vas avec tes affaires et tu ne les perds jamais.", C + 58, y + 17, SABLE);
			return;
		}
		boolean ins = b("inscrit");
		plaque(g, C, y, LC, 34, CLAIR, OR, 0xFF161B28);
		texte(g, "Équipe de " + chef + ", " + s("niveau") + " : " + n("equipe") + " sur 4", C + 11, y + 8, CREME);
		texte(g, "Départ dans " + n("temps") + " secondes", C + 11, y + 20, 0xFFDFE6F5);
		if (!ins) { dore(g, "Rejoindre", C + LC - 100, y + 5, 90, 24, dire("crypte rejoindre")); return; }
		petit(g, "Quitter", C + LC - 70, y + 8, 60, BOIS, CREME, dire("crypte quitter"));
		if (minecraft.player != null && chef.equals(minecraft.player.getGameProfile().name())) dore(g, "Partir", C + LC - 156, y + 5, 80, 24, partir("crypte partir"));
	}

	private void broyeur(GuiGraphicsExtractor g) {
		bandeau(g, "mineur", "Le broyeur", "Deux lingots par minerai brut. Un charbon en broie huit.");
		int charbon = n("charbon");
		objet(g, "minecraft:coal", X + W - 66, Y + 60, 1.2f);
		ombre(g, "" + charbon, X + W - 42, Y + 66, 1.2f, charbon > 0 ? CREME : 0xFFFFB09A);
		JsonArray l = o.getAsJsonArray("bruts");
		if (!b("ouvert") || l.isEmpty()) {
			plaque(g, C, CORPS + 30, LC, 80, 0xFF181D2B, CLAIR, 0xFF161B28);
			objet(g, "cabane:broyeur", C + 20, CORPS + 50, 2.4f);
			grand(g, b("ouvert") ? "Rien à broyer" : "Niveau 5 de Mineur demandé", C + 76, CORPS + 54, 1.4f, CREME);
			texte(g, b("ouvert") ? "Reviens avec du minerai brut sur toi." : "Casse des minerais pour y arriver.", C + 76, CORPS + 74, SABLE);
			return;
		}
		boolean feu = charbon > 0;
		defile = Math.min(defile, Math.max(0, l.size() - 5));
		for (int i = defile; i < l.size() && i < defile + 5; i++) {
			JsonObject x = l.get(i).getAsJsonObject();
			String id = x.get("objet").getAsString();
			int y = CORPS - 2 + (i - defile) * 40, ai = x.get("ai").getAsInt();
			plaque(g, C, y, LC, 36, BOIS, CLAIR, 0xFF161B28);
			objet(g, id, C + 12, y + 7, 1.4f);
			grand(g, "" + ai, C + 42, y + 13, 1.3f, CREME);
			fleche(g, C + 88, y + 14, AMBRE);
			objet(g, x.get("sortie").getAsString(), C + 122, y + 7, 1.4f);
			grand(g, "" + ai * 2, C + 152, y + 13, 1.3f, VERT);
			petit(g, "Broyer 1", C + LC - 172, y + 9, 72, CLAIR, CREME, feu ? dire("broyer " + id + " 1") : null);
			dore(g, "Tout broyer", C + LC - 94, y + 6, 84, 24, feu ? dire("broyer " + id + " 2304") : null);
		}
	}

	private static void fleche(GuiGraphicsExtractor g, int x, int y, int c) {
		bloc(g, x, y + 3, 14, 3, c);
		for (int k = 0; k < 5; k++) bloc(g, x + 14 + k, y + k, 1, 9 - 2 * k, c);
	}

	private void forge(GuiGraphicsExtractor g) {
		bandeau(g, "forgeron", "La forge", "Elle travaille sur ce que tu tiens en main.");
		String tenu = s("tenu");
		plaque(g, C, CORPS - 2, 112, 128, 0xFF181D2B, AMBRE, 0xFF161B28);
		plaque(g, C + 22, CORPS + 8, 68, 68, 0xFF0C0E16, CLAIR, CLAIR);
		if (!tenu.isEmpty()) {
			objet(g, tenu, C + 32, CORPS + 18, 3);
			String[] mots = {couper(s("titre"), 104)};
			milieu(g, mots[0], C, CORPS + 82, 112, 12, CREME);
			barre(g, C + 14, CORPS + 99, 84, 6, n("usure") / 100f, 0xFF0C0E16, n("usure") > 30 ? VERT : VIF, n("usure") > 30 ? 0xFFD8FF9A : 0xFFFFB09A);
			milieu(g, "État : " + n("usure") + " %", C, CORPS + 109, 112, 12, SABLE);
		} else milieu(g, "Main vide", C, CORPS + 90, 112, 12, SABLE);
		JsonArray l = o.getAsJsonArray("options");
		int x0 = C + 122, w = LC - 122;
		if (l.isEmpty()) {
			plaque(g, x0, CORPS - 2, w, 128, 0xFF181D2B, CLAIR, 0xFF161B28);
			grand(g, tenu.isEmpty() ? "Prends un objet en main" : "Rien à faire sur cet objet", x0 + 14, CORPS + 14, 1.3f, CREME);
			String[] t = {"Elle répare nos outils, armes et armures,", "les fait passer au métal suivant,", "et plaque une armure en fer, diamant", "ou netherite, à moitié prix."};
			for (int i = 0; i < t.length; i++) texte(g, t[i], x0 + 14, CORPS + 38 + i * 14, SABLE);
		}
		for (int i = 0; i < l.size() && i < 3; i++) {
			JsonObject x = l.get(i).getAsJsonObject();
			int y = CORPS - 2 + i * 44, cout = x.get("cout").getAsInt();
			boolean ok = x.get("possible").getAsBoolean();
			String d = x.get("donne").getAsString();
			plaque(g, x0, y, w, 40, BOIS, ok ? AMBRE : CLAIR, 0xFF161B28);
			objet(g, d.isEmpty() ? tenu : d, x0 + 9, y + 8, 1.5f);
			texte(g, couper(x.get("texte").getAsString(), w - 48), x0 + 42, y + 7, CREME);
			if (cout > 0) { objet(g, x.get("lingot").getAsString(), x0 + 40, y + 18, 1); texte(g, "x " + cout + "  tu en as " + x.get("ai").getAsInt(), x0 + 60, y + 24, ok ? SABLE : 0xFFFFB09A); }
			else texte(g, "Gratuit", x0 + 42, y + 24, SABLE);
			dore(g, "Forger", x0 + w - 74, y + 16, 66, 20, ok ? dire("forger " + x.get("action").getAsString()) : null);
		}
		int y = CORPS + 136;
		texte(g, "Ce que donnent nos armures", C, y, SABLE);
		String[][] p = {{"cabane:bottes_givrine", "L'eau gèle sous tes pas"}, {"cabane:plastron_braisite", "Ni feu ni lave"}, {"cabane:casque_astrium", "Vision nocturne, minage sous l'eau"}, {"cabane:bottes_astrium", "Un double saut"}};
		for (int i = 0; i < 4; i++) { int x = C + i % 2 * (LC / 2 + 4), py = y + 14 + i / 2 * 24; plaque(g, x, py, LC / 2 - 4, 21, 0xFF181D2B, CLAIR, 0xFF161B28); objet(g, p[i][0], x + 6, py + 2, 1); texte(g, couper(p[i][1], LC / 2 - 38), x + 28, py + 7, CREME); }
	}

	private void grades(GuiGraphicsExtractor g) {
		bandeau(g, "aide", "Grades", "Ils s'affichent devant ton nom.");
		petit(g, "Règles et commandes", X + W - 128, Y + 62, 114, CLAIR, CREME, dire("ouvrir regles"));
		String[][] l = {{"Fondateur", "#d5573f", "#ffffff", "Le patron du serveur."}, {"Admin", "#8d6cc0", "#ffffff", "Gère les lieux publics et la modération."}, {"Modo", "#6fc3d8", "#14252b", "Aide les joueurs et fait respecter les règles."},
			{"Bâtisseur", "#b97a1f", "#ffffff", "Donné par l'équipe aux plus belles constructions."}, {"Habitué", "#5d8a3a", "#ffffff", "Automatique après 10 heures de jeu. 5 maisons."}, {"Joueur", "#6b5a48", "#f6ead2", "Le grade de départ. 3 maisons."}};
		for (int i = 0; i < l.length; i++) {
			int y = CORPS - 2 + i * 33;
			plaque(g, C, y, LC, 29, BOIS, hex(l[i][1]), 0xFF161B28);
			etiquette(g, l[i][0], C + 10, y + 9, l[i][1], l[i][2]);
			texte(g, l[i][3], C + 92, y + 11, CREME);
		}
	}

	private void regles(GuiGraphicsExtractor g) {
		bandeau(g, "aide", "Aide", "Les règles, les commandes et tes réglages.");
		petit(g, "Grades", X + W - 78, Y + 62, 64, CLAIR, CREME, dire("ouvrir grades"));
		int w = (LC - 10) / 2, x2 = C + w + 10;
		String[][] c = {{"H", "ce menu"}, {"M", "la carte"}, {"/survie", "partir loin du spawn"}, {"/spawn  /back", "revenir"}, {"/sethome  /home", "tes maisons"}, {"/tpa Pseudo", "rejoindre un ami"}, {"/duel Pseudo", "défier"}, {"/boss  /cryptes", "les combats"}, {"/payer Pseudo 50", "donner des pièces"}};
		plaque(g, C, CORPS - 2, w, 196, 0xFF181D2B, CLAIR, 0xFF161B28);
		grand(g, "Commandes", C + 10, CORPS + 7, 1.2f, OR);
		for (int i = 0; i < c.length; i++) { texte(g, c[i][0], C + 10, CORPS + 26 + i * 18, AMBRE); texte(g, c[i][1], C + 104, CORPS + 26 + i * 18, CREME); }
		plaque(g, x2, CORPS - 2, w, 92, 0xFF181D2B, CLAIR, 0xFF161B28);
		grand(g, "Règles", x2 + 10, CORPS + 7, 1.2f, OR);
		String[] r = {"Ne casse pas et ne vole pas les autres.", "Pas de triche ni de mod qui avantage.", "Reste correct dans le chat."};
		for (int i = 0; i < r.length; i++) texte(g, r[i], x2 + 10, CORPS + 28 + i * 18, CREME);
		plaque(g, x2, CORPS + 98, w, 96, 0xFF181D2B, CLAIR, 0xFF161B28);
		grand(g, "Réglages", x2 + 10, CORPS + 107, 1.2f, OR);
		texte(g, "Taille des armes à l'écran", x2 + 10, CORPS + 128, CREME);
		petit(g, Reglages.armes() + " %", x2 + w - 60, CORPS + 123, 50, AMBRE, ENCRE, Reglages::changer);
		barre(g, x2 + 10, CORPS + 147, w - 20, 6, (Reglages.armes() - 20) / 100f, 0xFF0C0E16, 0xFFFFC83A, 0xFFFFF0B0);
		texte(g, "Clique pour changer.", x2 + 10, CORPS + 160, SABLE);
	}
}
