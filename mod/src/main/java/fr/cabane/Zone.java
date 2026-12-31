package fr.cabane;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.zip.GZIPInputStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

/** L'île du spawn et la zone sûre autour : personne n'y est blessé, rien n'y est construit ni détruit. */
public final class Zone {
	static final int RAYON = 64;
	private static final int COMBAT = 15_000;
	/** Entrer dans un de ces endroits de l'île ouvre la page du menu qui va avec. */
	private record Coin(String nom, String page, int x, int z, int r, int hauteur) {}
	private static final Coin[] COINS = {
		new Coin("Boutique", "boutique", 31, 7, 7, 7), new Coin("Lieux publics", "lieux", -28, 10, 4, 9), new Coin("Duels", "duels", 4, 31, 7, 8),
		new Coin("Boss", "boss", -25, -23, 3, 7), new Coin("Quêtes et métiers", "quetes", 0, -25, 4, 7), new Coin("Cryptes, bientôt", null, 22, -20, 0, 6)};

	private static final Map<UUID, Long> combats = new HashMap<>();
	private static final Map<UUID, Integer> faim = new HashMap<>();
	private static final Map<UUID, Coin> visites = new HashMap<>();
	private static final Set<UUID> batisseurs = new HashSet<>();
	private static boolean travaux;

	static void vider() { combats.clear(); faim.clear(); visites.clear(); batisseurs.clear(); travaux = false; }

	private static Donnees.Lieu centre() { return Donnees.tout.ile; }

	private static boolean dans(Level l, double x, double z) {
		Donnees.Lieu c = centre();
		if (c == null || l.dimension() != Level.OVERWORLD) return false;
		double dx = x - c.x, dz = z - c.z;
		return dx * dx + dz * dz <= RAYON * RAYON;
	}

	static boolean dedans(ServerPlayer p) { return dans(p.level(), p.getX(), p.getZ()); }

	static boolean enCombat(ServerPlayer p) { return combats.getOrDefault(p.getUUID(), 0L) > System.currentTimeMillis(); }

	private static boolean abrite(ServerPlayer p) { return dedans(p) && !enCombat(p); }

	/** Vrai si ce joueur ne peut pas construire à cet endroit. */
	public static boolean interdit(ServerPlayer p, BlockPos pos) { return dans(p.level(), pos.getX() + .5, pos.getZ() + .5) && !batisseurs.contains(p.getUUID()); }

	/** Dernier rempart : dans la zone, aucun bloc n'en devient un autre (feu, explosions, pistons, liquides). Une porte peut s'ouvrir. */
	public static boolean fige(Level l, BlockPos pos, BlockState neuf) {
		return !travaux && centre() != null && !l.isClientSide() && dans(l, pos.getX() + .5, pos.getZ() + .5) && batisseurs.isEmpty() && l.getBlockState(pos).getBlock() != neuf.getBlock();
	}

