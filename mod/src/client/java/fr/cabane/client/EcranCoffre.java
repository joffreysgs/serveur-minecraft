package fr.cabane.client;

import static fr.cabane.client.Dessin.*;

import fr.cabane.Coffres;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.WritableRegistry;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Un coffre à runes ouvert : ses cases à gauche, ses runes et l'objet en réparation à droite. */
final class EcranCoffre extends AbstractContainerScreen<Coffres.Menu> {
	private static final int VIOLET = 0xFFB070FF, LILAS = 0xFFD9B8FF, NOIR = 0xFF0C0E16, DROITE = Coffres.Menu.RUNES_X - 3, W = 124, ECLAT = 24;

	private final Coffres.Sorte sorte;
	/** Les objets à l'instant d'avant, pour voir passer une réparation. */
	private List<ItemStack> avant = List.of();
	int soignee = -1;
	private int points, utilisee = -1, eclat;
	/** Secondes avant que l'objet soit comme neuf, ou -1 sans rune. */
	private long attente = -1;
	private int ensuite = -1;

	EcranCoffre(Coffres.Menu m, Inventory inv, Component titre, Coffres.Sorte s) {
		super(m, inv, titre, DROITE + W + 7, 119 + s.rangees * 18);
		sorte = s;
	}

	static void enregistrer() {
		// Le registre refuse deux fois la même valeur : chaque fabrique retient sa sorte.
		for (Coffres.Sorte s : Coffres.Sorte.values()) MenuScreens.<Coffres.Menu, EcranCoffre>register((WritableRegistry<MenuScreens.ScreenConstructor<?, ?>>) BuiltInClientRegistries.MENU_SCREEN, s.menu, (m, inv, titre) -> new EcranCoffre(m, inv, titre, s));
	}

	private ItemStack objet(int i) { return menu.getSlot(i).getItem(); }

	@Override
	protected void containerTick() {
		if (eclat > 0 && --eclat == 0) soignee = utilisee = -1;
		List<ItemStack> l = new ArrayList<>(menu.getItems().subList(0, sorte.total()));
		for (int i = 0; i < avant.size(); i++) {
			ItemStack a = avant.get(i), b = l.get(i);
			if (a.isEmpty() || a.getItem() != b.getItem()) continue;
			int gain = a.getDamageValue() - b.getDamageValue();
			if (i < sorte.cases() && gain > 0) { soignee = i; points = gain; eclat = ECLAT; }
			if (i >= sorte.cases() && a.getDamageValue() == 0 && gain < 0) { utilisee = i; eclat = ECLAT; }
		}
		avant = l;
		// On rejoue la suite sur une copie : le temps affiché suit exactement la règle du serveur.
		int c = menu.cible.get(0);
		attente = -1;
		if (c < 0 || !Coffres.abime(l.get(c))) return;
		ensuite = Coffres.plusAbime(l, sorte.cases(), c);
		List<ItemStack> copie = l.stream().map(ItemStack::copy).toList();
		SimpleContainerData cible = new SimpleContainerData(1);
		cible.set(0, c);
		long t = 0, d;
		while (Coffres.abime(copie.get(c)) && (d = Coffres.pas(copie, sorte, cible, Long.MAX_VALUE)) > 0) t += d;
		if (!Coffres.abime(copie.get(c))) attente = t;
	}

	private static String duree(long secondes) {
		long m = Math.max(1, (secondes + 59) / 60);
		return m < 60 ? m + " min" : m / 60 + " h" + (m % 60 == 0 ? "" : String.format(" %02d", m % 60));
	}

	private static int couleur(float vie) { return vie > .7f ? 0xFF7FE03A : vie > .35f ? 0xFFE8C23A : 0xFFE8503A; }

