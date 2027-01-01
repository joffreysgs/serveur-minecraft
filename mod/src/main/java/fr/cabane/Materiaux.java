package fr.cabane;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectionContext;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Unit;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** Nos quatre minerais, leur équipement et ses pouvoirs. Textures, recettes et placement dans le monde : constructions/minerais.py. */
public final class Materiaux {
	enum Metal {
		AMBRINE(BlockTags.INCORRECT_FOR_IRON_TOOL, 450, 9, 2.3f, 14, 20, new int[] {3, 7, 5, 2}, .5f, 0),
		GIVRINE(BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 1561, 8, 3, 12, 33, new int[] {3, 8, 6, 3}, 2, 0),
		BRAISITE(BlockTags.INCORRECT_FOR_NETHERITE_TOOL, 2031, 9, 4, 15, 37, new int[] {3, 8, 6, 3}, 3, .1f),
		ASTRIUM(BlockTags.INCORRECT_FOR_NETHERITE_TOOL, 2600, 10, 5, 18, 45, new int[] {4, 9, 7, 4}, 3.5f, .12f);

		final String id = name().toLowerCase(java.util.Locale.ROOT);
		final ToolMaterial outil, marteau;
		final ArmorMaterial armure;
		final int solidite;

		Metal(TagKey<Block> trop, int usage, float vitesse, float degats, int enchant, int solidite, int[] d, float durete, float recul) {
			TagKey<Item> lingots = TagKey.create(Registries.ITEM, Reseau.id("lingots/" + id));
			this.solidite = solidite;
			outil = new ToolMaterial(trop, usage, vitesse, degats, enchant, lingots);
			// Trois fois plus lent par bloc, mais neuf blocs d'un coup.
			marteau = new ToolMaterial(trop, usage * 3, vitesse * .4f, degats, enchant, lingots);
			armure = armure(id, solidite, d, enchant, durete, recul, lingots);
		}
	}

	private static ArmorMaterial armure(String aspect, int solidite, int[] d, int enchant, float durete, float recul, TagKey<Item> lingots) {
		return new ArmorMaterial(solidite, Map.of(ArmorType.HELMET, d[0], ArmorType.CHESTPLATE, d[1], ArmorType.LEGGINGS, d[2], ArmorType.BOOTS, d[3]),
			enchant, SoundEvents.ARMOR_EQUIP_DIAMOND, durete, recul, lingots, ResourceKey.create(EquipmentAssets.ROOT_ID, Reseau.id(aspect)));
	}

	/** Tous nos objets, par nom, dans l'ordre d'affichage. */
	static final Map<String, Item> OBJETS = new LinkedHashMap<>();
	/** Combien de lingots vaut chaque pièce : le prix d'une amélioration à la Forge. */
	static final Map<String, Integer> PRIX = new LinkedHashMap<>();
	private static final Map<Item, Item> FONDU = new HashMap<>();

	static Item objet(String id) { return OBJETS.get(id); }

	private static Item ajouter(String id, Item.Properties p) {
		ResourceKey<Item> cle = ResourceKey.create(Registries.ITEM, Reseau.id(id));
		Item it = Registry.register(BuiltInRegistries.ITEM, cle, id.startsWith("arc_") ? new net.minecraft.world.item.BowItem(p.setId(cle)) : new Objet(p.setId(cle)));
		OBJETS.put(id, it);
		return it;
	}

	/** Un objet à nous : le fabriquer fait monter un métier. */
	private static final class Objet extends Item {
		Objet(Item.Properties p) { super(p); }

		@Override public void onCraftedBy(ItemStack s, net.minecraft.world.entity.player.Player j) { super.onCraftedBy(s, j); if (j instanceof ServerPlayer p) Metiers.fabrique(p, s); }
	}

	/** Le métal des huit armes : il sert à les réparer. */
	static final Map<String, Metal> ARMES = new LinkedHashMap<>();

	private static void arme(String id, Metal m, Item.Properties p) { ARMES.put(id, m); ajouter(id, p); }

	private static Block bloc(String id, Function<BlockBehaviour.Properties, Block> f, BlockBehaviour.Properties p) {
		ResourceKey<Block> cle = ResourceKey.create(Registries.BLOCK, Reseau.id(id));
		Block b = Registry.register(BuiltInRegistries.BLOCK, cle, f.apply(p.setId(cle)));
		ResourceKey<Item> ci = ResourceKey.create(Registries.ITEM, Reseau.id(id));
		OBJETS.put(id, Registry.register(BuiltInRegistries.ITEM, ci, new BlockItem(b, new Item.Properties().useBlockDescriptionPrefix().setId(ci))));
		return b;
	}