	static boolean degatsPermis(LivingEntity e, DamageSource s) {
		if (centre() == null || s.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return true;
		if (e instanceof ServerPlayer p && abrite(p)) return false;
		// Pas question de tirer sur les autres depuis l'abri.
		return !(e instanceof ServerPlayer && s.getEntity() instanceof ServerPlayer a && a != e && abrite(a));
	}

	static void blesse(LivingEntity e, DamageSource s) {
		if (!(e instanceof ServerPlayer p) || !(s.getEntity() instanceof ServerPlayer a) || a == p || Arene.dedans(p)) return;
		for (ServerPlayer x : new ServerPlayer[] {p, a}) {
			if (!enCombat(x) && centre() != null) Outils.dire(x, "Combat : pas de téléportation ni d'abri au spawn pendant 15 secondes.");
			combats.put(x.getUUID(), System.currentTimeMillis() + COMBAT);
		}
	}

	static void seconde() {
		if (centre() == null) return;
		boolean monde = false;
		for (ServerPlayer p : Outils.serveur.getPlayerList().getPlayers()) {
			UUID id = p.getUUID();
			if (!dedans(p)) {
				if (faim.remove(id) != null) bandeau(p, "Tu quittes la zone sûre", "#ffb59e");
				visites.remove(id);
				if (batisseurs.remove(id)) Outils.dire(p, "Construction au spawn désactivée.");
				continue;
			}
			monde = true;
			if (faim.putIfAbsent(id, p.getFoodData().getFoodLevel()) == null) bandeau(p, "Zone sûre : ni combat, ni construction", "#8fc255");
			int avant = faim.get(id), la = p.getFoodData().getFoodLevel();
			if (la < avant) p.getFoodData().setFoodLevel(avant); else faim.put(id, la);
			visiter(p);
		}
		if (!monde) return;
		Donnees.Lieu c = centre();
		ServerLevel l = Outils.serveur.overworld();
		AABB tout = new AABB(c.x - RAYON, -64, c.z - RAYON, c.x + RAYON, 320, c.z + RAYON);
		for (Mob m : l.getEntitiesOfClass(Mob.class, tout, m -> m instanceof Enemy && !m.hasCustomName() && dans(l, m.getX(), m.getZ()))) m.discard();
	}

	private static void bandeau(ServerPlayer p, String s, String couleur) { Outils.run("title " + Outils.nom(p) + " actionbar " + Outils.json(s, couleur)); }

	private static void visiter(ServerPlayer p) {
		Donnees.Lieu c = centre();
		// Sous l'île, le socle posé au sol ramène en haut.
		if (p.getY() < c.y - 30) {
			if (Math.abs(p.getX() - c.x) < 1.5 && Math.abs(p.getZ() - c.z) < 1.5 && p.onGround()) Lieux.lieu(p, "spawn");
			return;
		}
		Coin ici = null;
		for (Coin k : COINS) if (Math.hypot(p.getX() - c.x - k.x, p.getZ() - c.z - k.z) <= k.r && p.getY() >= c.y - 1 && p.getY() < c.y + 5) ici = k;
		Coin avant = ici == null ? visites.remove(p.getUUID()) : visites.put(p.getUUID(), ici);
		if (ici != null && ici != avant && ici.page != null && !batisseurs.contains(p.getUUID())) Actions.ouvrir(p, ici.page);
	}

	static void depart(ServerPlayer p) { batisseurs.remove(p.getUUID()); faim.remove(p.getUUID()); visites.remove(p.getUUID()); }

	static void batir(ServerPlayer p) {
		if (batisseurs.remove(p.getUUID())) { Outils.dire(p, "Construction au spawn désactivée."); return; }
		if (!dedans(p)) { Outils.refuser(p, "Va d'abord au spawn."); return; }
		batisseurs.add(p.getUUID());
		Outils.dire(p, "Tu peux modifier le spawn. Retape /batir quand tu as fini. En attendant, le feu et les explosions n'y sont plus bloqués.");
	}

	static void creer(ServerPlayer p, boolean sur) {
		if (centre() != null) { Outils.refuser(p, "L'île du spawn existe déjà. /spawn pour y aller."); return; }
		if (p.level().dimension() != Level.OVERWORLD) { Outils.refuser(p, "Va d'abord à la surface."); return; }
		if (!sur) {
			Outils.dire(p, "L'île sera construite dans le ciel, juste au-dessus de toi. Plus personne ne pourra construire à moins de " + RAYON + " blocs d'ici, du sol au ciel : choisis un endroit loin des bases.");
			p.sendSystemMessage(Outils.texte("Pas de retour en arrière.", "#ffb59e").append(Outils.bouton("Construire l'île ici", "/creerspawn oui")));
			return;
		}
		construire(p.getBlockX(), p.getBlockZ());
		Lieux.lieu(p, "spawn");
	}

	/** Sur un monde tout neuf, le spawn se construit seul au point de départ. Un monde déjà joué attend /creerspawn : il y a peut-être une base là. */
	static void premierDemarrage() {
		if (centre() != null || Outils.serveur.overworld().getGameTime() > 20 || !Outils.serveur.isDedicatedServer()) return;
		BlockPos d = Outils.serveur.overworld().getRespawnData().pos();
		construire(d.getX(), d.getZ());
	}

	static void construire(int cx, int cz) {
		long t = System.currentTimeMillis();
		ServerLevel l = Outils.serveur.overworld();
		int haut = l.getSeaLevel();
		for (int x = (cx - 52) >> 4; x <= (cx + 52) >> 4; x++) for (int z = (cz - 52) >> 4; z <= (cz + 52) >> 4; z++) l.getChunk(x, z);
		for (int x = -50; x <= 50; x += 2) for (int z = -50; z <= 50; z += 2) haut = Math.max(haut, l.getHeight(Heightmap.Types.WORLD_SURFACE, cx + x, cz + z));
		int cy = Math.min(290, Math.max(150, haut + 45));
		travaux = true;
		try (InputStream f = new GZIPInputStream(Zone.class.getResourceAsStream("/data/cabane/ile.gz"))) {
			byte[] b = f.readAllBytes();
			int i = 0;
			while (b[i] != '\n') i++;
			String[] noms = new String(b, 0, i, StandardCharsets.UTF_8).split(",");
			BlockState[] etats = new BlockState[noms.length];
			for (int n = 0; n < noms.length; n++) {
				etats[n] = BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace(noms[n])).defaultBlockState();
				if (etats[n].hasProperty(LeavesBlock.PERSISTENT)) etats[n] = etats[n].setValue(LeavesBlock.PERSISTENT, true);
			}
			// Sans prévenir les blocs voisins : plus rapide, et l'eau de la fontaine reste en place.
			for (i++; i + 3 < b.length; i += 4) l.setBlock(new BlockPos(cx + (b[i] & 255) - 64, cy + (b[i + 1] & 255) - 64, cz + (b[i + 2] & 255) - 64), etats[b[i + 3] & 255], 2 | 16, 0);
		} catch (IOException e) {
			throw new IllegalStateException("L'île du spawn est illisible", e);
		} finally { travaux = false; }
		int sol = l.getSeaLevel();
		for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) sol = Math.max(sol, solSous(l, cx + x, cy - 30, cz + z));
		String ici = "execute in minecraft:overworld run ";
		travaux = true;
		Outils.run(ici + "fill " + (cx - 2) + " " + sol + " " + (cz - 2) + " " + (cx + 2) + " " + sol + " " + (cz + 2) + " minecraft:stone_bricks");
		Outils.run(ici + "fill " + (cx - 1) + " " + sol + " " + (cz - 1) + " " + (cx + 1) + " " + sol + " " + (cz + 1) + " minecraft:crying_obsidian");
		Outils.run(ici + "fill " + (cx - 2) + " " + (sol + 1) + " " + (cz - 2) + " " + (cx + 2) + " " + (sol + 4) + " " + (cz + 2) + " minecraft:air");
		for (int s = 0; s < 4; s++) Outils.run(ici + "setblock " + (cx + (s % 2 == 0 ? -2 : 2)) + " " + (sol + 1) + " " + (cz + (s < 2 ? -2 : 2)) + " minecraft:lantern");
		travaux = false;
		Donnees.Lieu ile = new Donnees.Lieu();
		ile.dim = "minecraft:overworld";
		ile.x = cx + .5; ile.y = cy; ile.z = cz + .5;
		Donnees.tout.ile = ile;
		Donnees.Lieu arrivee = new Donnees.Lieu();
		arrivee.dim = ile.dim;
		arrivee.x = ile.x; arrivee.y = cy + 1; arrivee.z = ile.z + 7; arrivee.yaw = 180;
		Donnees.tout.lieux.put("spawn", arrivee);
		Donnees.sauver();
		Outils.run(ici + "setworldspawn " + cx + " " + (cy + 1) + " " + (cz + 7));
		Outils.run("gamerule minecraft:respawn_radius 0");
		for (Coin k : COINS) etiquette(k.nom, cx + k.x, cy + k.hauteur, cz + k.z);
		etiquette("Remonter au spawn", cx, sol + 3, cz);
		Cabane.LOG.info("Île du spawn construite en {} {} {}, socle à {}, en {} ms", cx, cy, cz, sol, System.currentTimeMillis() - t);
	}

	private static int solSous(ServerLevel l, int x, int y, int z) {
		BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, y, z);
		while (p.getY() > l.getMinY() && (l.getBlockState(p).isAir() || l.getBlockState(p).getBlock() instanceof LeavesBlock)) p.move(0, -1, 0);
		return p.getY();
	}

	private static void etiquette(String s, int x, int y, int z) {
		Outils.run("execute in minecraft:overworld run summon minecraft:text_display " + (x + .5) + " " + y + " " + (z + .5) + " {Tags:[\"cabane_texte\"],billboard:\"center\",background:-869328872,text:" + Outils.json(" " + s + " ", "#f2b84b")
			+ ",transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[2.5f,2.5f,2.5f]}}");
	}
}
