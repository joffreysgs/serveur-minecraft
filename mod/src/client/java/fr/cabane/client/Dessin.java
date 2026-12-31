package fr.cabane.client;

import java.util.Locale;
import java.util.UUID;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/** Palette et formes de Hautebrume : nuit, pierre, ambre, fleur et brume. */
final class Dessin {
	static final int NUIT = 0xFF1D2333, BOIS = 0xFF2A3249, CLAIR = 0xFF3D4867, SURVOL = 0xFF5B6A92, MOUSSE = 0xFF4F9A4A, VERT = 0xFFA6E06A, AMBRE = 0xFFE59A2F, OCRE = 0xFFB06A1E,
		ROUGE = 0xFFB23F3A, VIF = 0xFFE0564A, CREME = 0xFFF2F5FC, SABLE = 0xFFB9C3DC, GIVRE = 0xFF8FE8FF, FLEUR = 0xFFEEA6C8, ETEINT = 0xFF232A3D, ENCRE = 0xFF1A1620;
	private static final FontDescription POLICE = new FontDescription.Resource(Identifier.fromNamespaceAndPath("cabane", "jersey"));

	static int hex(String s) { return 0xFF000000 | Integer.parseInt(s.substring(1), 16); }

	static String nombre(long n) { return String.format(Locale.FRANCE, "%,d", n).replace('\u202f', ' ').replace('\u00a0', ' '); }

	static Component mot(String s) { return Component.literal(s).withStyle(st -> st.withFont(POLICE)); }

	static int largeur(String s) { return CabaneClient.jeu().font.width(mot(s)); }

	static void bloc(GuiGraphicsExtractor g, int x, int y, int w, int h, int c) { g.fill(x, y, x + w, y + h, c); }

	static void texte(GuiGraphicsExtractor g, String s, int x, int y, int c) { g.text(CabaneClient.jeu().font, mot(s), x, y, c, false); }

	static void droite(GuiGraphicsExtractor g, String s, int x, int y, int c) { texte(g, s, x - largeur(s), y, c); }

	static void grand(GuiGraphicsExtractor g, String s, int x, int y, float k, int c) {
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(k);
		texte(g, s, 0, 0, c);
		g.pose().popMatrix();
	}

	static String couper(String s, int max) {
		if (largeur(s) <= max) return s;
		while (s.length() > 1 && largeur(s + "…") > max) s = s.substring(0, s.length() - 1);
		return s + "…";
	}

	static void icone(GuiGraphicsExtractor g, String nom, int x, int y, int t) {
		g.blit(GuiPipeline.TEXTURED, Identifier.fromNamespaceAndPath("cabane", "textures/icone/" + nom + ".png"), x, y, 0, 0, t, t, 12, 12, 12, 12);
	}

	static int etiquette(GuiGraphicsExtractor g, String s, int x, int y, String fond, String encre) {
		int w = largeur(s) + 6;
		bloc(g, x, y, w, 11, hex(fond));
		texte(g, s, x + 3, y + 1, hex(encre));
		return w;
	}

	static void barre(GuiGraphicsExtractor g, int x, int y, int w, int h, float part, int fond, int plein, int reflet) {
		bloc(g, x, y, w, h, fond);
		int p = Math.round(w * Math.clamp(part, 0f, 1f));
		bloc(g, x, y, p, h, plein);
		bloc(g, x, y, p, Math.max(1, h / 4), reflet);
	}

	static void tete(GuiGraphicsExtractor g, UUID id, int x, int y, int t) {
		PlayerInfo i = CabaneClient.jeu().getConnection() == null ? null : CabaneClient.jeu().getConnection().getPlayerInfo(id);
		if (i == null) { bloc(g, x, y, t, t, CLAIR); return; }
		Identifier peau = i.getSkin().body().texturePath();
		g.blit(GuiPipeline.TEXTURED, peau, x, y, 8, 8, t, t, 8, 8, 64, 64);
		g.blit(GuiPipeline.TEXTURED, peau, x, y, 40, 8, t, t, 8, 8, 64, 64);
	}

	static ItemStack objet(String id) { return new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(id))); }
}
