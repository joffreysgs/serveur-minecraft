package fr.cabane.client;

import static fr.cabane.client.Dessin.*;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Le menu des joueurs et toutes ses pages. */
final class EcranMenu extends Ecran {
	private static final int G = 136, X = G + 14, W = L - X - 14;
	private static final String[][] KITS = {{"chevalier", "Chevalier"}, {"archer", "Archer"}, {"berserker", "Berserker"}, {"perso", "Mes armes"}};
	private static final int[] MISES = {0, 50, 200, 1000};
	private JsonObject o;
	private String kit = "chevalier";
	private int mise;
	private boolean oter;

	EcranMenu(JsonObject o) { super("Menu"); this.o = o; }

	void recevoir(JsonObject n) {
		if (!n.get("page").equals(o.get("page"))) { defile = 0; oter = false; }
		o = n;
	}

	private String s(String c) { return o.get(c).getAsString(); }

	private int n(String c) { return o.get(c).getAsInt(); }

	private static Runnable dire(String action) { return () -> CabaneClient.envoyer(action); }

	private Runnable partir(String action) { return () -> { onClose(); CabaneClient.envoyer(action); }; }

	@Override
	void dessiner(GuiGraphicsExtractor g) {
		bloc(g, 0, 0, L, H, NUIT);
		bloc(g, 0, 0, G - 3, H, BOIS);
		bloc(g, G - 3, 0, 3, H, MOUSSE);
		if (minecraft.player != null) tete(g, minecraft.player.getUUID(), 12, 14, 56);
		grand(g, couper(s("nom"), 74), 12, 78, 1.5f, CREME);
		etiquette(g, s("grade"), 12, 98, s("fond"), s("encre"));
		icone(g, "piece", 12, 118, 12);
		texte(g, nombre(o.get("pieces").getAsLong()) + " pièces", 28, 120, AMBRE);
		texte(g, n("heures") + " h de jeu", 12, 136, SABLE);
		boolean c = o.get("cadeau").getAsBoolean();
		bouton(g, 12, H - 40, G - 28, 28, c ? AMBRE : ETEINT, c ? OCRE : 0, c ? dire("cadeau") : null);
		icone(g, "cadeau", 18, H - 35, 16);
		texte(g, c ? "Mon cadeau" : "Demain", 40, H - 31, c ? ENCRE : SABLE);
		String page = s("page");
		if (!page.equals("menu")) petit(g, "Retour au menu", 12, H - 62, G - 28, CLAIR, CREME, dire("ouvrir menu"));
		switch (page) {
			case "menu" -> accueil(g);
			case "lieux" -> noms(g, "Lieux publics", "lieux", "lieux", "lieu ", "Aucun lieu pour l'instant. Un admin en crée avec /setwarp nom.");
			case "amis" -> noms(g, "Rejoindre un ami", "amis", "ramener", "rejoindre ", "Personne d'autre n'est en ligne.");
			case "boutique" -> boutique(g);
			case "quetes" -> quetes(g);
			case "metier" -> metier(g);
			case "duels" -> duels(g);
			case "boss" -> boss(g);
			case "troc" -> troc(g);
			case "parcelles" -> parcelles(g);
			case "cryptes" -> cryptes(g);
			case "broyeur" -> broyeur(g);
			case "forge" -> forge(g);
			case "grades" -> grades(g);
			case "regles" -> regles(g);
			default -> { }
		}
	}

	private void titre(GuiGraphicsExtractor g, String t) { grand(g, t, X, 14, 1.4f, CREME); }

