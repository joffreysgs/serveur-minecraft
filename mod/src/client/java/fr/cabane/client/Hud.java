package fr.cabane.client;

import static fr.cabane.client.Dessin.*;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import fr.cabane.Creatures;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** L'affichage en jeu : barre du bas, boussole, boss, pièces et quête. */
final class Hud {
	private static final int INK = 0xFF12151F, FOND = 0xFF0C0E16;

	static void enregistrer() {
		HudElementRegistry.replaceElement(VanillaHudElements.HOTBAR, v -> ici(v, Hud::barre));
		for (Identifier i : List.of(VanillaHudElements.HEALTH_BAR, VanillaHudElements.FOOD_BAR, VanillaHudElements.INFO_BAR, VanillaHudElements.INFO_BAR_FOREGROUND, VanillaHudElements.EXPERIENCE_LEVEL)) HudElementRegistry.replaceElement(i, v -> ici(v, g -> { }));
		// Ce que le jeu pose au-dessus de la barre monte d'un cran pour ne pas la toucher.
		for (Identifier i : List.of(VanillaHudElements.ARMOR_BAR, VanillaHudElements.AIR_BAR, VanillaHudElements.HELD_ITEM_TOOLTIP, VanillaHudElements.OVERLAY_MESSAGE)) HudElementRegistry.replaceElement(i, v -> ici(v, g -> {
			g.pose().pushMatrix();
			g.pose().translate(0, -9);
			v.extractRenderState(g);
			g.pose().popMatrix();
		}));
		HudElementRegistry.replaceElement(VanillaHudElements.PLAYER_LIST, v -> ici(v, Hud::liste));
		HudElementRegistry.attachElementAfter(VanillaHudElements.SCOREBOARD, Identifier.fromNamespaceAndPath("cabane", "panneau"), g -> { if (CabaneClient.hud != null) haut(g); });
	}

	private static HudElement ici(HudElement jeu, HudElement nous) {
		return g -> { if (CabaneClient.hud == null) jeu.extractRenderState(g); else nous.extractRenderState(g); };
	}

	/** Texte lisible sur n'importe quel décor. */
	private static void ombre(GuiGraphicsExtractor g, String s, int x, int y, int c) { texte(g, s, x + 1, y + 1, 0xC0000000); texte(g, s, x, y, c); }

	private static void ombreDroite(GuiGraphicsExtractor g, String s, int x, int y, int c) { ombre(g, s, x - largeur(s), y, c); }

	private static void losange(GuiGraphicsExtractor g, int cx, int cy, int r) {
		for (int j = -r; j <= r; j++) { int w = r - Math.abs(j); bloc(g, cx - w, cy + j, 2 * w + 1, 1, INK); }
		for (int j = 1 - r; j < r; j++) { int w = r - 1 - Math.abs(j); bloc(g, cx - w, cy + j, 2 * w + 1, 1, j < 0 ? AMBRE : OCRE); }
		for (int j = 3 - r; j < r - 2; j++) { int w = r - 3 - Math.abs(j); bloc(g, cx - w, cy + j, 2 * w + 1, 1, j < 0 ? BOIS : NUIT); }
	}