	static void enregistrer() {
		PRIX.putAll(Map.of("epee", 2, "pioche", 3, "hache", 3, "pelle", 1, "marteau", 5, "casque", 5, "plastron", 8, "jambieres", 7, "bottes", 4));
		bloc("broyeur", p -> new Machines.Bloc(p, "broyeur"), BlockBehaviour.Properties.ofFullCopy(Blocks.BLAST_FURNACE).lightLevel(e -> 0).noOcclusion());
		bloc("forge", p -> new Machines.Bloc(p, "forge"), BlockBehaviour.Properties.ofFullCopy(Blocks.BLAST_FURNACE).lightLevel(e -> 9).noOcclusion());
		bloc("minerai_ambrine", Block::new, BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_ORE));
		bloc("minerai_ambrine_profond", Block::new, BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE_IRON_ORE));
		bloc("minerai_givrine", Block::new, BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE_DIAMOND_ORE));
		bloc("minerai_braisite", Block::new, BlockBehaviour.Properties.ofFullCopy(Blocks.NETHER_GOLD_ORE).strength(8, 12));
		bloc("minerai_astrium", Block::new, BlockBehaviour.Properties.ofFullCopy(Blocks.END_STONE).strength(12, 20));
		for (Metal m : Metal.values()) {
			String s = "_" + m.id;
			FONDU.put(ajouter("brut" + s, base(m)), ajouter("lingot" + s, base(m)));
			ajouter("epee" + s, base(m).sword(m.outil, 4, -2.4f));
			ajouter("pioche" + s, base(m).pickaxe(m.outil, 1, -2.8f));
			ajouter("hache" + s, base(m).axe(m.outil, 3, -3));
			ajouter("pelle" + s, base(m).shovel(m.outil, 1.5f, -3));
			ajouter("marteau" + s, base(m).pickaxe(m.marteau, 1, -3.2f));
			piece("casque" + s, m, ArmorType.HELMET);
			piece("plastron" + s, m, ArmorType.CHESTPLATE);
			piece("jambieres" + s, m, ArmorType.LEGGINGS);
			piece("bottes" + s, m, ArmorType.BOOTS);
		}
		Metal a = Metal.ASTRIUM;
		ArmorMaterial aile = armure("astrium_aile", a.solidite, new int[] {4, 9, 7, 4}, 18, 3.5f, .12f, TagKey.create(Registries.ITEM, Reseau.id("lingots/astrium")));
		ajouter("plastron_aile", new Item.Properties().humanoidArmor(aile, ArmorType.CHESTPLATE).durability(ArmorType.CHESTPLATE.getDurability(a.solidite)).component(DataComponents.GLIDER, Unit.INSTANCE));
		for (String s : new String[] {"iron", "gold", "copper"}) FONDU.put(vanille("raw_" + s), vanille(s + "_ingot"));

		for (String s : new String[] {"seve", "os_calcine", "poussiere_etoile", "cristal_araignee", "flamme_spectre", "plaque_garde", "manche_runique", "coeur_magma"}) ajouter(s, new Item.Properties());
		for (String s : new String[] {"eclat_gele", "coeur_bete", "plume_reine", "ame_seigneur"}) ajouter(s, new Item.Properties().rarity(Rarity.EPIC).fireResistant());
		arme("epee_seve", Metal.AMBRINE, new Item.Properties().sword(Metal.AMBRINE.outil, 5, -2.4f));
		arme("marteau_racines", Metal.AMBRINE, new Item.Properties().pickaxe(Metal.AMBRINE.marteau, 5, -3.2f));
		arme("epee_hiver", Metal.GIVRINE, new Item.Properties().sword(Metal.GIVRINE.outil, 5, -2.4f));
		arme("arc_blizzard", Metal.GIVRINE, new Item.Properties().durability(900).enchantable(14));
		arme("hache_magma", Metal.BRAISITE, new Item.Properties().fireResistant().axe(Metal.BRAISITE.outil, 4, -3));
		arme("epee_volcan", Metal.BRAISITE, new Item.Properties().fireResistant().sword(Metal.BRAISITE.outil, 5, -2.4f));
		arme("baton_celeste", Metal.ASTRIUM, new Item.Properties().fireResistant().durability(1200).enchantable(18));
		arme("epee_etoile", Metal.ASTRIUM, new Item.Properties().fireResistant().sword(Metal.ASTRIUM.outil, 5, -2.4f));
		for (String s : Pouvoirs.sticks()) ajouter("stick_" + s, s.equals("god") ? new Item.Properties().durability(Pouvoirs.USURE_GOD).rarity(Rarity.EPIC).fireResistant() : new Item.Properties().stacksTo(1));
		ajouter("lanterne", new Item.Properties().stacksTo(1));
		BlockBehaviour.Properties cage = BlockBehaviour.Properties.ofFullCopy(Blocks.SPAWNER).strength(3, 12);
		Block spawner = bloc("spawner", Fermes.Cage::new, cage);
		BlockEntityTypes.MOB_SPAWNER.addValidBlock(spawner);
		bloc("foreuse", p -> new Fermes.Machine(p, "foreuse"), BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).strength(3, 12).noOcclusion());
		bloc("attrape_etoiles", p -> new Fermes.Machine(p, "attrape_etoiles"), BlockBehaviour.Properties.ofFullCopy(Blocks.AMETHYST_BLOCK).strength(2, 6).noOcclusion().lightLevel(e -> 8));
		bloc("pousse_ancienne", p -> new Fermes.Machine(p, "pousse_ancienne"), BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_WOOD).strength(1, 3).noOcclusion());
		Coffres.enregistrer(java.util.Arrays.stream(Coffres.Sorte.values()).map(c -> bloc(c.id, p -> new Coffres.Bloc(p, c), BlockBehaviour.Properties.ofFullCopy(Blocks.CHEST).strength(3, 12).noOcclusion())).toArray(Block[]::new));
		ajouter("rune", new Item.Properties().durability(Coffres.VIDE).rarity(Rarity.RARE));
		bloc("souche", Block::new, BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_WOOD).strength(3, 6).noLootTable().noOcclusion());

		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, ResourceKey.create(Registries.CREATIVE_MODE_TAB, Reseau.id("cabane")), FabricCreativeModeTab.builder()
			.icon(() -> new ItemStack(objet("epee_astrium"))).title(Component.translatable("creativeTab.cabane")).displayItems((p, sortie) -> OBJETS.values().forEach(sortie::accept)).build());

		BiomeModifications.addFeature(BiomeSelectors.tag(net.minecraft.tags.BiomeTags.IS_FOREST), GenerationStep.Decoration.VEGETAL_DECORATION, ResourceKey.create(Registries.PLACED_FEATURE, Reseau.id("souche")));
		filon("ambrine", BiomeSelectors.foundInOverworld());
		filon("givrine", BiomeSelectors.foundInOverworld());
		java.util.Set<String> gel = java.util.Set.of("frozen_peaks", "jagged_peaks", "snowy_slopes", "grove", "ice_spikes", "snowy_plains", "snowy_taiga", "frozen_river", "ice_caves");
		filon("givrine_gelee", c -> gel.contains(c.getBiomeKey().identifier().getPath()));
		filon("braisite", BiomeSelectors.foundInTheNether());
		filon("astrium", BiomeSelectors.foundInTheEnd());

		// Les outils en braisite rendent des lingots au lieu du minerai brut.
		LootTableEvents.MODIFY_DROPS.register((table, c, butin) -> {
			if (!c.hasParameter(LootContextParams.BLOCK_STATE) || !c.hasParameter(LootContextParams.TOOL) || !(c.getOptional(LootContextParams.TOOL) instanceof ItemStack t) || !est(t, "braisite")) return;
			for (int i = 0; i < butin.size(); i++) {
				Item f = FONDU.get(butin.get(i).getItem());
				if (f != null) butin.set(i, new ItemStack(f, butin.get(i).getCount()));
			}
		});
	}

	/** Ce que donne un minerai brut une fois fondu, ou null. */
	static Item fondu(Item brut) { return FONDU.get(brut); }

	static Map<Item, Item> bruts() { return FONDU; }

	private static Item vanille(String id) { return BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(id)); }

	private static Item.Properties base(Metal m) { return m.ordinal() >= Metal.BRAISITE.ordinal() ? new Item.Properties().fireResistant() : new Item.Properties(); }

	private static void piece(String id, Metal m, ArmorType t) { ajouter(id, base(m).humanoidArmor(m.armure, t).durability(t.getDurability(m.solidite))); }

	private static void filon(String nom, Predicate<BiomeSelectionContext> ou) {
		BiomeModifications.addFeature(ou, GenerationStep.Decoration.UNDERGROUND_ORES, ResourceKey.create(Registries.PLACED_FEATURE, Reseau.id(nom)));
	}

	static String nom(ItemStack s) {
		Identifier i = BuiltInRegistries.ITEM.getKey(s.getItem());
		return i.getNamespace().equals("cabane") ? i.getPath() : "";
	}

	private static boolean est(ItemStack s, String metal) { return nom(s).endsWith("_" + metal); }

	private static boolean porte(LivingEntity p, EquipmentSlot ou, String... noms) {
		String n = nom(p.getItemBySlot(ou));
		for (String x : noms) if (n.equals(x)) return true;
		return false;
	}

	public static boolean saute(LivingEntity p) { return porte(p, EquipmentSlot.FEET, "bottes_astrium"); }

	/** Chaque seconde : les pouvoirs des armures portées. */
	static void seconde(ServerPlayer p) {
		String n = Outils.nom(p);
		boolean tete = porte(p, EquipmentSlot.HEAD, "casque_astrium");
		// 15 secondes : en dessous de 10, la vision nocturne clignote.
		if (tete) Outils.run("effect give " + n + " minecraft:night_vision 15 0 true");
		if (tete != Donnees.de(p).souffle) {
			Donnees.de(p).souffle = tete;
			Outils.run("attribute " + n + " minecraft:submerged_mining_speed modifier remove cabane:astrium");
			if (tete) Outils.run("attribute " + n + " minecraft:submerged_mining_speed modifier add cabane:astrium 0.8 add_value");
		}
		if (porte(p, EquipmentSlot.CHEST, "plastron_braisite")) Outils.run("effect give " + n + " minecraft:fire_resistance 3 0 true");
		if (porte(p, EquipmentSlot.LEGS, "jambieres_ambrine")) Outils.run("effect give " + n + " minecraft:speed 3 0 true");
	}

	/** À chaque instant : l'eau gèle sous les bottes en givrine. */
	static void instant(ServerPlayer p) {
		if (!p.onGround() || p.isSpectator() || !porte(p, EquipmentSlot.FEET, "bottes_givrine")) return;
		Level l = p.level();
		BlockPos c = p.blockPosition().below();
		for (BlockPos b : BlockPos.betweenClosed(c.offset(-2, 0, -2), c.offset(2, 0, 2))) {
			BlockState e = l.getBlockState(b);
			if (e.getBlock() == Blocks.WATER && e.getFluidState().isSource() && l.getBlockState(b.above()).isAir()) {
				BlockState glace = Blocks.FROSTED_ICE.defaultBlockState();
				if (l.setBlockAndUpdate(b.immutable(), glace)) l.scheduleTick(b.immutable(), Blocks.FROSTED_ICE, 60 + l.getRandom().nextInt(60));
			}
		}
	}

	/** Les armes en givrine ralentissent. */
	static void frappe(LivingEntity cible, DamageSource s) {
		if (s.getEntity() instanceof LivingEntity a && s.getDirectEntity() == a && est(a.getMainHandItem(), "givrine")) Outils.run("effect give " + cible.getUUID() + " minecraft:slowness 3 1");
	}

	private static boolean enCours;

	/** Le marteau casse aussi les huit blocs autour, dans le plan de la face visée. Accroupi, il n'en casse qu'un. */
	static void marteler(ServerPlayer p, BlockPos pos, BlockState etat) {
		if (enCours || p.isShiftKeyDown() || !nom(p.getMainHandItem()).startsWith("marteau_") || !Metiers.marteau(p) && !nom(p.getMainHandItem()).equals("marteau_racines") || !etat.is(BlockTags.MINEABLE_WITH_PICKAXE)) return;
		HitResult vise = p.pick(6, 0, false);
		// Le bloc vient de disparaître : le regard tombe souvent derrière lui, mais la direction reste la bonne.
		Direction.Axis axe = vise instanceof BlockHitResult v && vise.getType() == HitResult.Type.BLOCK ? v.getDirection().getAxis() : Math.abs(p.getXRot()) > 50 ? Direction.Axis.Y : p.getDirection().getAxis();
		if (Math.abs(p.getXRot()) > 60) axe = Direction.Axis.Y;
		else if (Math.abs(p.getXRot()) < 30) axe = p.getDirection().getAxis();
		float durete = etat.getDestroySpeed(p.level(), pos);
		enCours = true;
		try {
			for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) {
				if (a == 0 && b == 0) continue;
				BlockPos q = axe == Direction.Axis.Y ? pos.offset(a, 0, b) : axe == Direction.Axis.X ? pos.offset(0, a, b) : pos.offset(a, b, 0);
				BlockState e = p.level().getBlockState(q);
				float d = e.getDestroySpeed(p.level(), q);
				// Rien de beaucoup plus dur que le bloc visé : sinon taper la pierre servirait à casser l'obsidienne.
				if (e.is(BlockTags.MINEABLE_WITH_PICKAXE) && !e.hasBlockEntity() && d >= 0 && d <= durete + 3 && p.getMainHandItem().isCorrectToolForDrops(e)) p.gameMode.destroyBlock(q);
				if (!nom(p.getMainHandItem()).startsWith("marteau_")) return;
			}
		} finally { enCours = false; }
	}
}