	private void accueil(GuiGraphicsExtractor g) {
		titre(g, "Mes maisons");
		JsonArray m = o.getAsJsonArray("maisons");
		int libre = n("maximum") - m.size(), w = (W - 10) / 3, i = 0;
		for (JsonElement e : m) {
			String nom = e.getAsString();
			int x = X + i % 3 * (w + 5), y = 34 + i / 3 * 27;
			bouton(g, x, y, w, 23, oter ? ROUGE : CLAIR, 0, oter ? dire("oter " + nom) : partir("maison " + nom));
			icone(g, "maison", x + 5, y + 4, 14);
			texte(g, couper(nom, w - 28), x + 24, y + 7, CREME);
			i++;
		}
		if (libre > 0) petit2(g, "Ajouter ici", X + i % 3 * (w + 5), 34 + i / 3 * 27, w, dire("poser"));
		if (!m.isEmpty()) { petit(g, oter ? "Terminé" : "Supprimer", X + W - 62, 13, 62, CLAIR, SABLE, () -> oter = !oter); }
		String[][] t = {{"lieux", "Lieux publics", "Spawn, marché", "lieux"}, {"piece", "Boutique", "Vendre, acheter", "boutique"}, {"parcelle", "Parcelles", "Protéger ton terrain", "parcelles"},
			{"pioche", "Métiers et quêtes", "3 quêtes par jour", "quetes"}, {"epee", "Duels", "1 contre 1, avec mise", "duels"}, {"avertir", "Boss et Cryptes", "À plusieurs", "boss"},
			{"ramener", "Rejoindre un ami", n("amis") + " en ligne", "amis"}, {"grade", "Grades", "Comment progresser", "grades"}, {"livre", "Règles et aide", "Commandes utiles", "regles"}};
		int[] c = {0xFF7B5637, OCRE, MOUSSE, 0xFF8F8A80, VIF, 0xFF8D6CC0, VERT, AMBRE, GIVRE};
		int haut = 94, h = (H - haut - 14 - 10) / 3;
		for (int k = 0; k < 9; k++) {
			int x = X + k % 3 * (w + 5), y = haut + k / 3 * (h + 5);
			bouton(g, x, y, w, h, BOIS, c[k], dire("ouvrir " + t[k][3]));
			icone(g, t[k][0], x + 6, y + 6, 20);
			texte(g, couper(t[k][1], w - 10), x + 6, y + 31, CREME);
			texte(g, couper(t[k][2], w - 10), x + 6, y + 43, SABLE);
		}
	}

	private void petit2(GuiGraphicsExtractor g, String t, int x, int y, int w, Runnable clic) {
		boolean s = bouton(g, x, y, w, 23, NUIT, 0, clic);
		g.outline(x, y, w, 23, s ? AMBRE : SURVOL);
		texte(g, t, x + (w - largeur(t)) / 2, y + 7, SABLE);
	}

	private void noms(GuiGraphicsExtractor g, String t, String cle, String icone, String action, String vide) {
		titre(g, t);
		JsonArray l = o.getAsJsonArray(cle);
		if (l.isEmpty()) { texte(g, vide, X, 40, SABLE); return; }
		int w = (W - 5) / 2;
		defile = Math.min(defile, Math.max(0, (l.size() + 1) / 2 - 8));
		for (int i = defile * 2; i < l.size() && i < defile * 2 + 16; i++) {
			int v = i - defile * 2, x = X + v % 2 * (w + 5), y = 40 + v / 2 * 30;
			String nom = l.get(i).getAsString();
			bouton(g, x, y, w, 26, BOIS, 0, partir(action + nom));
			icone(g, icone, x + 6, y + 5, 16);
			texte(g, couper(nom, w - 34), x + 28, y + 9, CREME);
		}
	}

	private void boutique(GuiGraphicsExtractor g) {
		titre(g, "Boutique");
		petit(g, "Troc de matériaux", X + W - 100, 14, 100, CLAIR, CREME, dire("ouvrir troc"));
		JsonArray l = o.getAsJsonArray("articles");
		boolean maj = minecraft.hasShiftDown();
		int w = (W - 5) / 2, lignes = 8;
		defile = Math.min(defile, Math.max(0, (l.size() + 1) / 2 - lignes));
		for (int i = defile * 2; i < l.size() && i < (defile + lignes) * 2; i++) {
			JsonObject a = l.get(i).getAsJsonObject();
			int v = i - defile * 2, x = X + v % 2 * (w + 5), y = 38 + v / 2 * 31, achat = a.get("achat").getAsInt(), vente = a.get("vente").getAsInt(), ai = a.get("ai").getAsInt(), q = maj ? 16 : 1;
			String id = a.get("objet").getAsString();
			bloc(g, x, y, w, 28, BOIS);
			g.item(objet(id), x + 5, y + 6);
			texte(g, couper(a.get("nom").getAsString(), 60), x + 25, y + 4, CREME);
			texte(g, "Tu en as " + ai, x + 25, y + 15, SABLE);
			if (achat > 0) petit(g, "+" + q + "  " + achat * q, x + w - 80, y + 6, 37, AMBRE, ENCRE, o.get("pieces").getAsLong() >= (long) achat * q ? dire("acheter " + id + " " + q) : null);
			if (vente > 0) petit(g, "-" + q + "  " + vente * q, x + w - 41, y + 6, 37, MOUSSE, 0xFFFFFFFF, ai > 0 ? dire("vendre " + id + " " + q) : null);
		}
		texte(g, "Orange : acheter. Vert : vendre. Maj : par 16. Molette pour la suite.", X, H - 14, SABLE);
	}

