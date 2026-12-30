package fr.cabane.client;

import static fr.cabane.client.Dessin.*;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.UUID;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;

final class Hud {
	static void enregistrer() {
		HudElementRegistry.replaceElement(VanillaHudElements.HEALTH_BAR, v -> ici(v, Hud::vie));
		HudElementRegistry.replaceElement(VanillaHudElements.FOOD_BAR, v -> ici(v, Hud::faim));
		HudElementRegistry.replaceElement(VanillaHudElements.PLAYER_LIST, v -> ici(v, Hud::liste));
		HudElementRegistry.attachElementAfter(VanillaHudElements.SCOREBOARD, Identifier.fromNamespaceAndPath("cabane", "panneau"), g -> { if (CabaneClient.hud != null) panneau(g); });
	}

	private static HudElement ici(HudElement jeu, HudElement nous) {
		return g -> { if (CabaneClient.hud == null) jeu.extractRenderState(g); else nous.extractRenderState(g); };
	}

	private static void vie(GuiGraphicsExtractor g) {
		LocalPlayer p = CabaneClient.jeu().player;
		if (p == null) return;
		int x = g.guiWidth() / 2 - 91, y = g.guiHeight() - 40;
		float v = p.getHealth(), a = p.getAbsorptionAmount();
		jauge(g, x, y, "vie", v / p.getMaxHealth(), (int) Math.ceil(v + a), 0xFF4C2620, a > 0 ? OCRE : VIF, a > 0 ? AMBRE : 0xFFF08B6E);
	}

	private static void faim(GuiGraphicsExtractor g) {
		LocalPlayer p = CabaneClient.jeu().player;
		if (p == null) return;
		int f = p.getFoodData().getFoodLevel();
		jauge(g, g.guiWidth() / 2 + 10, g.guiHeight() - 40, "faim", f / 20f, f, 0xFF4A3515, 0xFFD9952B, 0xFFFFDF8F);
	}

	private static void jauge(GuiGraphicsExtractor g, int x, int y, String icone, float part, int n, int fond, int plein, int reflet) {
		bloc(g, x, y, 81, 11, NUIT);
		icone(g, icone, x, y, 11);
		barre(g, x + 13, y + 3, 50, 5, part, fond, plein, reflet);
		droite(g, "" + n, x + 79, y + 1, CREME);
	}

	private static void panneau(GuiGraphicsExtractor g) {
		Minecraft m = CabaneClient.jeu();
		LocalPlayer p = m.player;
		if (p == null) return;
		JsonObject h = CabaneClient.hud;
		String parcelle = h.get("parcelle").getAsString();
		boolean cadeau = h.get("cadeau").getAsBoolean();
		int lignes = 5 + (parcelle.isEmpty() ? 0 : 1) + (cadeau ? 1 : 0), w = 128, haut = 22 + lignes * 13;
		int x = g.guiWidth() - w - 4, y = Math.max(28, g.guiHeight() / 2 - haut / 2 - 10);
		bloc(g, x, y, w, 17, BOIS);
		bloc(g, x, y + 17, w, 2, MOUSSE);
		bloc(g, x, y + 19, w, haut - 19, 0xE02B2119);
		grand(g, couper(h.get("serveur").getAsString(), 88), x + 6, y + 3, 1.25f, CREME);
		int l = y + 23;
		l = ligne(g, x, l, "grade", "Grade", h.get("grade").getAsString(), clair(h.get("fond").getAsString()));
		l = ligne(g, x, l, "piece", "Pièces", nombre(h.get("pieces").getAsLong()), AMBRE);
		l = ligne(g, x, l, "maison", "En ligne", h.getAsJsonArray("joueurs").size() + " sur " + h.get("max").getAsInt(), CREME);
		long t = (m.level.getOverworldClockTime() + 6000) % 24000;
		l = ligne(g, x, l, "torche", "Heure", String.format("%02d:%02d", t / 1000, t % 1000 * 60 / 1000), CREME);
		l = ligne(g, x, l, "lieux", "Position", p.getBlockX() + " " + p.getBlockY() + " " + p.getBlockZ(), CREME);
		if (!parcelle.isEmpty()) l = ligne(g, x, l, "parcelle", "Parcelle", parcelle, VERT);
		if (cadeau) ligne(g, x, l, "cadeau", "Cadeau", "touche H", AMBRE);
	}

	/** Les grades sombres restent lisibles sur le bois. */
	private static int clair(String fond) {
		int c = hex(fond), r = 0xFF;
		for (int d = 16; d >= 0; d -= 8) { int v = c >> d & 255; r = r << 8 | v + (255 - v) / 3; }
		return r;
	}

	private static int ligne(GuiGraphicsExtractor g, int x, int y, String icone, String nom, String val, int c) {
		icone(g, icone, x + 5, y - 1, 10);
		texte(g, nom, x + 18, y, SABLE);
		droite(g, couper(val, 104 - largeur(nom) - 6), x + 123, y, c);
		return y + 13;
	}

	private static void liste(GuiGraphicsExtractor g) {
		Minecraft m = CabaneClient.jeu();
		if (!m.options.keyPlayerList.isDown() || m.getConnection() == null) return;
		JsonObject h = CabaneClient.hud;
		var tous = h.getAsJsonArray("joueurs");
		int a = 0, b = 0;
		for (JsonElement e : tous) if (e.getAsJsonObject().get("equipe").getAsBoolean()) a++; else b++;
		int max = (g.guiHeight() - 70) / 24, rangs = Math.max(1, Math.min(max, Math.max(a, b))), w = Math.min(400, g.guiWidth() - 16), x = (g.guiWidth() - w) / 2, y = 12, col = (w - 36) / 2;
		bloc(g, x, y, w, 34, BOIS);
		bloc(g, x, y + 34, w, 3, MOUSSE);
		bloc(g, x, y + 37, w, 24 + rangs * 24, 0xF02B2119);
		icone(g, "maison", x + 10, y + 5, 24);
		grand(g, couper(h.get("serveur").getAsString(), 110), x + 42, y + 9, 1.8f, CREME);
		droite(g, tous.size() + " en ligne", x + w - 12, y + 7, VERT);
		droite(g, "sur " + h.get("max").getAsInt() + " places", x + w - 12, y + 19, SABLE);
		texte(g, "Équipe", x + 12, y + 44, SABLE);
		texte(g, "Joueurs", x + 24 + col, y + 44, SABLE);
		int i = 0, j = 0;
		for (JsonElement e : tous) {
			JsonObject o = e.getAsJsonObject();
			boolean eq = o.get("equipe").getAsBoolean();
			int n = eq ? i++ : j++;
			if (n >= rangs) continue;
			int px = eq ? x + 12 : x + 24 + col, py = y + 56 + n * 24;
			UUID id = UUID.fromString(o.get("id").getAsString());
			PlayerInfo info = m.getConnection().getPlayerInfo(id);
			bloc(g, px, py, col, 21, BOIS);
			tete(g, id, px + 3, py + 3, 15);
			int l = etiquette(g, o.get("grade").getAsString(), px + 23, py + 5, o.get("fond").getAsString(), o.get("encre").getAsString());
			texte(g, couper(o.get("nom").getAsString(), col - l - 66), px + 29 + l, py + 6, CREME);
			if (info != null) droite(g, info.getLatency() + " ms", px + col - 5, py + 6, SABLE);
		}
	}
}
