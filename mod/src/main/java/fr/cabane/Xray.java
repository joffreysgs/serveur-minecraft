package fr.cabane;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

/** Les minerais vus à travers la roche, pour l'équipe et en spectateur seulement. Le serveur les cherche : le mod des joueurs n'a aucun moyen de les demander. */
public final class Xray {
	/** Distance montrée. Une position relative tient dans 6 bits : ne pas dépasser 31. */
	public static final int R = 24;
	private static final int MAX = 1500;
	private static final String[] CLES = {"coal", "copper", "iron", "gold", "redstone", "lapis", "emerald", "diamond", "quartz", "debris", "ambrine", "givrine", "braisite", "astrium"};
	public static final String[] NOMS = {"Charbon", "Cuivre", "Fer", "Or", "Redstone", "Lapis", "Émeraude", "Diamant", "Quartz", "Débris antiques", "Ambrine", "Givrine", "Braisite", "Astrium"};
	public static final int[] TEINTES = {0x8A8F9C, 0xE07B4F, 0xE8C9B0, 0xFFD83A, 0xFF3B3B, 0x3F6BFF, 0x2FE36A, 0x5CF0F0, 0xF4EDE6, 0xA8664A, 0xF0A02A, 0x9FE3F5, 0xFF6A3A, 0xC08AFF};
	private static final Map<Block, Integer> TYPES = new HashMap<>();
	/** Modérateur, et vrai si c'est /xray qui l'a mis en spectateur. */
	private static final Map<UUID, Boolean> actifs = new HashMap<>();

	static {
		for (Block b : BuiltInRegistries.BLOCK) {
			String n = BuiltInRegistries.BLOCK.getKey(b).getPath();
			if (n.endsWith("_ore") || n.startsWith("minerai_") || n.equals("ancient_debris")) for (int i = 0; i < CLES.length; i++) if (n.contains(CLES[i])) TYPES.put(b, i);
		}
	}

	static void vider() { actifs.clear(); }

	static boolean actif(ServerPlayer p) { return actifs.containsKey(p.getUUID()); }

	static void basculer(ServerPlayer p) {
		Boolean entre = actifs.remove(p.getUUID());
		if (entre != null) {
			couper(p);
			if (entre && p.isSpectator()) Moderation.spectateur(p); else Outils.dire(p, "Xray coupé.");
			return;
		}
		entre = !p.isSpectator();
		if (entre) Moderation.spectateur(p);
		actifs.put(p.getUUID(), entre);
		Cabane.LOG.info("{} allume le xray en {}", Outils.nom(p), p.blockPosition());
		Outils.dire(p, "Xray allumé" + (entre ? ", tu es en spectateur. Retape /xray pour revenir là où tu étais." : ". Retape /xray pour le couper."));
		envoyer(p);
	}

	static void seconde() {
		for (UUID id : List.copyOf(actifs.keySet())) {
			ServerPlayer p = Outils.serveur.getPlayerList().getPlayer(id);
			if (p != null && p.isSpectator() && Moderation.modere(p)) { envoyer(p); continue; }
			actifs.remove(id);
			if (p != null) couper(p);
		}
	}

	private static void couper(ServerPlayer p) { Reseau.envoyer(p, "xray", new JsonObject()); }

	private static void envoyer(ServerPlayer p) {
		BlockPos c = p.blockPosition();
		List<int[]> vus = new ArrayList<>();
		for (int cx = c.getX() - R >> 4; cx <= c.getX() + R >> 4; cx++) for (int cz = c.getZ() - R >> 4; cz <= c.getZ() + R >> 4; cz++) {
			LevelChunk k = p.level().getChunkSource().getChunkNow(cx, cz);
			if (k == null) continue;
			LevelChunkSection[] s = k.getSections();
			for (int i = 0; i < s.length; i++) {
				int bas = k.getSectionYFromSectionIndex(i) << 4;
				if (bas > c.getY() + R || bas + 15 < c.getY() - R || !s[i].maybeHas(b -> TYPES.containsKey(b.getBlock()))) continue;
				for (int n = 0; n < 4096; n++) {
					Integer t = TYPES.get(s[i].getBlockState(n & 15, n >> 8, n >> 4 & 15).getBlock());
					if (t == null) continue;
					int x = (cx << 4) + (n & 15) - c.getX(), y = bas + (n >> 8) - c.getY(), z = (cz << 4) + (n >> 4 & 15) - c.getZ();
					if (Math.max(Math.abs(x), Math.max(Math.abs(y), Math.abs(z))) <= R) vus.add(new int[] {x, y, z, t});
				}
			}
		}
		vus.sort(Comparator.comparingInt(v -> v[0] * v[0] + v[1] * v[1] + v[2] * v[2]));
		JsonArray l = new JsonArray();
		for (int[] v : vus.subList(0, Math.min(MAX, vus.size()))) l.add(v[0] + R | v[1] + R << 6 | v[2] + R << 12 | v[3] << 18);
		JsonObject o = new JsonObject();
		o.addProperty("x", c.getX());
		o.addProperty("y", c.getY());
		o.addProperty("z", c.getZ());
		o.add("blocs", l);
		Reseau.envoyer(p, "xray", o);
	}
}