	private static final String[] METIERS = {"cabane:marteau_ambrine", "minecraft:iron_axe", "minecraft:wheat", "cabane:epee_hiver", "cabane:forge", "cabane:manche_runique"};

	/** Un objet du jeu en grand. */
	private static void image(GuiGraphicsExtractor g, String id, int x, int y, float k) {
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(k);
		g.item(objet(id), 0, 0);
		g.pose().popMatrix();
	}

	private void quetes(GuiGraphicsExtractor g) {
		titre(g, "Quêtes du jour");
		JsonArray q = o.getAsJsonArray("quetes");
		for (int i = 0; i < q.size(); i++) {
			JsonObject x = q.get(i).getAsJsonObject();
			int y = 36 + i * 34, fait = x.get("fait").getAsInt(), cible = x.get("cible").getAsInt();
			boolean fini = fait >= cible, recue = x.get("recue").getAsBoolean();
			bloc(g, X, y, W, 31, BOIS);
			texte(g, x.get("texte").getAsString(), X + 8, y + 5, CREME);
			barre(g, X + 8, y + 20, 170, 6, fait / (float) cible, 0xFF0C0E16, VERT, 0xFFD8FF9A);
			texte(g, fait + " sur " + cible, X + 186, y + 18, SABLE);
			petit(g, recue ? "Reçu" : x.get("gain").getAsInt() + " pièces", X + W - 78, y + 8, 70, AMBRE, ENCRE, fini && !recue ? dire("quete " + i) : null);
		}
		grand(g, "Métiers", X, 144, 1.4f, CREME);
		JsonArray m = o.getAsJsonArray("metiers");
		int w = (W - 5) / 2;
		for (int i = 0; i < m.size(); i++) {
			JsonObject x = m.get(i).getAsJsonObject();
			int px = X + i % 2 * (w + 5), py = 163 + i / 2 * 43;
			bouton(g, px, py, w, 38, BOIS, 0, dire("ouvrir metier" + i));
			image(g, METIERS[i], px + 6, py + 7, 1.5f);
			texte(g, x.get("nom").getAsString(), px + 36, py + 7, CREME);
			droite(g, "Niveau " + x.get("niveau").getAsInt(), px + w - 8, py + 7, VERT);
			barre(g, px + 36, py + 23, w - 44, 6, x.get("part").getAsFloat(), 0xFF0C0E16, VERT, 0xFFD8FF9A);
		}
	}

	private void metier(GuiGraphicsExtractor g) {
		int niveau = n("niveau"), xp = n("xp"), haut = n("haut"), bas = n("bas");
		image(g, METIERS[n("metier")], X, 12, 2.5f);
		grand(g, s("titre"), X + 52, 14, 1.6f, CREME);
		droite(g, "Niveau " + niveau, X + W, 18, VERT);
		barre(g, X + 52, 34, W - 52, 7, haut == 0 ? 1 : (xp - bas) / (float) (haut - bas), 0xFF0C0E16, VERT, 0xFFD8FF9A);
		texte(g, haut == 0 ? "Niveau maximum" : nombre(xp) + " sur " + nombre(haut) + " xp", X + 52, 46, SABLE);
		if (haut > 0) droite(g, "Niveau " + (niveau + 1) + " : " + n("gain") + " pièces", X + W, 46, SABLE);
		JsonArray b = o.getAsJsonArray("bonus"), r = o.getAsJsonArray("rapporte");
		for (int i = 0; i < 4; i++) {
			int y = 68 + i * 34, palier = 5 + 5 * i;
			boolean ok = niveau >= palier;
			bloc(g, X, y, W, 31, ok ? CLAIR : BOIS);
			bloc(g, X, y, 3, 31, ok ? VERT : SURVOL);
			texte(g, b.get(i * 2).getAsString(), X + 12, y + 5, ok ? CREME : SABLE);
			texte(g, b.get(i * 2 + 1).getAsString(), X + 12, y + 17, SABLE);
			droite(g, ok ? "Débloqué" : "Niveau " + palier, X + W - 8, y + 11, ok ? VERT : AMBRE);
		}
		texte(g, "Ce qui le fait monter", X, 212, SABLE);
		for (int i = 0; i * 2 < r.size(); i++) {
			int y = 226 + i * 15;
			texte(g, r.get(i * 2).getAsString(), X, y, CREME);
			texte(g, r.get(i * 2 + 1).getAsString(), X + 170, y, AMBRE);
		}
		petit(g, "Tous les métiers", X + W - 100, H - 26, 100, CLAIR, CREME, dire("ouvrir quetes"));
	}

