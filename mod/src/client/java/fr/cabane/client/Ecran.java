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

/** Base des écrans : un plan de taille fixe, réduit au besoin pour tenir dans la fenêtre, et des zones cliquables redéclarées à chaque image. */
abstract class Ecran extends Screen {
	static final int L = 500, H = 304;

	private record Zone(int x, int y, int w, int h, Runnable clic) {}

	private final List<Zone> zones = new ArrayList<>();
	int sx, sy, defile;
	private float k = 1;

	Ecran(String titre) { super(Component.literal(titre)); }

	@Override public boolean isPauseScreen() { return false; }

	private double vers(double v, int taille, int plan) { return (v - (taille - plan * k) / 2) / k; }

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		k = Math.min(1, Math.min(width / (L + 12f), height / (H + 12f)));
		sx = (int) vers(g.mouseX(), width, L);
		sy = (int) vers(g.mouseY(), height, H);
		zones.clear();
		g.pose().pushMatrix();
		g.pose().translate((width - L * k) / 2, (height - H * k) / 2);
		g.pose().scale(k);
		dessiner(g);
		g.pose().popMatrix();
	}

	abstract void dessiner(GuiGraphicsExtractor g);

	boolean sur(int x, int y, int w, int h) { return sx >= x && sx < x + w && sy >= y && sy < y + h; }

	/** Fond de bouton. Rend vrai si la souris est dessus. */
	boolean bouton(GuiGraphicsExtractor g, int x, int y, int w, int h, int fond, int bas, Runnable clic) {
		boolean s = clic != null && sur(x, y, w, h);
		bloc(g, x, y, w, h, s ? melange(fond) : fond);
		if (bas != 0) bloc(g, x, y + h - 2, w, 2, bas);
		if (clic != null) zones.add(new Zone(x, y, w, h, clic));
		return s;
	}

	private static int melange(int c) {
		int r = 0xFF;
		for (int d = 16; d >= 0; d -= 8) { int v = c >> d & 255; r = r << 8 | v + (255 - v) / 6; }
		return r;
	}

	void petit(GuiGraphicsExtractor g, String s, int x, int y, int w, int fond, int encre, Runnable clic) {
		bouton(g, x, y, w, 16, clic == null ? 0xFF33271D : fond, 0, clic);
		String t = couper(s, w - 4);
		texte(g, t, x + (w - largeur(t)) / 2, y + 3, clic == null ? 0xFF9A8468 : encre);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean deux) {
		int x = (int) vers(e.x(), width, L), y = (int) vers(e.y(), height, H);
		for (Zone z : List.copyOf(zones)) if (x >= z.x && x < z.x + z.w && y >= z.y && y < z.y + z.h) {
			minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1f));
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