	/** Deux ailes de part et d'autre du niveau, puis les neuf cases. */
	private static void barre(GuiGraphicsExtractor g) {
		Minecraft m = CabaneClient.jeu();
		LocalPlayer p = m.player;
		if (p == null || p.isSpectator()) return;
		int x0 = g.guiWidth() / 2 - 95, y = g.guiHeight() - 24;
		bloc(g, x0 - 1, y - 1, 192, 24, INK);
		bloc(g, x0, y, 190, 22, BOIS);
		for (int i = 0; i < 9; i++) { int x = x0 + 1 + i * 21; bloc(g, x, y + 1, 20, 20, 0xFF141826); bloc(g, x, y + 20, 20, 1, CLAIR); bloc(g, x + 19, y + 1, 1, 20, CLAIR); }
		bloc(g, x0, y, 190, 1, AMBRE);
		bloc(g, x0, y + 21, 190, 1, 0xFF6B3F14);
		int choix = p.getInventory().getSelectedSlot(), sx = x0 + choix * 21;
		cadre(g, sx - 1, y - 1, 24, 24, 0xFFFFCF70, OCRE);
		cadre(g, sx, y, 22, 22, AMBRE, OCRE);
		for (int i = 0; i < 9; i++) objet(g, p, p.getInventory().getItem(i), x0 + 3 + i * 21, y + 3);
		ItemStack gauche = p.getOffhandItem();
		if (!gauche.isEmpty()) { bloc(g, x0 - 29, y - 1, 24, 24, INK); bloc(g, x0 - 28, y, 22, 22, NUIT); objet(g, p, gauche, x0 - 25, y + 3); }
		if (p.isCreative()) return;
		bloc(g, x0 - 1, y - 4, 192, 3, INK);
		bloc(g, x0, y - 3, Math.round(190 * p.experienceProgress), 1, VERT);
		float vie = p.getHealth(), plus = p.getAbsorptionAmount(), max = p.getMaxHealth();
		int f = p.getFoodData().getFoodLevel();
		aile(g, x0 + 8, y - 11, vie / max, false, 0xFFFF8A7A, 0xFFE23B3B, 0xFF9C1F2C);
		if (plus > 0) bloc(g, x0 + 8, y - 11, Math.round(74 * Math.min(1, plus / max)), 2, 0xFFFFD35A);
		aile(g, x0 + 107, y - 11, f / 20f, true, 0xFFFFD98A, 0xFFD98A2F, 0xFF8F4F16);
		icone(g, "vie", x0 - 3, y - 14, 10);
		icone(g, "faim", x0 + 183, y - 14, 10);
		ombreDroite(g, "" + (int) Math.ceil(vie + plus), x0 - 5, y - 13, 0xFFFFB0A6);
		ombre(g, "" + f, x0 + 195, y - 13, 0xFFFFD98A);
		losange(g, x0 + 95, y - 9, 12);
		String n = "" + p.experienceLevel;
		texte(g, n, x0 + 96 - largeur(n) / 2, y - 13, 0xFFFFF0C0);
	}

	private static void cadre(GuiGraphicsExtractor g, int x, int y, int w, int h, int clair, int sombre) {
		bloc(g, x, y, w, 1, clair); bloc(g, x, y, 1, h, clair); bloc(g, x, y + h - 1, w, 1, sombre); bloc(g, x + w - 1, y, 1, h, sombre);
	}

	private static void objet(GuiGraphicsExtractor g, LocalPlayer p, ItemStack s, int x, int y) {
		if (s.isEmpty()) return;
		g.item(p, s, x, y, 0);
		g.itemDecorations(CabaneClient.jeu().font, s, x, y);
	}

	private static void aile(GuiGraphicsExtractor g, int x, int y, float part, boolean droite, int clair, int plein, int sombre) {
		bloc(g, x - 2, y - 2, 78, 9, INK);
		bloc(g, x, y, 74, 5, FOND);
		int n = Math.round(74 * Math.clamp(part, 0, 1)), a = droite ? x + 74 - n : x;
		bloc(g, a, y, n, 5, plein);
		bloc(g, a, y, n, 1, clair);
		bloc(g, a, y + 4, n, 1, sombre);
		for (int k = 1; k < 10; k++) bloc(g, x + k * 7 + 3, y, 1, 5, INK);
	}

	private static final String[] VENTS = {"S", "SO", "O", "NO", "N", "NE", "E", "SE"};

	private static void haut(GuiGraphicsExtractor g) {
		Minecraft m = CabaneClient.jeu();
		LocalPlayer p = m.player;
		if (p == null) return;
		JsonObject h = CabaneClient.hud;
		LivingEntity boss = boss(m, p);
		if (boss != null) boss(g, boss); else boussole(g, p, h);
		int x = g.guiWidth() - 8, y = 8;
		icone(g, "piece", x - 11, y, 11);
		ombreDroite(g, nombre(h.get("pieces").getAsLong()), x - 15, y + 1, 0xFFFFE08A);
		String parcelle = h.get("parcelle").getAsString();
		if (!parcelle.isEmpty()) ombreDroite(g, parcelle, x, y += 14, VERT);
		if (h.get("cadeau").getAsBoolean()) ombreDroite(g, "Cadeau du jour : touche H", x, y += 14, AMBRE);
		if (!h.has("quete")) return;
		JsonObject q = h.getAsJsonObject("quete");
		int fait = q.get("fait").getAsInt(), cible = q.get("cible").getAsInt();
		y = Math.max(y + 26, g.guiHeight() / 3);
		ombreDroite(g, "Quête du jour", x, y, 0xFFFFD98A);
		ombreDroite(g, q.get("texte").getAsString(), x, y + 12, CREME);
		bloc(g, x - 75, y + 25, 75, 5, INK);
		barre(g, x - 74, y + 26, 73, 3, fait / (float) cible, FOND, 0xFFFFC83A, 0xFFFFF0B0);
		ombreDroite(g, fait + " sur " + cible, x - 80, y + 23, SABLE);
	}