	private void duels(GuiGraphicsExtractor g) {
		titre(g, "Duels");
		droite(g, n("v") + " victoires, " + n("d") + " défaites", X + W, 18, SABLE);
		texte(g, "Équipement", X, 38, SABLE);
		int w = (W - 15) / 4;
		for (int i = 0; i < 4; i++) {
			String id = KITS[i][0];
			boolean c = id.equals(kit);
			petit(g, KITS[i][1], X + i * (w + 5), 50, w, c ? AMBRE : CLAIR, c ? ENCRE : CREME, () -> kit = id);
		}
		texte(g, "Mise de chacun, le gagnant prend tout", X, 74, SABLE);
		for (int i = 0; i < 4; i++) {
			int v = MISES[i];
			petit(g, v == 0 ? "Sans mise" : v + " pièces", X + i * (w + 5), 86, w, v == mise ? AMBRE : CLAIR, v == mise ? ENCRE : CREME, () -> mise = v);
		}
		if (o.get("defi").getAsBoolean()) {
			bloc(g, X, 110, W, 24, CLAIR);
			texte(g, "On te défie en duel !", X + 8, 118, AMBRE);
			petit(g, "Accepter", X + W - 126, 114, 58, MOUSSE, 0xFFFFFFFF, partir("repondre oui"));
			petit(g, "Refuser", X + W - 64, 114, 58, ROUGE, 0xFFFFFFFF, partir("repondre non"));
		} else {
			boolean f = o.get("enFile").getAsBoolean(), att = o.get("fileOccupee").getAsBoolean();
			bouton(g, X, 110, W, 24, f ? CLAIR : AMBRE, f ? 0 : OCRE, dire("file " + kit));
			String t = f ? "En attente d'un adversaire. Cliquer pour annuler." : att ? "Un adversaire t'attend. Le rejoindre." : "Trouver un adversaire, sans mise";
			texte(g, t, X + (W - largeur(t)) / 2, 117, f ? CREME : ENCRE);
		}
		JsonArray a = o.getAsJsonArray("adversaires"), po = o.getAsJsonArray("podium");
		int lw = 210;
		texte(g, "Défier", X, 144, SABLE);
		if (a.isEmpty()) texte(g, "Personne d'autre n'est en ligne.", X, 158, CREME);
		defile = Math.min(defile, Math.max(0, a.size() - 5));
		for (int i = defile; i < a.size() && i < defile + 5; i++) {
			JsonObject x = a.get(i).getAsJsonObject();
			int y = 156 + (i - defile) * 27;
			String nom = x.get("nom").getAsString();
			bloc(g, X, y, lw, 24, BOIS);
			texte(g, couper(nom, 90), X + 8, y + 8, CREME);
			texte(g, x.get("v").getAsInt() + " v", X + 104, y + 8, SABLE);
			petit(g, x.get("libre").getAsBoolean() ? "Défier" : "Occupé", X + lw - 62, y + 4, 56, VIF, 0xFFFFFFFF, x.get("libre").getAsBoolean() ? partir("defier " + nom + " " + kit + " " + mise) : null);
		}
		int px = X + lw + 10, pw = W - lw - 10;
		texte(g, "Meilleurs", px, 144, SABLE);
		bloc(g, px, 156, pw, 105, BOIS);
		if (po.isEmpty()) texte(g, "La place est libre.", px + 8, 164, CREME);
		for (int i = 0; i < po.size(); i++) {
			JsonObject x = po.get(i).getAsJsonObject();
			texte(g, (i + 1) + ". " + couper(x.get("nom").getAsString(), pw - 50), px + 8, 163 + i * 18, i == 0 ? AMBRE : CREME);
			droite(g, "" + x.get("v").getAsInt(), px + pw - 8, 163 + i * 18, SABLE);
		}
		texte(g, "Tes objets sont mis à l'abri et rendus à la fin.", X, H - 12, SABLE);
	}

