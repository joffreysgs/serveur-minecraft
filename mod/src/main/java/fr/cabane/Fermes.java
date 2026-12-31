package fr.cabane;

import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SpawnerBlock;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.BlockHitResult;

/** Les fermes : âmes et spawners, foreuse, attrape-étoiles, pousse ancienne, vieilles souches et étoiles filantes. */
final class Fermes {
	static final String[] BLOCS = {"spawner", "foreuse", "attrape_etoiles", "pousse_ancienne", "souche"};
	private static final int AMES = 50, MAX = 64, FOREUSE = 600, SEVE = 1200, SOUCHE = 1200;
	/** Par niveau : monstres à la fois, instants entre deux vagues. */
	private static final int[][] RYTHME = {{2, 800}, {3, 600}, {4, 400}};
	private static final Random hasard = new Random();

	/** Le spawner posé par un joueur : celui du jeu, sans monstre tant qu'on n'y met pas d'âme. */
	static final class Cage extends SpawnerBlock {
		Cage(BlockBehaviour.Properties p) { super(p); }

		@Override public void setPlacedBy(Level l, BlockPos pos, BlockState e, LivingEntity qui, ItemStack s) { super.setPlacedBy(l, pos, e, qui, s); poser(l, pos, "spawner", qui); }
	}

	static final class Machine extends Block {
		private final String type;

		Machine(BlockBehaviour.Properties p, String type) { super(p); this.type = type; }

		@Override public void setPlacedBy(Level l, BlockPos pos, BlockState e, LivingEntity qui, ItemStack s) { super.setPlacedBy(l, pos, e, qui, s); poser(l, pos, type, qui); }
	}

	private static String cle(Level l, BlockPos p) { return l.dimension().identifier() + " " + p.getX() + " " + p.getY() + " " + p.getZ(); }

	private static Donnees.Ferme ferme(Level l, BlockPos p) { return Donnees.tout.fermes.get(cle(l, p)); }

	private static void poser(Level l, BlockPos pos, String type, LivingEntity qui) {
		if (!(l instanceof ServerLevel) || !(qui instanceof ServerPlayer p)) return;
		Donnees.Ferme f = new Donnees.Ferme();
		f.type = type;
		f.a = p.getUUID();
		f.debut = temps();
		Donnees.tout.fermes.put(cle(l, pos), f);
		if (type.equals("pousse_ancienne")) Economie.travailler(p, Metiers.BUCHERON, 10);
		String aide = switch (type) {
			case "spawner" -> "Spawner vide posé. Clique dessus avec une lanterne pleine pour y mettre une âme.";
			case "foreuse" -> minerai(l, pos) == null ? "Cette foreuse ne touche aucun minerai. Pose-la juste au-dessus d'ambrine ou de givrine." : "Foreuse posée. Clique dessus avec du charbon pour l'alimenter.";
			case "attrape_etoiles" -> l.canSeeSky(pos.above()) ? "Attrape-étoiles posé. Reviens après la nuit." : "Il lui faut le ciel au-dessus de lui.";
			default -> "Pousse plantée. Elle donne 2 sèves toutes les 20 minutes, à prendre avec des fioles vides.";
		};
		Outils.dire(p, aide);
	}

	/** Le temps de jeu du monde, en secondes : il s'arrête quand le serveur est éteint. */
	private static long temps() { return Outils.serveur.overworld().getGameTime() / 20; }

	private static Item minerai(Level l, BlockPos foreuse) {
		String n = BuiltInRegistries.BLOCK.getKey(l.getBlockState(foreuse.below()).getBlock()).getPath();
		return n.startsWith("minerai_ambrine") ? Materiaux.objet("brut_ambrine") : n.equals("minerai_givrine") ? Materiaux.objet("brut_givrine") : null;
	}

