package fr.cabane.client;

import static fr.cabane.client.Dessin.*;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import fr.cabane.Xray;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.phys.AABB;

/** Dessine à travers la roche les minerais que le serveur envoie à un modérateur, avec leur légende. */
final class VueXray {
	/** x, y, z et type de chaque minerai. */
	static int[][] blocs = {};

	static void recevoir(JsonObject o) {
		JsonArray l = o.has("blocs") ? o.getAsJsonArray("blocs") : new JsonArray();
		int[][] n = new int[l.size()][];
		for (int i = 0; i < n.length; i++) {
			int v = l.get(i).getAsInt();
			n[i] = new int[] {o.get("x").getAsInt() + (v & 63) - Xray.R, o.get("y").getAsInt() + (v >> 6 & 63) - Xray.R, o.get("z").getAsInt() + (v >> 12 & 63) - Xray.R, v >> 18};
		}
		blocs = n;
	}

	static void instant(Minecraft m) {
		if (blocs.length == 0 || m.level == null) return;
		try (var t = m.collectPerTickGizmos()) {
			for (int[] b : blocs) Gizmos.cuboid(new AABB(b[0], b[1], b[2], b[0] + 1, b[1] + 1, b[2] + 1), GizmoStyle.strokeAndFill(0xFF000000 | Xray.TEINTES[b[3]], 2, 0x50000000 | Xray.TEINTES[b[3]])).setAlwaysOnTop();
		}
	}

	static void legende(GuiGraphicsExtractor g) {
		int[] n = new int[Xray.NOMS.length];
		int lignes = 0;
		for (int[] b : blocs) if (n[b[3]]++ == 0) lignes++;
		int y = Math.max(g.guiHeight() / 2 - lignes * 6, 104), x = g.guiWidth() - 8;
		for (int i = 0; i < n.length; i++) {
			if (n[i] == 0) continue;
			bloc(g, x - 7, y, 7, 7, 0xFF000000 | Xray.TEINTES[i]);
			Hud.ombreDroite(g, Xray.NOMS[i] + " " + n[i], x - 12, y, CREME);
			y += 12;
		}
	}
}