	private void boss(GuiGraphicsExtractor g) {
		titre(g, "Boss");
		petit(g, "Les Cryptes", X + W - 90, 14, 90, MOUSSE, 0xFFFFFFFF, dire("ouvrir cryptes"));
		String ph = s("phase");
		int t = n("temps");
		boolean ins = o.get("inscrit").getAsBoolean();
		bloc(g, X, 38, W, 78, BOIS);
		bloc(g, X, 38, W, 3, 0xFF8D6CC0);
		String haut = switch (ph) { case "APPEL" -> s("boss") + " se réveille"; case "COMBAT" -> s("boss") + " combat en ce moment"; default -> t > 0 ? "Le boss dort encore" : "Un boss est prêt" ; };
		grand(g, haut, X + 12, 52, 1.4f, CREME);
		String bas = switch (ph) { case "APPEL" -> n("equipe") + " dans l'équipe, départ dans moins d'une minute."; case "COMBAT" -> n("equipe") + " joueurs encore debout."; default -> t > 0 ? "Encore " + (t / 60 + 1) + " min." : "Appelle les autres, tu as 45 secondes pour te préparer."; };
		texte(g, bas, X + 12, 74, SABLE);
		boolean peut = !ins && (ph.equals("APPEL") || ph.equals("LIBRE") && t <= 0);
		petit(g, ins ? "Tu es inscrit" : ph.equals("APPEL") ? "Rejoindre l'équipe" : "Réveiller au hasard", X + 12, 92, 130, AMBRE, ENCRE, peut ? dire("boss") : null);
		JsonArray l = o.getAsJsonArray("liste");
		for (int i = 0; i < l.size(); i++) {
			JsonObject x = l.get(i).getAsJsonObject();
			int y = 124 + i * 38;
			boolean vaincu = x.get("vaincu").getAsBoolean(), autel = t > 0;
			bloc(g, X, y, W, 35, BOIS);
			bloc(g, X, y, 3, 35, hex(x.get("couleur").getAsString()));
			image(g, "cabane:" + x.get("butin").getAsString(), X + 10, y + 5, 1.5f);
			texte(g, x.get("nom").getAsString(), X + 42, y + 6, CREME);
			texte(g, x.get("jour").getAsBoolean() ? "Butin du jour déjà pris, une chance sur quatre" : "Son matériau est garanti aujourd'hui", X + 42, y + 20, x.get("jour").getAsBoolean() ? SABLE : VERT);
			petit(g, autel ? "Autel : 8 cristaux" : "Réveiller", X + W - 92, y + 10, 84, AMBRE, ENCRE, !ph.equals("LIBRE") || autel && (!vaincu || n("cristaux") < 8) ? null : dire("boss " + x.get("id").getAsString()));
		}
		texte(g, "Si tu tombes, tu ressors avec toutes tes affaires. Boss vaincus : " + n("vaincus"), X, 242, SABLE);
		texte(g, "L'autel refait tout de suite un boss déjà vaincu. Cristaux d'araignée : " + n("cristaux"), X, 257, SABLE);
	}

	private String donne;