	static void enregistrer() {
		UseBlockCallback.EVENT.register((j, l, main, vise) -> {
			if (main != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
			String n = nom(l.getBlockState(vise.getBlockPos()));
			boolean lanterne = Materiaux.nom(j.getMainHandItem()).equals("lanterne");
			if (!List.of(BLOCS).contains(n) && !(lanterne && l.getBlockState(vise.getBlockPos()).is(Blocks.SPAWNER))) return InteractionResult.PASS;
			if (n.equals("spawner") && j.isShiftKeyDown()) return InteractionResult.PASS;
			if (j instanceof ServerPlayer p && !p.isSpectator()) cliquer(p, p.level(), vise.getBlockPos().immutable(), n);
			return InteractionResult.SUCCESS;
		});
		UseItemCallback.EVENT.register((j, l, main) -> {
			ItemStack s = j.getItemInHand(main);
			if (main != InteractionHand.MAIN_HAND || !Materiaux.nom(s).equals("lanterne")) return InteractionResult.PASS;
			if (j instanceof ServerPlayer p) lanterne(p, s);
			return InteractionResult.SUCCESS;
		});
		PlayerBlockBreakEvents.BEFORE.register((l, j, pos, e, be) -> {
			Donnees.Ferme f = l.isClientSide() ? null : ferme(l, pos);
			if (f == null || f.ame == null || !(j instanceof ServerPlayer p) || p.isCreative()) return true;
			Outils.refuser(p, "Reprends d'abord son âme avec une lanterne vide.");
			return false;
		});
		PlayerBlockBreakEvents.AFTER.register((l, j, pos, e, be) -> {
			Donnees.Ferme f = l.isClientSide() ? null : Donnees.tout.fermes.remove(cle(l, pos));
			if (f == null) return;
			if (f.niveau >= 2) Block.popResource(l, pos, new ItemStack(Materiaux.objet("lingot_givrine"), 2));
			if (f.niveau >= 3) Block.popResource(l, pos, new ItemStack(Materiaux.objet("lingot_astrium"), 2));
			Item produit = switch (f.type) { case "foreuse" -> f.minerai == null ? null : Materiaux.objet(f.minerai); case "attrape_etoiles" -> Materiaux.objet("poussiere_etoile"); default -> null; };
			if (produit != null && f.stock > 0) Block.popResource(l, pos, new ItemStack(produit, f.stock));
			if (f.charbon > 0) Block.popResource(l, pos, new ItemStack(Items.COAL, f.charbon));
		});
	}

	private static String nom(BlockState e) {
		Identifier i = BuiltInRegistries.BLOCK.getKey(e.getBlock());
		return i.getNamespace().equals("cabane") ? i.getPath() : "";
	}

	private static void cliquer(ServerPlayer p, ServerLevel l, BlockPos pos, String n) {
		ItemStack s = p.getMainHandItem();
		if (n.isEmpty()) { voler(p, l, pos, s); return; }
		if (n.equals("souche")) { souche(p, l, pos, s); return; }
		Donnees.Ferme f = Donnees.tout.fermes.computeIfAbsent(cle(l, pos), k -> { Donnees.Ferme x = new Donnees.Ferme(); x.type = n; x.a = p.getUUID(); x.debut = temps(); return x; });
		switch (n) {
			case "spawner" -> cage(p, l, pos, s, f);
			case "foreuse" -> {
				if (s.is(Items.COAL) || s.is(Items.CHARCOAL)) {
					int mis = Math.min(s.getCount(), MAX - f.charbon);
					f.charbon += mis;
					s.shrink(mis);
					Outils.dire(p, "Charbon dans la foreuse : " + f.charbon + ".");
				} else if (f.stock > 0 && f.minerai != null) prendre(p, f, Materiaux.objet(f.minerai), f.stock);
				else Outils.dire(p, minerai(l, pos) == null ? "Pose-la juste au-dessus d'ambrine ou de givrine." : f.charbon == 0 ? "Elle n'a plus de charbon." : "Rien pour l'instant : un minerai toutes les 10 minutes. Charbon : " + f.charbon + ".");
			}
			case "attrape_etoiles" -> { if (f.stock > 0) prendre(p, f, Materiaux.objet("poussiere_etoile"), f.stock); else Outils.dire(p, l.canSeeSky(pos.above()) ? "Rien encore. Il attrape une poussière chaque nuit." : "Il ne voit pas le ciel."); }
			default -> {
				if (f.stock == 0) { Outils.dire(p, "Pas encore de sève. 2 toutes les 20 minutes."); return; }
				if (!s.is(Items.GLASS_BOTTLE)) { Outils.dire(p, f.stock + " sèves prêtes. Il te faut une fiole vide en main."); return; }
				int k = Math.min(f.stock, s.getCount());
				s.shrink(k);
				seve(p, k);
				f.stock -= k;
			}
		}
	}

	private static void prendre(ServerPlayer p, Donnees.Ferme f, Item it, int n) {
		f.stock -= n;
		Machines.donner(p, new ItemStack(it, n));
		Outils.son(Outils.nom(p), "entity.item.pickup");
	}

	private static void seve(ServerPlayer p, int n) {
		Machines.donner(p, new ItemStack(Materiaux.objet("seve"), n));
		Economie.travailler(p, Metiers.BUCHERON, 5 * n);
		Outils.son(Outils.nom(p), "item.bottle.fill");
	}

	/** Une vieille souche des forêts : deux sèves, puis vingt minutes de repos. */
	private static void souche(ServerPlayer p, ServerLevel l, BlockPos pos, ItemStack s) {
		String k = cle(l, pos);
		long attente = Donnees.tout.souches.getOrDefault(k, 0L) - temps();
		if (attente > 0) { Outils.dire(p, "Cette souche est vide. Reviens dans " + (attente / 60 + 1) + " min."); return; }
		if (!s.is(Items.GLASS_BOTTLE)) { Outils.dire(p, "Elle suinte. Prends une fiole vide en main pour récolter sa sève."); return; }
		int n = Math.min(s.getCount(), Metiers.saignee(p) ? 4 : 2);
		s.shrink(n);
		seve(p, n);
		if (hasard.nextInt(8) == 0) { Machines.donner(p, new ItemStack(Materiaux.objet("pousse_ancienne"))); Outils.dire(p, "Une pousse ancienne ! Plante-la chez toi pour avoir ta propre sève."); }
		Donnees.tout.souches.values().removeIf(t -> t < temps());
		Donnees.tout.souches.put(k, temps() + SOUCHE);
	}

	// --- les âmes

	private static CompoundTag lire(ItemStack s) { CustomData d = s.get(DataComponents.CUSTOM_DATA); return d == null ? new CompoundTag() : d.copyTag(); }

	private static String ame(ItemStack s) { return lire(s).getStringOr("ame", ""); }

	private static String nomDe(String id) { return BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(id)).getDescription().getString(); }

