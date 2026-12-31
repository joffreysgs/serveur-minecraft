package fr.cabane;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Ce que débloquent les métiers aux niveaux 5, 10, 15 et 20, et le minage de filon, ouvert à tous. */
public final class Metiers {
	static final int MINEUR = 0, BUCHERON = 1, FERMIER = 2, CHASSEUR = 3, FORGERON = 4;

	/** Pour chaque métier, quatre fois : titre, explication. */
	private static final String[][] BONUS = {
		{"Broyeur", "Deux lingots par minerai brut", "Marteau", "Le marteau casse 3 x 3", "Veine de braisite", "Une fois sur deux, braisite en double", "Veine d'astrium", "Une fois sur deux, astrium en double"},
		{"Abattage", "À la hache, l'arbre tombe d'un coup", "Bonne coupe", "Une bûche de plus, une fois sur quatre", "Pépinière", "Tes pousses grandissent en un instant", "Forestier", "L'arbre abattu se replante seul"},
		{"Replantage", "Clic droit : récolte et replante", "Grande récolte", "Le clic droit récolte 3 x 3", "Cuisine", "Manger te soigne pendant 5 secondes", "Moisson", "Avec une houe, récolte 7 x 7"},
		{"Œil du chasseur", "Le monstre touché se voit à travers les murs", "Primes", "Une pièce de plus par monstre", "Trophées", "Parfois, la tête du monstre", "Pilleur", "Métal en double aux Cryptes"},
		{"Bon marché", "Réparer coûte deux fois moins", "Maître de la givrine", "Améliorer en givrine : un quart moins cher", "Maître de la braisite", "Améliorer en braisite : un quart moins cher", "Maître de l'astrium", "Astrium et plastron ailé : un quart moins cher"}};
	private static final String[][] RAPPORTE = {
		{"Charbon, cuivre", "+2 xp", "Fer, or, redstone, ambrine", "+4 xp", "Diamant, émeraude, givrine", "+12 xp", "Braisite, astrium", "+20 xp"},
		{"Une bûche", "+1 xp"}, {"Un plant mûr", "+1 xp"}, {"Un monstre", "+3 xp", "En plus, par monstre", "1 pièce"},
		{"Améliorer une pièce", "+4 à 64 xp", "Un lingot de réparation", "+4 xp", "Quatre minerais broyés", "+1 xp"}};

	private static final int FILON = 32, ARBRE = 160;
	private static final Random hasard = new Random();
	private static boolean enCours;
	/** Pousses plantées par un bûcheron de niveau 15, et le moment où elles commencent à grandir. */
	private static final Map<BlockPos, Long> pousses = new HashMap<>();

	static void vider() { pousses.clear(); }

	static int niveau(ServerPlayer p, int metier) { return Economie.niveau(metier, Donnees.de(p).metiers.getOrDefault(Economie.METIERS[metier], 0)); }

	private static boolean a(ServerPlayer p, int metier, int niveau) { return niveau(p, metier) >= niveau; }

	static boolean broyeur(ServerPlayer p) { return a(p, MINEUR, 5); }

	static boolean marteau(ServerPlayer p) { return a(p, MINEUR, 10); }

	static boolean pilleur(ServerPlayer p) { return a(p, CHASSEUR, 20); }

	static int prixReparation(ServerPlayer p, int lingots) { return a(p, FORGERON, 5) ? (lingots + 1) / 2 : lingots; }

	/** metal : 1 givrine, 2 braisite, 3 astrium. */
	static int prixAmelioration(ServerPlayer p, int metal, int lingots) { return metal > 0 && a(p, FORGERON, 5 + 5 * metal) ? (int) Math.ceil(lingots * .75) : lingots; }

	static String message(int metier, int niveau) {
		if (niveau % 5 != 0 || niveau > 20) return "";
		int i = (niveau / 5 - 1) * 2;
		return " Débloqué : " + BONUS[metier][i] + ". " + BONUS[metier][i + 1] + ".";
	}

	static void remplir(ServerPlayer p, int metier, JsonObject o) {
		int xp = Donnees.de(p).metiers.getOrDefault(Economie.METIERS[metier], 0), n = Economie.niveau(metier, xp);
		o.addProperty("metier", metier);
		o.addProperty("titre", Economie.METIERS[metier]);
		o.addProperty("niveau", n);
		o.addProperty("xp", xp);
		o.addProperty("bas", Economie.palier(metier, n));
		o.addProperty("haut", n == Economie.NIVEAU_MAX ? 0 : Economie.palier(metier, n + 1));
		o.addProperty("gain", 20 + 10 * (n + 1));
		o.add("bonus", tableau(BONUS[metier]));
		o.add("rapporte", tableau(RAPPORTE[metier]));
	}