	/** Trois matériaux contre un. */
	private void troc(GuiGraphicsExtractor g) {
		titre(g, "Le troc de Rosalie");
		texte(g, "Trois contre un, sauf les matériaux des boss.", X, 34, SABLE);
		JsonArray l = o.getAsJsonArray("troc");
		int w = (W - 10) / 3;
		for (int s = 0; s < 2; s++) {
			int haut = 52 + s * 112;
			texte(g, s == 0 ? "Tu donnes 3" : "Tu reçois 1", X, haut, AMBRE);
			for (int i = 0; i < l.size(); i++) {
				JsonObject x = l.get(i).getAsJsonObject();
				String id = x.get("id").getAsString();
				int ai = x.get("ai").getAsInt(), px = X + i % 3 * (w + 5), py = haut + 14 + i / 3 * 45;
				boolean pris = s == 0 && id.equals(donne);
				bouton(g, px, py, w, 41, pris ? CLAIR : BOIS, pris ? AMBRE : 0, s == 0 ? ai >= 3 ? () -> donne = id : null : donne != null && !donne.equals(id) ? dire("troquer " + donne + " " + id) : null);
				image(g, "cabane:" + id, px + 6, py + 6, 1.5f);
				texte(g, couper(objet("cabane:" + id).getHoverName().getString(), w - 38), px + 35, py + 9, CREME);
				texte(g, "Tu en as " + ai, px + 35, py + 23, s == 0 && ai < 3 ? 0xFFFFB09A : SABLE);
			}
		}
	}

	private void parcelles(GuiGraphicsExtractor g) {
		titre(g, "Parcelles");
		String p = s("parcelle");
		bloc(g, X, 38, W, 58, BOIS);
		icone(g, "parcelle", X + 12, 50, 32);
		texte(g, "Ici", X + 56, 52, SABLE);
		grand(g, p.isEmpty() ? "Terrain libre" : p, X + 56, 64, 1.4f, CREME);
		petit(g, "Protéger ce carré", X, 106, 130, AMBRE, ENCRE, p.isEmpty() ? dire("parcelle proteger") : null);
		petit(g, "Libérer ce carré", X + 136, 106, 130, CLAIR, CREME, p.equals("Chez toi") ? dire("parcelle liberer") : null);
		String[] l = {"Un carré fait 16 blocs sur 16, du sol au ciel.", "Chez toi, les autres ne peuvent ni casser ni ouvrir tes coffres.", "Sur la carte (touche M), clic droit pour en protéger plusieurs.",
			"Pour laisser entrer un ami, crée un groupe :", "/openpac-parties create, puis /openpac-parties member invite Pseudo"};
		for (int i = 0; i < l.length; i++) texte(g, l[i], X, 140 + i * 16, i == 4 ? AMBRE : CREME);
	}

	private void cryptes(GuiGraphicsExtractor g) {
		titre(g, "Les Cryptes");
		droite(g, "Finies : " + n("finies"), X + W, 18, SABLE);
		boolean dedans = o.get("dedans").getAsBoolean(), inscrit = o.get("inscrit").getAsBoolean();
		String chef = s("chef");
		if (dedans) {
			bloc(g, X, 38, W, 60, BOIS);
			texte(g, "Tu es dans les Cryptes.", X + 12, 50, CREME);
			petit(g, "Abandonner", X + 12, 70, 120, ROUGE, 0xFFFFFFFF, partir("crypte quitter"));
			return;
		}
		String[][] l = {{"facile", "Facile", "Fer ou ambrine", "300 pièces", "Ambrine", "cabane:brut_ambrine"}, {"normal", "Normal", "Diamant ou givrine", "700 pièces", "Givrine, un livre", "cabane:brut_givrine"}, {"cauchemar", "Cauchemar", "Braisite, en équipe", "1 500 pièces", "Astrium, trophée", "cabane:brut_astrium"}};
		int[] c = {MOUSSE, OCRE, VIF};
		int w = (W - 10) / 3;
		for (int i = 0; i < 3; i++) {
			int x = X + i * (w + 5);
			bloc(g, x, 38, w, 122, BOIS);
			bloc(g, x, 38, w, 3, c[i]);
			grand(g, l[i][1], x + 8, 48, 1.3f, CREME);
			texte(g, couper(l[i][2], w - 12), x + 8, 66, SABLE);
			icone(g, "piece", x + 8, 82, 11);
			texte(g, l[i][3], x + 24, 84, AMBRE);
			g.item(objet(l[i][5]), x + 5, 96);
			texte(g, couper(l[i][4], w - 28), x + 24, 101, CREME);
			texte(g, o.getAsJsonObject("faites").get(l[i][0]).getAsBoolean() ? "Déjà fait aujourd'hui" : "", x + 8, 120, VERT);
			petit(g, "Former l'équipe", x + 8, 138, w - 16, AMBRE, ENCRE, chef.isEmpty() ? dire("crypte " + l[i][0]) : null);
		}
		if (!chef.isEmpty()) {
			bloc(g, X, 168, W, 40, CLAIR);
			texte(g, "Équipe de " + chef + ", " + s("niveau") + " : " + n("equipe") + " sur 4", X + 10, 175, CREME);
			texte(g, "Départ dans " + n("temps") + " secondes", X + 10, 190, SABLE);
			if (!inscrit) petit(g, "Rejoindre", X + W - 100, 180, 90, AMBRE, ENCRE, dire("crypte rejoindre"));
			else {
				petit(g, "Quitter", X + W - 74, 180, 64, BOIS, CREME, dire("crypte quitter"));
				if (minecraft.player != null && chef.equals(minecraft.player.getGameProfile().name())) petit(g, "Partir", X + W - 146, 180, 66, AMBRE, ENCRE, partir("crypte partir"));
			}
		}
		String[] t = {"Cinq salles : les gardes, le nid, le pont de lave, le Gardien gelé,", "puis le Seigneur des Cryptes, qui se relève une fois.", "Trois vies chacun. Tu y vas avec tes affaires et tu ne les perds jamais.", "L'éclat gelé et l'âme du Seigneur sont garantis une fois par jour."};
		for (int i = 0; i < t.length; i++) texte(g, t[i], X, 220 + i * 15, i < 2 ? CREME : SABLE);
	}

