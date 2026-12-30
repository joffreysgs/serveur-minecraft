package fr.cabane;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** Entrée et sortie du monde des arènes, commun aux duels et aux boss. */
final class Arene {
	static final String DIM = "cabane:arenes";
	static final int SOL = 64;

	static boolean dedans(ServerPlayer p) { return Outils.dimension(p).equals(DIM); }

	/** Note tout ce qu'il faudra rendre, l'écrit sur le disque, et seulement ensuite touche au joueur. */
	static void entrer(ServerPlayer p, boolean viderSac) {
		Donnees.Joueur j = Donnees.de(p);
		j.avantArene = Outils.ici(p);
		j.modeAvant = p.gameMode.getGameModeForPlayer().getName();
		if (viderSac) j.sac = lireSac(p);
		Donnees.sauver();
		if (viderSac) p.getInventory().clearContent();
		String n = Outils.nom(p);
		Outils.run("ride " + n + " dismount");
		Outils.run("effect clear " + n);
		Outils.run("gamemode adventure " + n);
		soigner(p);
	}

	/** Rend l'inventaire. Le sac reste noté jusqu'à ce que le jeu ait enregistré le joueur : une coupure ne fait rien perdre. */
	static void rendre(ServerPlayer p) {
		Donnees.Joueur j = Donnees.de(p);
		if (j.sac != null) remettreSac(p, j.sac);
	}

	static void sortir(ServerPlayer p) {
		Donnees.Joueur j = Donnees.de(p);
		String n = Outils.nom(p);
		Outils.run("effect clear " + n);
		Outils.immobiliser(n, j.gele);
		soigner(p);
		rendre(p);
		if (j.avantArene != null) Outils.aller(p, j.avantArene);
		Outils.run("gamemode " + (j.modeAvant == null ? "survival" : j.modeAvant) + " " + n);
		if (j.sac != null) Outils.serveur.getPlayerList().saveAll();
		j.sac = null;
		j.avantArene = null;
		j.modeAvant = null;
		Donnees.sauver();
	}

	static void soigner(ServerPlayer p) {
		p.setHealth(p.getMaxHealth());
		p.getFoodData().setFoodLevel(20);
		p.clearFire();
	}

	static ServerLevel monde() {
		return Outils.serveur.getLevel(ResourceKey.create(Registries.DIMENSION, Reseau.id("arenes")));
	}

	static void remplir(int x1, int y1, int z1, int x2, int y2, int z2, String bloc) {
		Outils.run("execute in " + DIM + " run fill " + x1 + " " + y1 + " " + z1 + " " + x2 + " " + y2 + " " + z2 + " minecraft:" + bloc);
	}

	/** Une arène carrée : sol, murs, éclairage, et une cloche invisible pour qu'on ne puisse pas en sortir. */
	static void batir(int cx, int cz, int r, String sol, String bord, String mur, String lampe) {
		ServerLevel m = monde();
		for (int x = (cx - r) >> 4; x <= (cx + r) >> 4; x++) for (int z = (cz - r) >> 4; z <= (cz + r) >> 4; z++) m.getChunk(x, z);
		remplir(cx - r, SOL - 2, cz - r, cx + r, SOL - 2, cz + r, "bedrock");
		remplir(cx - r, SOL - 1, cz - r, cx + r, SOL - 1, cz + r, sol);
		remplir(cx - 4, SOL - 1, cz - 4, cx + 4, SOL - 1, cz + 4, bord);
		for (int h = 0; h < 14; h++) {
			String b = h < 4 ? mur : h == 4 ? lampe : "barrier";
			int y = SOL + h;
			remplir(cx - r, y, cz - r, cx + r, y, cz - r, b);
			remplir(cx - r, y, cz + r, cx + r, y, cz + r, b);
			remplir(cx - r, y, cz - r, cx - r, y, cz + r, b);
			remplir(cx + r, y, cz - r, cx + r, y, cz + r, b);
		}
		remplir(cx - r, SOL + 14, cz - r, cx + r, SOL + 14, cz + r, "barrier");
		int k = r / 2 + 1;
		for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2) {
			remplir(cx + sx * k, SOL, cz + sz * k, cx + sx * k + 1, SOL + 2, cz + sz * k + 1, mur);
			remplir(cx + sx * k, SOL + 3, cz + sz * k, cx + sx * k + 1, SOL + 3, cz + sz * k + 1, lampe);
		}
	}

	private static RegistryOps<JsonElement> ops() { return Outils.serveur.registryAccess().createSerializationContext(JsonOps.INSTANCE); }

	private static JsonArray lireSac(ServerPlayer p) {
		JsonArray sac = new JsonArray();
		Inventory inv = p.getInventory();
		for (int i = 0; i < inv.getContainerSize(); i++) {
			ItemStack s = inv.getItem(i);
			// Une erreur ici interrompt l'entrée avant que l'inventaire soit vidé.
			sac.add(s.isEmpty() ? JsonNull.INSTANCE : ItemStack.CODEC.encodeStart(ops(), s).getOrThrow());
		}
		return sac;
	}

	private static void remettreSac(ServerPlayer p, JsonArray sac) {
		Inventory inv = p.getInventory();
		inv.clearContent();
		for (int i = 0; i < sac.size() && i < inv.getContainerSize(); i++) {
			if (!sac.get(i).isJsonNull()) inv.setItem(i, ItemStack.CODEC.parse(ops(), sac.get(i)).getOrThrow());
		}
		inv.setChanged();
	}
}
