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
		bloc(g, 0, 0, L, H, NUIT);
		bloc(g, 0, 0, L, 56, BOIS);
		bloc(g, 0, 56, L, 3, GIVRE);
		var c = minecraft.getConnection();
		var i = c == null ? null : c.getPlayerInfo(nom);
		if (i != null) tete(g, i.getProfile().id(), 12, 8, 40); else bloc(g, 12, 8, 40, 40, CLAIR);
		grand(g, nom, 62, 9, 1.8f, CREME);
		int x = 62 + (int) (largeur(nom) * 1.8f) + 8;
		x += etiquette(g, o.get("grade").getAsString(), x, 13, o.get("fond").getAsString(), o.get("encre").getAsString()) + 4;
		if (gele) etiquette(g, "Gelé", x, 13, "#c6eef5", "#14252b");
		texte(g, o.get("ou").getAsString(), 62, 30, SABLE);
		texte(g, o.get("bilan").getAsString(), 62, 42, SABLE);
		if (la) {
			icone(g, "vie", L - 96, 20, 16); texte(g, "" + o.get("vie").getAsInt(), L - 76, 24, CREME);
			icone(g, "faim", L - 52, 20, 16); texte(g, "" + o.get("faim").getAsInt(), L - 32, 24, CREME);
		}

		grand(g, "Agir", 12, 68, 1.3f, CREME);
		String[][] a = {{"voir", "Aller le voir", "voir"}, {"ramener", "Ramener ici", "ramener"}, {"geler", gele ? "Dégeler" : "Geler", "geler"}, {"sac", "Inventaire", "inventaire"}, {"coffre", "Coffre Ender", "coffre"}, {"vie", "Soigner", "soigner"}};
		for (int k = 0; k < 6; k++) {
			int px = 12 + k % 3 * 86, py = 86 + k / 3 * 52;
			bouton(g, px, py, 82, 48, k == 2 && gele ? 0xFF2F7F95 : BOIS, 0, la ? agir(a[k][2], k < 2 || k == 3 || k == 4) : null);
			icone(g, a[k][0], px + 7, py + 7, 18);
			texte(g, a[k][1], px + 7, py + 33, la ? CREME : 0xFF7C89AD);
		}
		grand(g, "Sur moi", 12, 200, 1.3f, CREME);
		String[][] m = {{"invisible", "Invisible", "invisible"}, {"spectateur", o.get("spectateur").getAsBoolean() ? "Revenir en survie" : "Mode spectateur", "spectateur"}};
		for (int k = 0; k < 2; k++) {
			int px = 12 + k * 129;
			bouton(g, px, 218, 125, 28, BOIS, 0, agir(m[k][2], true));
			icone(g, m[k][0], px + 7, 224, 16);
			texte(g, m[k][1], px + 29, 228, CREME);
		}
		petit(g, "Retirer le mute", 12, 254, 125, CLAIR, CREME, agir("demute", true));

		int s = 280, w = L - s;
		bloc(g, s, 59, w, H - 59, 0xFF35241C);
		grand(g, "Sanctionner", s + 12, 68, 1.3f, CREME);
		texte(g, "Raison", s + 12, 88, SABLE);
		choix(g, s + 12, 99, w - 24, RAISONS, RAISONS, raison, true);
		texte(g, "Durée du mute ou du ban", s + 12, 143, SABLE);
		String[] ids = new String[6], noms = new String[6];
		for (int k = 0; k < 6; k++) { ids[k] = DUREES[k][0]; noms[k] = DUREES[k][1]; }
		choix(g, s + 12, 154, w - 24, ids, noms, duree, false);
		String[][] b = {{"avertir", "Avertir"}, {"expulser", "Expulser"}, {"muet", "Rendre muet"}, {"bannir", "Bannir"}};
		String[] act = {"avertir", "expulser", "mute", "ban"};
		int bw = (w - 29) / 2;
		for (int k = 0; k < 4; k++) {
			int px = s + 12 + k % 2 * (bw + 5), py = 208 + k / 2 * 35;
			String q = act[k];
			boolean sur = confirmer.equals(q);
			bouton(g, px, py, bw, 31, sur ? AMBRE : k == 3 ? ROUGE : 0xFF5A4531, k == 3 && !sur ? 0xFF74261A : 0, () -> { if (confirmer.equals(q)) agir(q, true).run(); else confirmer = q; });
			icone(g, b[k][0], px + 7, py + 7, 17);
			texte(g, sur ? "Confirmer" : b[k][1], px + 30, py + 11, sur ? ENCRE : CREME);
		}
		texte(g, confirmer.isEmpty() ? "Chaque sanction demande deux clics." : "Clique encore pour valider.", s + 12, 284, SABLE);
	}

	private void choix(GuiGraphicsExtractor g, int x, int y, int w, String[] ids, String[] noms, String actuel, boolean r) {
		int cw = (w - 8) / 3;
		for (int k = 0; k < ids.length; k++) {
			String id = ids[k];
			boolean c = id.equals(actuel);
			petit(g, noms[k], x + k % 3 * (cw + 4), y + k / 3 * 20, cw, c ? AMBRE : 0xFF5A4531, c ? ENCRE : CREME, () -> { if (r) raison = id; else duree = id; confirmer = ""; });
		}
	}
}