	private void broyeur(GuiGraphicsExtractor g) {
		titre(g, "Broyeur");
		droite(g, "Charbon : " + n("charbon"), X + W, 18, n("charbon") > 0 ? SABLE : 0xFFFFB59E);
		texte(g, "Deux lingots par minerai brut. Un charbon en broie huit.", X, 36, SABLE);
		JsonArray l = o.getAsJsonArray("bruts");
		if (!o.get("ouvert").getAsBoolean()) {
			bloc(g, X, 56, W, 44, BOIS);
			texte(g, "Le broyeur s'ouvre au niveau 5 du métier de Mineur.", X + 10, 64, CREME);
			texte(g, "Casse des minerais pour y arriver.", X + 10, 80, SABLE);
			return;
		}
		if (l.isEmpty()) texte(g, "Tu n'as pas de minerai brut sur toi.", X, 58, CREME);
		boolean feu = n("charbon") > 0;
		for (int i = 0; i < l.size(); i++) {
			JsonObject x = l.get(i).getAsJsonObject();
			String id = x.get("objet").getAsString();
			int y = 54 + i * 32, ai = x.get("ai").getAsInt();
			bloc(g, X, y, W, 28, BOIS);
			g.item(objet(id), X + 8, y + 6);
			texte(g, ai + "", X + 28, y + 10, CREME);
			icone(g, "ramener", X + 54, y + 7, 14);
			g.item(objet(x.get("sortie").getAsString()), X + 78, y + 6);
			texte(g, ai * 2 + "", X + 98, y + 10, VERT);
			petit(g, "Broyer 1", X + W - 158, y + 6, 72, CLAIR, CREME, feu ? dire("broyer " + id + " 1") : null);
			petit(g, "Tout broyer", X + W - 80, y + 6, 72, AMBRE, ENCRE, feu ? dire("broyer " + id + " 2304") : null);
		}
	}

