package fr.cabane;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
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
	private static final int RAYON = 128;
	private static final int COMBAT = 15_000;
	private static final Map<UUID, Long> combats = new HashMap<>();
	private static final Map<UUID, Integer> faim = new HashMap<>();
	private static final Map<UUID, Places.Place> visites = new HashMap<>();
	private static final Set<UUID> batisseurs = new HashSet<>();
	private static boolean travaux;

	static void vider() { combats.clear(); faim.clear(); visites.clear(); batisseurs.clear(); travaux = false; }

	private static Donnees.Lieu centre() { return Donnees.tout.ile; }

	/** La petite île d'avant garde sa zone : des bases ont pu être construites juste derrière. */
	private static int rayon() { return Donnees.tout.archipel ? RAYON : 64; }

	private static boolean dans(Level l, double x, double z) {
		Donnees.Lieu c = centre();
		if (c == null || l.dimension() != Level.OVERWORLD) return false;
		double dx = x - c.x, dz = z - c.z;
		return dx * dx + dz * dz <= rayon() * rayon();
	}

	static boolean dedans(ServerPlayer p) { return dans(p.level(), p.getX(), p.getZ()); }

	static boolean enCombat(ServerPlayer p) { return combats.getOrDefault(p.getUUID(), 0L) > System.currentTimeMillis(); }

	/** Vrai là où aucun pouvoir ne doit marcher. */
	static boolean sur(ServerPlayer p) { return abrite(p); }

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
		int r = rayon();
		AABB tout = new AABB(c.x - r, -64, c.z - r, c.x + r, 320, c.z + r);
		for (Mob m : l.getEntitiesOfClass(Mob.class, tout, m -> m instanceof Enemy && dans(l, m.getX(), m.getZ()))) m.discard();
	}

	private static void bandeau(ServerPlayer p, String s, String couleur) { Outils.run("title " + Outils.nom(p) + " actionbar " + Outils.json(s, couleur)); }

	private static void visiter(ServerPlayer p) {
		Donnees.Lieu c = centre();
		// Sous l'île, le socle posé au sol ramène en haut.
		if (p.getY() < c.y - (Donnees.tout.archipel ? 60 : 30)) {
			if (Math.abs(p.getX() - c.x) < 1.5 && Math.abs(p.getZ() - c.z) < 1.5 && p.onGround()) Lieux.lieu(p, "spawn");
			return;
		}
		if (!Donnees.tout.archipel) return;
		Places.Place ici = null;
		for (Places.Place k : Places.COINS) if (Math.hypot(p.getX() - c.x - k.x(), p.getZ() - c.z - k.z()) <= k.a() && Math.abs(p.getY() - c.y - k.y()) < 6) ici = k;
		Places.Place avant = ici == null ? visites.remove(p.getUUID()) : visites.put(p.getUUID(), ici);
		if (ici != null && ici != avant && !batisseurs.contains(p.getUUID())) Actions.ouvrir(p, ici.page());
	}

	/** Loin du spawn, à la surface, au hasard : chacun commence sa base où il veut. */
	static void aventure(ServerPlayer p) {
		if (!Lieux.libre(p, true)) return;
		if (enCombat(p)) { Outils.refuser(p, "Tu es en plein combat."); return; }
		Donnees.Lieu c = centre();
		Donnees.de(p).retour = Outils.ici(p);
		double a = p.getRandom().nextDouble() * Math.PI * 2, d = 600 + p.getRandom().nextInt(2400);
		int x = (int) ((c == null ? 0 : c.x) + Math.cos(a) * d), z = (int) ((c == null ? 0 : c.z) + Math.sin(a) * d);
		Outils.run("execute in minecraft:overworld run spreadplayers " + x + " " + z + " 0 96 false " + Outils.nom(p));
		Outils.titre(Outils.nom(p), "À toi de jouer", "/spawn pour revenir, /sethome pour marquer ta base", "#e59a2f");
	}

	static void depart(ServerPlayer p) { batisseurs.remove(p.getUUID()); faim.remove(p.getUUID()); visites.remove(p.getUUID()); }

	static void batir(ServerPlayer p) {
		if (batisseurs.remove(p.getUUID())) { Outils.dire(p, "Construction au spawn désactivée."); return; }
		if (!dedans(p)) { Outils.refuser(p, "Va d'abord au spawn."); return; }
		batisseurs.add(p.getUUID());
		Outils.dire(p, "Tu peux modifier le spawn. Retape /batir quand tu as fini. En attendant, le feu et les explosions n'y sont plus bloqués.");
	}

	static void creer(ServerPlayer p, boolean sur) {
		if (Donnees.tout.archipel) { Outils.refuser(p, "L'île du spawn existe déjà. /spawn pour y aller."); return; }
		if (p.level().dimension() != Level.OVERWORLD) { Outils.refuser(p, "Va d'abord à la surface."); return; }
		if (!sur) {
			Outils.dire(p, "L'île sera construite dans le ciel, juste au-dessus de toi. Plus personne ne pourra construire à moins de " + RAYON + " blocs d'ici, du sol au ciel : choisis un endroit loin des bases." + (centre() == null ? "" : " L'ancienne île restera en place, mais ne sera plus protégée."));
			p.sendSystemMessage(Outils.texte("Pas de retour en arrière.", "#ffb59e").append(Outils.bouton("Construire l'île ici", "/creerspawn oui")));
			return;
		}
		construire(p.getBlockX(), p.getBlockZ());
		Lieux.lieu(p, "spawn");
	}

	/** Sur un monde tout neuf, le spawn se construit seul au point de départ. Un monde déjà joué attend /creerspawn : il y a peut-être une base là. */
	static void premierDemarrage() {
		// shortcut: les mondes des bêtas 1 à 3 n'ont pas noté leur archipel, à retirer quand plus personne n'en a
		if (centre() != null && Donnees.tout.lieux.keySet().containsAll(java.util.List.of("chateau", "portails", "arene"))) Donnees.tout.archipel = true;
		// shortcut: les mondes de la bêta 1 ont le lieu « marche » dans une maison, à retirer quand plus personne n'en a
		Donnees.Lieu m = centre() == null ? null : Donnees.tout.lieux.get("marche");
		if (m != null && m.x == centre().x - 12 && m.z == centre().z + 72) for (Places.Place k : Places.LIEUX) if (k.nom().equals("marche")) lieu(k.nom(), k);
		if (centre() != null || Outils.serveur.overworld().getGameTime() > 20 || !Outils.serveur.isDedicatedServer()) return;
		BlockPos d = Outils.serveur.overworld().getRespawnData().pos();
		construire(d.getX(), d.getZ());
	}

	static void construire(int cx, int cz) {
		long t = System.currentTimeMillis();
		ServerLevel l = Outils.serveur.overworld();
		int haut = l.getSeaLevel();
		for (int x = (cx - 120) >> 4; x <= (cx + 120) >> 4; x++) for (int z = (cz - 110) >> 4; z <= (cz + 110) >> 4; z++) l.getChunk(x, z);
		for (int x = -118; x <= 112; x += 3) for (int z = -108; z <= 106; z += 3) haut = Math.max(haut, l.getHeight(Heightmap.Types.WORLD_SURFACE, cx + x, cz + z));
		int cy = Math.min(245, Math.max(165, haut + 50));
		travaux = true;
		try { Construction.poser(l, "archipel", cx, cy, cz); } finally { travaux = false; }
		int sol = l.getSeaLevel();
		for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) sol = Math.max(sol, solSous(l, cx + x, cy - 45, cz + z));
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
		Donnees.tout.archipel = true;
		lieu("spawn", Places.ARRIVEE);
		for (Places.Place k : Places.LIEUX) lieu(k.nom(), k);
		Donnees.sauver();
		Outils.run(ici + "setworldspawn " + (cx + Places.ARRIVEE.x()) + " " + (cy + Places.ARRIVEE.y()) + " " + (cz + Places.ARRIVEE.z()));
		Outils.run("gamerule minecraft:respawn_radius 0");
		for (Places.Place k : Places.COINS) etiquette(k.nom(), cx + k.x(), cy + k.y() + 7, cz + k.z());
		for (Places.Place k : Places.PNJ) {
			String[] n = k.nom().split("/");
			Outils.run(ici + "summon cabane:" + n[0] + " " + (cx + k.x() + .5) + " " + (cy + k.y()) + " " + (cz + k.z() + .5) + " {PersistenceRequired:1b,Rotation:[" + k.a() + "f,0f],Tags:[\"cabane_pnj\",\"page_" + k.page() + "\"],CustomNameVisible:1b,CustomName:" + Outils.json(n[1], "#ffcf70") + "}");
		}
		etiquette("Remonter au spawn", cx, sol + 3, cz);
		Cabane.LOG.info("Île du spawn construite en {} {} {}, socle à {}, en {} ms", cx, cy, cz, sol, System.currentTimeMillis() - t);
	}

	private static void lieu(String nom, Places.Place k) {
		Donnees.Lieu l = new Donnees.Lieu(), c = centre();
		l.dim = c.dim;
		l.x = c.x + k.x(); l.y = c.y + k.y(); l.z = c.z + k.z(); l.yaw = k.a();
		Donnees.tout.lieux.put(nom, l);
	}

	private static int solSous(ServerLevel l, int x, int y, int z) {
		BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, y, z);
		while (p.getY() > l.getMinY() && (l.getBlockState(p).isAir() || l.getBlockState(p).getBlock() instanceof LeavesBlock)) p.move(0, -1, 0);
		return p.getY();
	}

	private static void etiquette(String s, int x, int y, int z) {
		Outils.run("execute in minecraft:overworld run summon minecraft:text_display " + (x + .5) + " " + y + " " + (z + .5) + " {Tags:[\"cabane_texte\"],billboard:\"center\",background:-869328872,text:" + Outils.json(" " + s + " ", "#ffb84a")
			+ ",transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[2.5f,2.5f,2.5f]}}");
	}
}