	private static void vider(ItemStack s) { s.remove(DataComponents.CUSTOM_DATA); s.remove(DataComponents.CUSTOM_NAME); s.remove(DataComponents.LORE); }

	/** Le nom donné à la lanterne fait aussi apparaître l'âme dans son dessin. */
	private static void remplir(ServerPlayer p, ItemStack s, String id) {
		CompoundTag t = new CompoundTag();
		t.putString("ame", id);
		s.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
		s.set(DataComponents.CUSTOM_NAME, Outils.texte("Âme : ", "#6ff0e0").append(BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(id)).getDescription()).withStyle(x -> x.withItalic(false)));
		Economie.travailler(p, Metiers.CHASSEUR, 40);
		Outils.son(Outils.nom(p), "particle.soul_escape");
		Outils.titre(Outils.nom(p), "", "Âme capturée", "#6ff0e0");
	}

	/** Clic dans le vide : dit où en est la lanterne ; accroupi, la vide. */
	private static void lanterne(ServerPlayer p, ItemStack s) {
		CompoundTag t = lire(s);
		String a = ame(s), c = t.getStringOr("cible", "");
		if (p.isShiftKeyDown() && a.isEmpty() && !c.isEmpty()) { vider(s); Outils.dire(p, "Lanterne remise à zéro."); return; }
		if (!a.isEmpty()) Outils.dire(p, "Clique sur un spawner vide pour y mettre cette âme.");
		else if (c.isEmpty()) Outils.dire(p, "Vide. Clique sur un spawner pour prendre son âme, ou tue " + ames(p) + " fois le même monstre avec elle sur toi.");
		else p.sendSystemMessage(Outils.texte(t.getIntOr("compte", 0) + " sur " + ames(p) + " : ", "#6ff0e0").append(BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(c)).getDescription()).append(Outils.texte(". Accroupi et clic droit pour changer de monstre.", "#f2f5fc")));
	}

	private static int ames(ServerPlayer p) { return Metiers.chasseurAmes(p) ? 30 : AMES; }

	private static boolean capturable(Entity e) {
		String n = BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath();
		return e instanceof Enemy && !List.of("ender_dragon", "wither", "warden", "elder_guardian", "gardien", "seigneur", "bete", "reine", "roi_os").contains(n);
	}

	private static void voler(ServerPlayer p, ServerLevel l, BlockPos pos, ItemStack s) {
		if (!ame(s).isEmpty()) { Outils.refuser(p, "Cette lanterne est déjà pleine."); return; }
		Entity e = l.getBlockEntity(pos) instanceof SpawnerBlockEntity b ? b.getSpawner().getOrCreateDisplayEntity(l, pos) : null;
		if (e == null || !capturable(e) || Arene.dedans(p)) { Outils.refuser(p, "Il n'y a pas d'âme à prendre ici."); return; }
		vider(s);
		remplir(p, s, BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString());
		l.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
		l.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, 40, .4, .4, .4, .03);
	}

	/** Un monstre tombe : la lanterne vide qu'on porte sur soi le compte. */
	static void tue(ServerPlayer p, LivingEntity e) {
		if (!capturable(e) || e.entityTags().contains("cabane_ferme")) return;
		String id = BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString();
		for (int i = 0; i < 41; i++) {
			ItemStack s = p.getInventory().getItem(i);
			if (!Materiaux.nom(s).equals("lanterne") || !ame(s).isEmpty()) continue;
			CompoundTag t = lire(s);
			String c = t.getStringOr("cible", "");
			if (!c.isEmpty() && !c.equals(id)) continue;
			int n = t.getIntOr("compte", 0) + 1;
			if (n >= ames(p)) { remplir(p, s, id); return; }
			t.putString("cible", id);
			t.putInt("compte", n);
			s.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
			if (n % 10 == 0) Outils.dire(p, "Lanterne : " + n + " sur " + ames(p) + ".");
			return;
		}
	}

	private static void cage(ServerPlayer p, ServerLevel l, BlockPos pos, ItemStack s, Donnees.Ferme f) {
		String n = Materiaux.nom(s), a = n.equals("lanterne") ? ame(s) : "";
		if (!a.isEmpty()) {
			if (f.ame != null) { Outils.refuser(p, "Il a déjà une âme."); return; }
			int max = Metiers.gardienAmes(p) ? 4 : 3;
			if (Donnees.tout.fermes.values().stream().filter(x -> x.type.equals("spawner") && x.ame != null && x.a.equals(p.getUUID())).count() >= max) { Outils.refuser(p, "Tu as déjà " + max + " spawners qui tournent."); return; }
			f.ame = a;
			f.a = p.getUUID();
			vider(s);
			regler(l, pos, f);
			Economie.travailler(p, Metiers.RUNISTE, 40);
			Outils.dire(p, "Le spawner s'allume. Il tourne tant que tu es à moins de 32 blocs.");
			Outils.son(Outils.nom(p), "block.respawn_anchor.charge");
		} else if (n.equals("lanterne")) {
			if (f.ame == null) { Outils.dire(p, "Ce spawner est vide."); return; }
			remplir(p, s, f.ame);
			f.ame = null;
			BlockState e = l.getBlockState(pos);
			l.setBlock(pos, Blocks.AIR.defaultBlockState(), 2 | 16);
			l.setBlock(pos, e, 3);
		} else if (f.niveau == 1 && n.equals("lingot_givrine") || f.niveau == 2 && n.equals("lingot_astrium")) {
			if (s.getCount() < 2) { Outils.refuser(p, "Il en faut 2."); return; }
			s.shrink(2);
			f.niveau++;
			if (f.ame != null) regler(l, pos, f);
			Outils.dire(p, "Spawner niveau " + f.niveau + " : " + RYTHME[f.niveau - 1][0] + " monstres toutes les " + RYTHME[f.niveau - 1][1] / 20 + " secondes.");
			Outils.son(Outils.nom(p), "block.anvil.use");
		} else Outils.dire(p, "Niveau " + f.niveau + ", " + (f.ame == null ? "sans âme" : nomDe(f.ame)) + ". " + (f.niveau == 1 ? "2 lingots de givrine pour le niveau 2." : f.niveau == 2 ? "2 lingots d'astrium pour le niveau 3." : "Niveau maximum."));
	}

	/** Le spawner du jeu fait le travail : on ne règle que son monstre et son rythme. */
	private static void regler(ServerLevel l, BlockPos pos, Donnees.Ferme f) {
		int[] r = RYTHME[f.niveau - 1];
		String lumiere = "{min_inclusive:0,max_inclusive:15}";
		Outils.run("execute in " + l.dimension().identifier() + " run data merge block " + pos.getX() + " " + pos.getY() + " " + pos.getZ() + " {SpawnData:{entity:{id:\"" + f.ame + "\",Tags:[\"cabane_ferme\"]},custom_spawn_rules:{block_light_limit:" + lumiere + ",sky_light_limit:" + lumiere + "}},SpawnPotentials:[],Delay:100s,MinSpawnDelay:" + r[1]
			+ "s,MaxSpawnDelay:" + (r[1] + 1) + "s,SpawnCount:" + r[0] + "s,SpawnRange:4s,MaxNearbyEntities:12s,RequiredPlayerRange:32s}");
	}

	// --- ce qui produit tout seul

	private static long secondes;
	private static BlockPos etoile;
	private static long finEtoile, nuitEtoile = -1;

	static void vider() { etoile = null; nuitEtoile = -1; secondes = 0; }

	static void seconde() {
		filante();
		if (++secondes % 10 != 0) return;
		long t = temps(), nuit = (Outils.serveur.overworld().getOverworldClockTime() - 18000) / 24000;
		for (Iterator<Map.Entry<String, Donnees.Ferme>> i = Donnees.tout.fermes.entrySet().iterator(); i.hasNext(); ) {
			Map.Entry<String, Donnees.Ferme> x = i.next();
			Donnees.Ferme f = x.getValue();
			String[] c = x.getKey().split(" ");
			ServerLevel l = null;
			for (ServerLevel y : Outils.serveur.getAllLevels()) if (y.dimension().identifier().toString().equals(c[0])) l = y;
			BlockPos pos = new BlockPos(Integer.parseInt(c[1]), Integer.parseInt(c[2]), Integer.parseInt(c[3]));
			// Un endroit vide de joueurs est en pause : le temps passé loin ne compte pas.
			if (l == null || !l.isLoaded(pos)) { f.debut = Math.max(f.debut, t - f.avance); continue; }
			if (!nom(l.getBlockState(pos)).equals(f.type)) { i.remove(); continue; }
			f.avance = t - f.debut;
			switch (f.type) {
				case "foreuse" -> {
					Item m = minerai(l, pos);
					if (m == null || f.charbon == 0 || f.stock >= MAX || f.minerai != null && f.stock > 0 && Materiaux.objet(f.minerai) != m) { f.debut = t; break; }
					if (f.avance < FOREUSE) break;
					f.debut = t;
					f.charbon--;
					f.minerai = Materiaux.nom(new ItemStack(m));
					f.stock += rapide(f.a) ? 2 : 1;
				}
				case "pousse_ancienne" -> { if (f.stock >= 8) f.debut = t; else if (f.avance >= SEVE) { f.debut = t; f.stock += 2; } }
				case "attrape_etoiles" -> {
					if (f.nuit == 0) f.nuit = nuit + 1;
					if (nuit + 1 > f.nuit && l.canSeeSky(pos.above())) { f.stock = Math.min(MAX, f.stock + (veilleur(f.a) ? 2 : 1)); f.nuit = nuit + 1; }
				}
				default -> { }
			}
		}
	}

	private static int niveau(UUID id, int metier) { Donnees.Joueur j = Donnees.tout.joueurs.get(id); return j == null ? 0 : Economie.niveau(metier, j.metiers.getOrDefault(Economie.METIERS[metier], 0)); }

	private static boolean rapide(UUID id) { return niveau(id, Metiers.MINEUR) >= 15; }

	private static boolean veilleur(UUID id) { return niveau(id, Metiers.RUNISTE) >= 15; }

	/** Une étoile filante par nuit, près d'un joueur parti en survie. Le premier arrivé la prend. */
	private static void filante() {
		ServerLevel l = Outils.serveur.overworld();
		long h = l.getOverworldClockTime() % 24000, nuit = l.getOverworldClockTime() / 24000;
		if (etoile == null) {
			if (h < 14000 || h > 21000 || nuitEtoile == nuit || hasard.nextInt(120) != 0) return;
			List<ServerPlayer> dehors = l.players().stream().filter(p -> !Zone.dedans(p) && !p.isSpectator()).toList();
			if (dehors.isEmpty()) return;
			ServerPlayer p = dehors.get(hasard.nextInt(dehors.size()));
			double a = hasard.nextDouble() * Math.PI * 2;
			int x = (int) (p.getX() + Math.cos(a) * 70), z = (int) (p.getZ() + Math.sin(a) * 70);
			if (!l.isLoaded(new BlockPos(x, 64, z))) return;
			etoile = new BlockPos(x, l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
			finEtoile = temps() + 240;
			nuitEtoile = nuit;
			for (ServerPlayer q : l.players()) if (q.distanceToSqr(x, q.getY(), z) < 300 * 300) { Outils.dire(q, "Une étoile filante est tombée vers " + x + " " + z + ". Suis la traînée avant les autres."); Outils.son(Outils.nom(q), "entity.firework_rocket.launch"); }
			return;
		}
		if (temps() > finEtoile) { etoile = null; return; }
		for (int y = 0; y < 40; y += 2) l.sendParticles(ParticleTypes.END_ROD, true, true, etoile.getX() + .5, etoile.getY() + y, etoile.getZ() + .5, 2, .15, .6, .15, .01);
		for (ServerPlayer p : l.players()) if (!p.isSpectator() && p.distanceToSqr(etoile.getX() + .5, etoile.getY(), etoile.getZ() + .5) < 9) {
			etoile = null;
			Machines.donner(p, new ItemStack(Materiaux.objet("poussiere_etoile"), 4));
			Economie.travailler(p, Metiers.RUNISTE, 30);
			Outils.titre(Outils.nom(p), "", "4 poussières d'étoile", "#a9a0ff");
			Outils.son(Outils.nom(p), "block.amethyst_block.chime");
			return;
		}
	}
}