	private static JsonArray tableau(String[] t) {
		JsonArray a = new JsonArray();
		for (String s : t) a.add(s);
		return a;
	}

	private static String nom(BlockState e) { return BuiltInRegistries.BLOCK.getKey(e.getBlock()).getPath(); }

	private static boolean minerai(BlockState e) { String n = nom(e); return n.endsWith("_ore") || n.startsWith("minerai_") || n.equals("ancient_debris"); }

	/** Après un bloc cassé : filon si le joueur est accroupi, arbre entier à la hache, et doubles récoltes de minerai. */
	static void casse(ServerPlayer p, BlockPos pos, BlockState e, boolean naturel) {
		ServerLevel l = p.level();
		ItemStack outil = p.getMainHandItem();
		if (naturel && !p.isCreative()) {
			String n = nom(e);
			boolean double_ = n.equals("minerai_braisite") && a(p, MINEUR, 15) || n.equals("minerai_astrium") && a(p, MINEUR, 20);
			if (double_ && hasard.nextBoolean() && outil.isCorrectToolForDrops(e)) Block.popResource(l, pos, new ItemStack(Materiaux.objet("brut_" + n.substring(8))));
			if (e.is(BlockTags.LOGS) && a(p, BUCHERON, 10) && hasard.nextInt(4) == 0) Block.popResource(l, pos, new ItemStack(e.getBlock()));
		}
		if (enCours || p.isCreative()) return;
		if (minerai(e) && p.isShiftKeyDown() && outil.isCorrectToolForDrops(e)) {
			// L'ardoise et la pierre portent le même minerai.
			String sorte = nom(e).replace("deepslate_", "").replace("_profond", "");
			casserTout(p, voisins(l, pos, FILON - 1, b -> nom(b).replace("deepslate_", "").replace("_profond", "").equals(sorte)), outil);
		} else if (e.is(BlockTags.LOGS) && !p.isShiftKeyDown() && outil.is(ItemTags.AXES) && a(p, BUCHERON, 5)) abattre(p, l, pos, e, outil);
	}

	private interface Garde { boolean ok(BlockState b); }

	private static List<BlockPos> voisins(ServerLevel l, BlockPos depart, int max, Garde g) {
		List<BlockPos> l2 = new ArrayList<>();
		Set<BlockPos> vus = new HashSet<>(Set.of(depart));
		ArrayDeque<BlockPos> file = new ArrayDeque<>(List.of(depart));
		while (!file.isEmpty() && l2.size() < max) {
			BlockPos c = file.poll();
			for (BlockPos v : BlockPos.betweenClosed(c.offset(-1, -1, -1), c.offset(1, 1, 1))) {
				BlockPos q = v.immutable();
				if (l2.size() >= max || !vus.add(q) || !g.ok(l.getBlockState(q))) continue;
				l2.add(q);
				file.add(q);
			}
		}
		return l2;
	}

	/** Chaque bloc passe par le jeu : l'outil s'use, les parcelles des autres et le spawn restent protégés. */
	private static void casserTout(ServerPlayer p, List<BlockPos> blocs, ItemStack outil) {
		enCours = true;
		try {
			for (BlockPos q : blocs) {
				if (outil.isEmpty() || p.getMainHandItem() != outil) return;
				p.gameMode.destroyBlock(q);
			}
		} finally { enCours = false; }
	}