	private static void boussole(GuiGraphicsExtractor g, LocalPlayer p, JsonObject h) {
		int c = g.guiWidth() / 2, w = 88;
		for (int i = 0; i < w; i++) {
			int a = Math.min(200, (w - i) * 8), b = Math.min(255, (w - i) * 6);
			for (int s : new int[] {c - i - 1, c + i}) { bloc(g, s, 5, 1, 11, a << 24 | 0x12151F); bloc(g, s, 16, 1, 1, b << 24 | 0xE59A2F); }
		}
		for (int k = 0; k < 24; k++) {
			float d = net.minecraft.util.Mth.wrapDegrees(k * 15 - p.getYRot());
			int x = c + Math.round(d * 1.1f);
			if (Math.abs(x - c) > w - 14) continue;
			if (k % 3 == 0) { String v = VENTS[k / 3]; texte(g, v, x - largeur(v) / 2, 6, CREME); }
			bloc(g, x, k % 3 == 0 ? 13 : 14, 1, k % 3 == 0 ? 3 : 2, 0xD2DFE6F5);
		}
		for (int k = 0; k < 3; k++) bloc(g, c - 2 + k, 17 + k, 5 - 2 * k, 1, 0xFFFFCF70);
		String pos = p.getBlockX() + " " + p.getBlockY() + " " + p.getBlockZ();
		ombre(g, pos, c - largeur(pos) / 2, 22, SABLE);
	}

	private static final List<String> BOSS = List.of("gardien", "seigneur", "bete", "reine", "roi_os");

	private static LivingEntity boss(Minecraft m, LocalPlayer p) {
		LivingEntity b = null;
		for (Entity e : m.level.entitiesForRendering()) if (e instanceof LivingEntity l && l.isAlive() && BOSS.stream().anyMatch(n -> Creatures.TYPES.get(n) == e.getType()) && e.distanceTo(p) < 64 && (b == null || e.distanceTo(p) < b.distanceTo(p))) b = l;
		return b;
	}

	private static float vieBoss;

	private static void boss(GuiGraphicsExtractor g, LivingEntity b) {
		float part = b.getHealth() / b.getMaxHealth();
		// La barre glisse vers sa vraie valeur au lieu de sauter.
		vieBoss = Math.abs(vieBoss - part) > .5f ? part : vieBoss + (part - vieBoss) * .15f;
		int w = 216, x = g.guiWidth() / 2 - w / 2, y = 12;
		for (int k = 0; k < 4; k++) { int t = 9 - 2 * k; bloc(g, x - 7 - 3 * k, y + 4 - t / 2, 2, t, k < 1 ? 0xFFFFCF70 : k < 3 ? AMBRE : OCRE); bloc(g, x + w + 5 + 3 * k, y + 4 - t / 2, 2, t, k < 1 ? 0xFFFFCF70 : k < 3 ? AMBRE : OCRE); }
		bloc(g, x - 4, y - 3, w + 8, 15, INK);
		cadre(g, x - 3, y - 2, w + 6, 13, 0xFFFFCF70, OCRE);
		barre(g, x, y, w, 9, vieBoss, FOND, 0xFF9A4BE8, 0xFFDCAAFF);
		for (int k = 1; k < 3; k++) { bloc(g, x + w * k / 3 - 2, y - 3, 5, 15, INK); bloc(g, x + w * k / 3 - 1, y - 2, 3, 13, AMBRE); }
		String n = b.getDisplayName().getString(), v = nombre((long) Math.ceil(b.getHealth()));
		grand(g, n, x + w / 2 - Math.round(largeur(n) * .65f) + 1, y + 16, 1.3f, 0xC0000000);
		grand(g, n, x + w / 2 - Math.round(largeur(n) * .65f), y + 15, 1.3f, 0xFFF0D8FF);
		ombreDroite(g, v, x + w, y + 15, SABLE);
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
		bloc(g, x, y + 34, w, 3, AMBRE);
		bloc(g, x, y + 37, w, 24 + rangs * 24, 0xF01D2333);
		grand(g, couper(h.get("serveur").getAsString(), 110), x + 12, y + 9, 1.8f, CREME);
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