	private void forge(GuiGraphicsExtractor g) {
		titre(g, "Forge");
		String tenu = s("tenu");
		bloc(g, X, 38, W, 58, BOIS);
		bloc(g, X, 38, W, 3, VIF);
		bloc(g, X + 10, 49, 38, 38, NUIT);
		if (!tenu.isEmpty()) {
			g.pose().pushMatrix();
			g.pose().translate(X + 13, 52);
			g.pose().scale(2);
			g.item(objet(tenu), 0, 0);
			g.pose().popMatrix();
		}
		grand(g, couper(tenu.isEmpty() ? "Prends un objet en main" : s("titre"), 200), X + 58, 52, 1.4f, CREME);
		if (tenu.isEmpty()) texte(g, "La forge travaille sur ce que tu tiens.", X + 58, 74, SABLE);
		else { barre(g, X + 58, 78, 180, 6, n("usure") / 100f, 0xFF0C0E16, VERT, 0xFFD8FF9A); texte(g, "État : " + n("usure") + " %", X + 246, 76, SABLE); }
		JsonArray l = o.getAsJsonArray("options");
		if (l.isEmpty()) texte(g, tenu.isEmpty() ? "" : "Rien à faire. Elle travaille nos métaux, et plaque une armure en fer, diamant ou netherite.", X, 110, CREME);
		for (int i = 0; i < l.size(); i++) {
			JsonObject x = l.get(i).getAsJsonObject();
			int y = 106 + i * 40, cout = x.get("cout").getAsInt();
			boolean ok = x.get("possible").getAsBoolean();
			String d = x.get("donne").getAsString();
			bloc(g, X, y, W, 36, BOIS);
			g.item(objet(d.isEmpty() ? tenu : d), X + 8, y + 10);
			texte(g, x.get("texte").getAsString(), X + 32, y + 7, CREME);
			if (cout > 0) { g.item(objet(x.get("lingot").getAsString()), X + 30, y + 17); texte(g, cout + " demandés, tu en as " + x.get("ai").getAsInt(), X + 50, y + 21, ok ? SABLE : 0xFFFFB59E); }
			else texte(g, "Gratuit", X + 32, y + 21, SABLE);
			petit(g, "Forger", X + W - 70, y + 10, 62, AMBRE, ENCRE, ok ? dire("forger " + x.get("action").getAsString()) : null);
		}
		String[] p = {"Bottes en givrine : l'eau gèle sous tes pas.", "Plastron en braisite : ni feu ni lave.", "Casque en astrium : vision nocturne, minage normal sous l'eau.", "Bottes en astrium : un saut de plus dans les airs."};
		if (l.size() < 3) for (int i = 0; i < p.length; i++) texte(g, p[i], X, H - 72 + i * 15, SABLE);
	}

	private void grades(GuiGraphicsExtractor g) {
		titre(g, "Grades");
		String[][] l = {{"Fondateur", "#d5573f", "#ffffff", "Le patron du serveur."}, {"Admin", "#8d6cc0", "#ffffff", "Gère les lieux publics et la modération."}, {"Modo", "#6fc3d8", "#14252b", "Aide les joueurs et fait respecter les règles."},
			{"Bâtisseur", "#b97a1f", "#ffffff", "Donné par l'équipe aux plus belles constructions."}, {"Habitué", "#5d8a3a", "#ffffff", "Automatique après 10 heures de jeu. 5 maisons."}, {"Joueur", "#6b5a48", "#f6ead2", "Le grade de départ. 3 maisons."}};
		for (int i = 0; i < l.length; i++) {
			int y = 40 + i * 32;
			bloc(g, X, y, W, 28, BOIS);
			etiquette(g, l[i][0], X + 8, y + 9, l[i][1], l[i][2]);
			texte(g, l[i][3], X + 80, y + 10, CREME);
		}
	}

	private void regles(GuiGraphicsExtractor g) {
		titre(g, "Règles et aide");
		petit(g, "Taille des armes : " + Reglages.armes() + " %", X + W - 140, 14, 140, AMBRE, ENCRE, Reglages::changer);
		String[] r = {"Ne casse pas et ne vole pas ce qui n'est pas à toi.", "Pas de triche ni de mod qui donne un avantage.", "Reste correct dans le chat."};
		for (int i = 0; i < r.length; i++) { bloc(g, X, 38 + i * 21, W, 18, BOIS); texte(g, r[i], X + 8, 43 + i * 21, CREME); }
		String[][] c = {{"H", "ouvrir ce menu"}, {"/home  /sethome", "tes maisons"}, {"/tpa Pseudo", "rejoindre un ami"}, {"/back", "revenir au dernier endroit"}, {"/duel Pseudo", "défier quelqu'un"}, {"/survie", "partir loin du spawn"}, {"/boss  /cryptes", "les combats"}, {"/payer Pseudo 50", "donner des pièces"}, {"M", "la carte"}};
		for (int i = 0; i < c.length; i++) { texte(g, c[i][0], X, 108 + i * 18, AMBRE); texte(g, c[i][1], X + 116, 108 + i * 18, CREME); }
	}
}