	private static void abattre(ServerPlayer p, ServerLevel l, BlockPos pos, BlockState e, ItemStack outil) {
		List<BlockPos> tronc = voisins(l, pos, ARBRE, b -> b.getBlock() == e.getBlock());
		tronc.removeIf(q -> q.getY() < pos.getY());
		// Un vrai arbre a des feuilles qui ont poussé seules : une maison en bois ne tombe pas.
		int feuilles = 0;
		for (BlockPos q : tronc) for (BlockPos v : BlockPos.betweenClosed(q.offset(-1, 0, -1), q.offset(1, 1, 1))) {
			BlockState b = l.getBlockState(v);
			if (b.is(BlockTags.LEAVES) && b.hasProperty(LeavesBlock.PERSISTENT) && !b.getValue(LeavesBlock.PERSISTENT)) feuilles++;
		}
		if (feuilles < 5) return;
		casserTout(p, tronc, outil);
		String essence = nom(e).replace("_log", "");
		BlockPos sol = pos.below();
		if (!a(p, BUCHERON, 20) || !l.getBlockState(pos).isAir() || !l.getBlockState(sol).is(BlockTags.SUPPORTS_VEGETATION)) return;
		Block pousse = BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace(essence.equals("mangrove") ? "mangrove_propagule" : essence + "_sapling"));
		if (pousse.defaultBlockState().is(BlockTags.SAPLINGS)) { l.setBlockAndUpdate(pos, pousse.defaultBlockState()); planter(p, pos); }
	}

	/** Un bloc vient d'être posé. */
	public static void planter(ServerPlayer p, BlockPos pos) {
		if (p.level().getBlockState(pos).is(BlockTags.SAPLINGS) && a(p, BUCHERON, 15) && p.level().dimension() == net.minecraft.world.level.Level.OVERWORLD && pousses.size() < 500) pousses.put(pos.immutable(), System.currentTimeMillis() + 10_000);
	}

	static void seconde() {
		if (pousses.isEmpty()) return;
		ServerLevel l = Outils.serveur.overworld();
		long t = System.currentTimeMillis();
		for (Map.Entry<BlockPos, Long> x : List.copyOf(pousses.entrySet())) {
			BlockPos pos = x.getKey();
			// Une pousse qui n'a pas la place de grandir ne doit pas être essayée sans fin.
			if (!l.isLoaded(pos) || t > x.getValue() + 60_000) { pousses.remove(pos); continue; }
			if (t < x.getValue()) continue;
			for (int i = 0; i < 6 && l.getBlockState(pos).is(BlockTags.SAPLINGS); i++) l.getBlockState(pos).randomTick(l, pos, l.getRandom());
			if (!l.getBlockState(pos).is(BlockTags.SAPLINGS)) pousses.remove(pos);
		}
	}

	/** Clic droit sur une culture mûre. Rend vrai si quelque chose a été récolté. */
	static boolean recolter(ServerPlayer p, BlockPos pos) {
		ServerLevel l = p.level();
		if (p.isShiftKeyDown() || p.isSpectator() || !(l.getBlockState(pos).getBlock() instanceof CropBlock c) || !c.isMaxAge(l.getBlockState(pos)) || !a(p, FERMIER, 5)) return false;
		int r = a(p, FERMIER, 20) && p.getMainHandItem().is(ItemTags.HOES) ? 3 : a(p, FERMIER, 10) ? 1 : 0;
		boolean fait = false;
		enCours = true;
		try {
			for (BlockPos v : BlockPos.betweenClosed(pos.offset(-r, 0, -r), pos.offset(r, 0, r))) {
				BlockPos q = v.immutable();
				if (!(l.getBlockState(q).getBlock() instanceof CropBlock x) || !x.isMaxAge(l.getBlockState(q))) continue;
				if (!p.gameMode.destroyBlock(q) || !l.getBlockState(q).isAir()) continue;
				l.setBlockAndUpdate(q, x.getStateForAge(0));
				fait = true;
			}
		} finally { enCours = false; }
		return fait;
	}

	public static void mange(LivingEntity e, ItemStack s) {
		if (e instanceof ServerPlayer p && s.has(DataComponents.FOOD) && a(p, FERMIER, 15)) Outils.run("effect give " + Outils.nom(p) + " minecraft:regeneration 5 1");
	}

	private static final Map<UUID, Long> marques = new HashMap<>();

	/** Un chasseur touche un monstre. */
	static void touche(ServerPlayer p, LivingEntity cible) {
		long t = System.currentTimeMillis();
		if (!a(p, CHASSEUR, 5) || marques.getOrDefault(cible.getUUID(), 0L) > t) return;
		if (marques.size() > 200) marques.clear();
		marques.put(cible.getUUID(), t + 4000);
		Outils.run("effect give " + cible.getUUID() + " minecraft:glowing 6 0 true");
	}

	private static final Map<String, String> TETES = Map.of("zombie", "zombie_head", "skeleton", "skeleton_skull", "creeper", "creeper_head", "piglin", "piglin_head", "wither_skeleton", "wither_skeleton_skull");

	static void tue(ServerPlayer p, LivingEntity e, String nom) {
		if (a(p, CHASSEUR, 10)) Economie.gagner(p, 1);
		if (a(p, CHASSEUR, 15) && TETES.containsKey(nom) && hasard.nextInt(40) == 0) Machines.donner(p, new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(TETES.get(nom)))));
	}
}
