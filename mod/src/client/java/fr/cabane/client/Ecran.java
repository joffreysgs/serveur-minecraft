package fr.cabane.client;

import static fr.cabane.client.Dessin.*;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/** Base des écrans : un plan de taille fixe, ajusté à la fenêtre, et des zones cliquables redéclarées à chaque image. */
abstract class Ecran extends Screen {
	static final int L = 640, H = 360, OR = 0xFFFFCF70;

	private record Zone(int x, int y, int w, int h, Runnable clic) {}

	private final List<Zone> zones = new ArrayList<>();
	int sx, sy, defile;
	private float k = 1;

	Ecran(String titre) { super(Component.literal(titre)); }

	@Override public boolean isPauseScreen() { return false; }

	private double vers(double v, int taille, int plan) { return (v - (taille - plan * k) / 2) / k; }

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		k = Math.min(width / (float) L, height / (float) H);
		sx = (int) vers(g.mouseX(), width, L);
		sy = (int) vers(g.mouseY(), height, H);
		zones.clear();
		g.pose().pushMatrix();
		g.pose().translate((width - L * k) / 2, (height - H * k) / 2);
		g.pose().scale(k);
		// Le fond déborde du plan : aucune bande vide si la fenêtre n'est pas en 16:9.
		float c = Math.max(width / (L * k), height / (H * k));
		int w = (int) Math.ceil(L * c), h = (int) Math.ceil(H * c);
		decor(g, "fond", (L - w) / 2, (H - h) / 2, w + 1, h + 1, 640, 360);
		dessiner(g);
		g.pose().popMatrix();
	}

	abstract void dessiner(GuiGraphicsExtractor g);

	boolean sur(int x, int y, int w, int h) { return sx >= x && sx < x + w && sy >= y && sy < y + h; }

	private static int melange(int c) {
		int r = 0xFF;
		for (int d = 16; d >= 0; d -= 8) { int v = c >> d & 255; r = r << 8 | v + (255 - v) / 6; }
		return r;
	}

	/** Carte cliquable à coins coupés. Rend vrai si la souris est dessus. */
	boolean carte(GuiGraphicsExtractor g, int x, int y, int w, int h, int fond, int haut, Runnable clic) {
		boolean s = clic != null && sur(x, y, w, h);
		plaque(g, x, y, w, h, s ? melange(fond) : fond, haut, 0xFF161B28);
		if (clic != null) zones.add(new Zone(x, y, w, h, clic));
		return s;
	}

	/** Bouton doré : l'action principale. Éteint quand clic est nul. */
	void dore(GuiGraphicsExtractor g, String s, int x, int y, int w, int h, Runnable clic) {
		boolean la = clic != null;
		plaque(g, x, y, w, h, !la ? ETEINT : sur(x, y, w, h) ? 0xFFF2AB45 : AMBRE, la ? OR : CLAIR, la ? OCRE : 0xFF161B28);
		if (la) { bloc(g, x + 1, y + h - 4, w - 2, 3, OCRE); zones.add(new Zone(x, y, w, h, clic)); }
		milieu(g, s, x, y, w, la ? h - 2 : h, la ? ENCRE : 0xFF7C89AD);
	}

	void petit(GuiGraphicsExtractor g, String s, int x, int y, int w, int fond, int encre, Runnable clic) {
		carte(g, x, y, w, 18, clic == null ? ETEINT : fond, clic == null ? CLAIR : melange(melange(melange(fond))), clic);
		milieu(g, s, x, y, w, 18, clic == null ? 0xFF7C89AD : encre);
	}

	static void milieu(GuiGraphicsExtractor g, String s, int x, int y, int w, int h, int c) {
		String t = couper(s, w - 6);
		texte(g, t, x + (w - largeur(t)) / 2, y + (h - 8) / 2, c);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean deux) {
		int x = (int) vers(e.x(), width, L), y = (int) vers(e.y(), height, H);
		for (Zone z : List.copyOf(zones)) if (x >= z.x && x < z.x + z.w && y >= z.y && y < z.y + z.h) {
			minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK));
			z.clic.run();
			return true;
		}
		return super.mouseClicked(e, deux);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double dx, double dy) {
		defile = Math.max(0, defile - (int) Math.signum(dy));
		return true;
	}
}
