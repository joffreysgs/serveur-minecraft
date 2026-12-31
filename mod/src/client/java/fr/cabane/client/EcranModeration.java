package fr.cabane.client;

import static fr.cabane.client.Dessin.*;

import com.google.gson.JsonObject;
import net.minecraft.client.gui.GuiGraphicsExtractor;

final class EcranModeration extends Ecran {
	private static final String[] RAISONS = {"Grief", "Vol", "Triche", "Insultes", "Spam", "Autre"};
	private static final String[][] DUREES = {{"10m", "10 min"}, {"1h", "1 heure"}, {"1d", "1 jour"}, {"7d", "7 jours"}, {"30d", "30 jours"}, {"definitif", "Définitif"}};
	private JsonObject o;
	private String raison = "Grief", duree = "1h", confirmer = "";

	EcranModeration(JsonObject o) { super("Modération"); this.o = o; }

	void recevoir(JsonObject n) { o = n; }

	private Runnable agir(String quoi, boolean fermer) {
		return () -> { if (fermer) onClose(); CabaneClient.envoyer("moderer " + quoi + " " + o.get("nom").getAsString() + " " + raison + " " + duree); };
	}

	@Override
	void dessiner(GuiGraphicsExtractor g) {
		boolean la = o.get("enLigne").getAsBoolean(), gele = o.get("gele").getAsBoolean();
		String nom = o.get("nom").getAsString();
		ombre(g, "Modération", 18, 13, 2.2f, 0xFFFFFFFF);
		petit(g, "Fermer", L - 74, 13, 58, CLAIR, CREME, this::onClose);

		// À gauche, le joueur.
		plaque(g, 16, 42, 176, 302, 0xF21D2333, GIVRE, 0xFF161B28);
		var c = minecraft.getConnection();
		var i = c == null ? null : c.getPlayerInfo(nom);
		plaque(g, 56, 56, 96, 96, 0xFF0C0E16, la ? VERT : CLAIR, 0xFF161B28);
		if (i != null) tete(g, i.getProfile().id(), 64, 64, 80); else milieu(g, "Hors ligne", 56, 56, 96, 96, SABLE);
		float k = Math.min(1.8f, 156f / Math.max(1, largeur(nom)));
		grand(g, nom, 104 - Math.round(largeur(nom) * k / 2), 162, k, CREME);
		String grade = o.get("grade").getAsString();
		int e = largeur(grade) + 6 + (gele ? largeur("Gelé") + 10 : 0), x = 104 - e / 2;
		x += etiquette(g, grade, x, 184, o.get("fond").getAsString(), o.get("encre").getAsString()) + 4;
		if (gele) etiquette(g, "Gelé", x, 184, "#c6eef5", "#14252b");
		if (la) {
			jauge(g, "vie", o.get("vie").getAsInt(), 208, 0xFFE23B3B, 0xFFFF8A7A);
			jauge(g, "faim", o.get("faim").getAsInt(), 226, 0xFFD98A2F, 0xFFFFD98A);
		}
		texte(g, couper(o.get("ou").getAsString(), 152), 28, 250, SABLE);
		texte(g, couper(o.get("bilan").getAsString(), 152), 28, 264, SABLE);
		petit(g, "Retirer le mute", 28, 316, 152, CLAIR, CREME, agir("demute", true));

		// Au milieu, ce qu'on peut faire.
		plaque(g, 200, 42, 204, 302, 0xF21D2333, CLAIR, 0xFF161B28);
		grand(g, "Agir", 212, 52, 1.4f, OR);
		String[][] a = {{"minecraft:ender_pearl", "Aller le voir", "voir"}, {"minecraft:lead", "Ramener ici", "ramener"}, {"minecraft:packed_ice", gele ? "Dégeler" : "Geler", "geler"}, {"minecraft:golden_apple", "Soigner", "soigner"}, {"minecraft:bundle", "Inventaire", "inventaire"}, {"minecraft:ender_chest", "Coffre Ender", "coffre"}};
		for (int n = 0; n < 6; n++) {
			int px = 212 + n % 2 * 92, py = 72 + n / 2 * 54;
			boolean ferme = n < 2 || n > 3;
			carte(g, px, py, 88, 50, !la ? 0xFF181D2B : n == 2 && gele ? 0xFF2F7F95 : BOIS, n == 2 && gele ? GIVRE : CLAIR, la ? agir(a[n][2], ferme) : null);
			objet(g, a[n][0], px + 31, py + 5, 1.6f);
			milieu(g, a[n][1], px, py + 34, 88, 12, la ? CREME : 0xFF7C89AD);
		}
		grand(g, "Sur moi", 212, 239, 1.4f, OR);
		String[][] m = {{"minecraft:glass", "Invisible", "invisible"}, {"minecraft:spyglass", o.get("spectateur").getAsBoolean() ? "Revenir en survie" : "Mode spectateur", "spectateur"}, {"minecraft:diamond_ore", o.get("xray").getAsBoolean() ? "Couper le xray" : "Xray", "xray"}};
		for (int n = 0; n < 3; n++) {
			int py = 256 + n * 28;
			carte(g, 212, py, 180, 26, BOIS, CLAIR, agir(m[n][2], true));
			objet(g, m[n][0], 220, py + 5, 1);
			texte(g, m[n][1], 244, py + 9, CREME);
		}

		// À droite, les sanctions, en trois temps.
		int s = 412, w = 212;
		plaque(g, s, 42, w, 302, 0xF21D2333, VIF, 0xFF161B28);
		grand(g, "Sanctionner", s + 12, 52, 1.4f, 0xFFFFB09A);
		texte(g, "1. La raison", s + 12, 74, SABLE);
		choix(g, s + 12, 86, w - 24, RAISONS, RAISONS, raison, true);
		texte(g, "2. La durée, pour un mute ou un ban", s + 12, 134, SABLE);
		String[] ids = new String[6], noms = new String[6];
		for (int n = 0; n < 6; n++) { ids[n] = DUREES[n][0]; noms[n] = DUREES[n][1]; }
		choix(g, s + 12, 146, w - 24, ids, noms, duree, false);
		texte(g, "3. La sanction, en deux clics", s + 12, 194, SABLE);
		String[][] b = {{"minecraft:bell", "Avertir", "avertir"}, {"minecraft:oak_door", "Expulser", "expulser"}, {"minecraft:string", "Rendre muet", "mute"}, {"minecraft:barrier", "Bannir", "ban"}};
		for (int n = 0; n < 4; n++) {
			int py = 206 + n * 33;
			String q = b[n][2];
			boolean sur = confirmer.equals(q);
			Runnable clic = () -> { if (confirmer.equals(q)) agir(q, true).run(); else confirmer = q; };
			carte(g, s + 12, py, w - 24, 30, sur ? AMBRE : n == 3 ? 0xFF6E2A2C : BOIS, sur ? OR : n == 3 ? VIF : CLAIR, clic);
			objet(g, b[n][0], s + 20, py + 7, 1);
			grand(g, sur ? "Clique encore pour valider" : b[n][1], s + 46, py + 11, 1, sur ? ENCRE : CREME);
		}
	}

	private static void jauge(GuiGraphicsExtractor g, String icone, int v, int y, int plein, int reflet) {
		icone(g, icone, 28, y - 2, 12);
		barre(g, 46, y, 110, 7, v / 20f, 0xFF0C0E16, plein, reflet);
		droite(g, "" + v, 180, y, CREME);
	}

	private void choix(GuiGraphicsExtractor g, int x, int y, int w, String[] ids, String[] noms, String actuel, boolean r) {
		int cw = (w - 8) / 3;
		for (int k = 0; k < ids.length; k++) {
			String id = ids[k];
			boolean c = id.equals(actuel);
			petit(g, noms[k], x + k % 3 * (cw + 4), y + k / 3 * 21, cw, c ? AMBRE : CLAIR, c ? ENCRE : CREME, () -> { if (r) raison = id; else duree = id; confirmer = ""; });
		}
	}
}