	@Override
	public void extractBackground(GuiGraphicsExtractor g) {
		super.extractBackground(g);
		g.pose().pushMatrix();
		g.pose().translate(leftPos, topPos);
		plaque(g, 0, 0, imageWidth, imageHeight, NUIT, CLAIR, 0xFF161B28);
		g.item(Dessin.objet("cabane:" + sorte.id), 7, 3);
		texte(g, couper(title.getString(), 145), 27, 8, CREME);
		texte(g, "Runes", DROITE + 1, 8, LILAS);
		texte(g, "Inventaire", Coffres.Menu.X, Coffres.Menu.Y + sorte.rangees * 18 + 3, SABLE);
		for (int i = 0; i < sorte.runes; i++) rune(g, i, Coffres.Menu.Y + i * Coffres.Menu.RUNE_H);
		for (Slot s : menu.slots) {
			boolean or = s.index == menu.cible.get(0) && Coffres.abime(s.getItem());
			int haut = or ? Ecran.OR : s.index >= sorte.cases() && s.index < sorte.total() ? 0xFF7A4AC0 : NOIR;
			bloc(g, s.x - 1, s.y - 1, 18, 18, haut == NOIR ? CLAIR : haut);
			if (haut == NOIR) { bloc(g, s.x - 1, s.y - 1, 17, 1, NOIR); bloc(g, s.x - 1, s.y, 1, 16, NOIR); }
			bloc(g, s.x, s.y, 16, 16, 0xFF12151F);
		}
		reparation(g, Coffres.Menu.Y + sorte.runes * Coffres.Menu.RUNE_H);
		g.pose().popMatrix();
	}

	private void rune(GuiGraphicsExtractor g, int i, int y) {
		ItemStack r = objet(sorte.cases() + i);
		int x = DROITE + 24;
		plaque(g, DROITE, y - 2, W, 20, r.isEmpty() ? 0xFF181D2B : BOIS, r.isEmpty() ? BOIS : CLAIR, 0xFF161B28);
		if (r.isEmpty()) { texte(g, "Pose une rune ici", x, y + 4, SABLE); return; }
		boolean repare = utilisee == sorte.cases() + i;
		float charge = repare ? 1 : 1 - (float) r.getDamageValue() / Coffres.VIDE;
		texte(g, repare ? "Elle répare" : charge == 1 ? "Pleine" : "Encore " + duree((r.getDamageValue() + sorte.vitesse - 1) / sorte.vitesse), x, y, charge == 1 ? LILAS : CREME);
		barre(g, x, y + 11, W - 31, 4, charge, NOIR, VIOLET, 0xFFD0A8FF);
	}

	private void reparation(GuiGraphicsExtractor g, int y) {
		int x = DROITE, h = imageHeight - 7 - y, c = menu.cible.get(0);
		plaque(g, x, y, W, h, BOIS, CLAIR, 0xFF161B28);
		ItemStack s = c < 0 ? ItemStack.EMPTY : objet(c);
		if (!Coffres.abime(s)) {
			texte(g, "Rien à réparer", x + 6, y + 6, CREME);
			texte(g, "Range ici ton", x + 6, y + 19, SABLE);
			texte(g, "équipement abîmé.", x + 6, y + 29, SABLE);
			return;
		}
		int max = s.getMaxDamage(), vie = max - s.getDamageValue();
		g.item(s, x + 5, y + 5);
		texte(g, "En réparation", x + 25, y + 4, LILAS);
		texte(g, couper(s.getHoverName().getString(), W - 30), x + 25, y + 14, CREME);
		barre(g, x + 6, y + 26, W - 12, 4, (float) vie / max, NOIR, couleur((float) vie / max), 0x60FFFFFF);
		texte(g, nombre(vie) + " sur " + nombre(max), x + 6, y + 34, CREME);
		texte(g, attente < 0 ? "Il lui faut une rune" : "À neuf dans " + duree(attente), x + 6, y + 45, attente < 0 ? 0xFFFFB59E : SABLE);
		if (h >= 72 && ensuite >= 0) texte(g, couper("Puis : " + objet(ensuite).getHoverName().getString(), W - 12), x + 6, y + 58, SABLE);
	}

	/** Les titres sont déjà dans le fond. */
	@Override protected void extractLabels(GuiGraphicsExtractor g) {}

	@Override
	public void extractContents(GuiGraphicsExtractor g) {
		super.extractContents(g);
		if (soignee < 0) return;
		Slot s = menu.getSlot(soignee);
		String t = "+" + points;
		int w = largeur(t) + 6, x = leftPos + s.x + 8 - w / 2, y = topPos + s.y - 7 - (ECLAT - eclat) / 6;
		g.nextStratum();
		bloc(g, x, y, w, 11, 0xFF7A3FD0);
		texte(g, t, x + 3, y + 1, 0xFFFFFFFF);
	}
}
