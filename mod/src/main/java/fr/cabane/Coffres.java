package fr.cabane;

import java.util.List;
import java.util.Locale;
import java.util.stream.IntStream;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Les coffres à runes : une rune pleine répare ce qui est rangé, se vide, puis se recharge. Sa charge est son usure : 0, elle est pleine. */
public final class Coffres {
	/** Solidité rendue par une rune pleine, et usure d'une rune vide. */
	public static final int SOIN = 250, VIDE = 3600;

	/** Rangées de neuf cases, runes, et charge reprise par seconde : 30, 20, 15 et 10 minutes pour une rune vide. */
	public enum Sorte {
		AMBRINE(3, 4, 2), GIVRINE(4, 4, 3), BRAISITE(5, 5, 4), ASTRIUM(6, 5, 6);

		public final String id = "coffre_" + name().toLowerCase(Locale.ROOT);
		public final int rangees, runes, vitesse;
		public MenuType<Menu> menu;

		Sorte(int rangees, int runes, int vitesse) { this.rangees = rangees; this.runes = runes; this.vitesse = vitesse; }

		public int cases() { return rangees * 9; }

		public int total() { return cases() + runes; }
	}

	private static BlockEntityType<Entite> TYPE;

	static void enregistrer(Block... blocs) {
		TYPE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, ResourceKey.create(Registries.BLOCK_ENTITY_TYPE, Reseau.id("coffre")), FabricBlockEntityTypeBuilder.<Entite>create(Entite::new, blocs).build());
		for (Sorte s : Sorte.values()) s.menu = Registry.register(BuiltInRegistries.MENU, ResourceKey.create(Registries.MENU, Reseau.id(s.id)), new MenuType<Menu>((id, inv) -> new Menu(s, id, inv, new SimpleContainer(s.total()), new SimpleContainerData(1)), FeatureFlags.VANILLA_SET));
	}

	static boolean rune(ItemStack s) { return Materiaux.nom(s).equals("rune"); }

	/** Ce qu'une rune peut réparer. Le stick GOD se recharge à la Forge. */
	public static boolean abime(ItemStack s) { return s.isDamaged() && !rune(s) && !Materiaux.nom(s).equals("stick_god"); }

	/** La case la plus usée parmi les n premières, sauf une, ou -1. */
	public static int plusAbime(List<ItemStack> l, int n, int sauf) {
		int pire = -1;
		float usure = 0;
		for (int i = 0; i < n; i++) {
			ItemStack s = l.get(i);
			if (i == sauf || !abime(s) || (float) s.getDamageValue() / s.getMaxDamage() <= usure) continue;
			usure = (float) s.getDamageValue() / s.getMaxDamage();
			pire = i;
		}
		return pire;
	}

	/**
	 * Avance jusqu'au prochain changement, et rend les secondes passées : au plus max, ou 0 s'il n'y a plus rien à faire.
	 * Une seule rune répare à la fois, en une seconde. Un objet commencé (cible) est fini avant d'en prendre un autre.
	 */
	public static long pas(List<ItemStack> l, Sorte s, ContainerData cible, long max) {
		int n = s.cases();
		if (cible.get(0) < 0 || !abime(l.get(cible.get(0)))) cible.set(0, plusAbime(l, n, -1));
		ItemStack pleine = null;
		int manque = Integer.MAX_VALUE;
		for (ItemStack r : l.subList(n, s.total())) {
			if (r.isEmpty()) continue;
			if (r.getDamageValue() == 0) pleine = pleine == null ? r : pleine;
			else manque = Math.min(manque, r.getDamageValue());
		}
		boolean repare = pleine != null && cible.get(0) >= 0;
		if (!repare && manque == Integer.MAX_VALUE) return 0;
		long t = repare ? 1 : Math.min(max, (manque + s.vitesse - 1) / s.vitesse);
		for (ItemStack r : l.subList(n, s.total())) if (!r.isEmpty()) r.setDamageValue((int) Math.max(0, r.getDamageValue() - t * s.vitesse));
		if (repare) {
			ItemStack o = l.get(cible.get(0));
			o.setDamageValue(Math.max(0, o.getDamageValue() - SOIN));
			pleine.setDamageValue(VIDE);
		}
		return t;
	}

	static final class Bloc extends Block implements EntityBlock {
		/** 0 : fermé, 3 : ouvert. */
		private static final IntegerProperty COUVERCLE = IntegerProperty.create("couvercle", 0, 3);
		/** Les runes pleines, visibles sur le devant. La cinquième ne sert pas aux coffres qui en ont quatre. */
		private static final BooleanProperty[] RUNES = IntStream.range(0, 5).mapToObj(i -> BooleanProperty.create("rune" + i)).toArray(BooleanProperty[]::new);
		private static final VoxelShape FORME = Block.box(1, 0, 1, 15, 14, 15);
		private final Sorte sorte;

		Bloc(BlockBehaviour.Properties p, Sorte s) {
			super(p);
			sorte = s;
			BlockState e = defaultBlockState().setValue(COUVERCLE, 0);
			for (BooleanProperty r : RUNES) e = e.setValue(r, false);
			registerDefaultState(e);
		}

		@Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(BlockStateProperties.HORIZONTAL_FACING, COUVERCLE).add(RUNES); }

		@Override public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, c.getHorizontalDirection().getOpposite()); }

		@Override protected VoxelShape getShape(BlockState e, BlockGetter l, BlockPos pos, CollisionContext c) { return FORME; }

		@Override public BlockEntity newBlockEntity(BlockPos pos, BlockState e) { return new Entite(pos, e); }

		@Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState e, BlockEntityType<T> t) { return l.isClientSide() || t != TYPE ? null : (m, pos, etat, c) -> ((Entite) c).instant((ServerLevel) m, pos, etat); }

		/** Sert aussi aux modérateurs en spectateur. */
		@Override protected MenuProvider getMenuProvider(BlockState e, Level l, BlockPos pos) { return l.getBlockEntity(pos) instanceof Entite c ? c : null; }

		@Override
		protected InteractionResult useWithoutItem(BlockState e, Level l, BlockPos pos, Player j, BlockHitResult r) {
			if (j instanceof ServerPlayer p) p.openMenu(getMenuProvider(e, l, pos));
			return InteractionResult.SUCCESS;
		}
	}

	static final class Entite extends BaseContainerBlockEntity implements WorldlyContainer {
		private final Sorte sorte;
		private NonNullList<ItemStack> objets;
		/** Jusqu'où ce coffre est à jour : ce qui s'est passé pendant qu'il était loin de tout joueur se rattrape d'un coup. */
		private long vu = Donnees.horloge();
		/** La case de l'objet en réparation, ou -1. */
		private final ContainerData cible = new SimpleContainerData(1);

		Entite(BlockPos pos, BlockState e) {
			super(TYPE, pos, e);
			sorte = ((Bloc) e.getBlock()).sorte;
			objets = NonNullList.withSize(sorte.total(), ItemStack.EMPTY);
			cible.set(0, -1);
		}

		private void instant(ServerLevel l, BlockPos pos, BlockState e) {
			long reste = Donnees.horloge() - vu, t;
			vu += reste;
			boolean change = false;
			for (; reste > 0 && (t = pas(objets, sorte, cible, reste)) > 0; reste -= t) change = true;
			if (change) setChanged();
			BlockState voulu = e;
			for (int i = 0; i < sorte.runes; i++) { ItemStack r = objets.get(sorte.cases() + i); voulu = voulu.setValue(Bloc.RUNES[i], !r.isEmpty() && r.getDamageValue() == 0); }
			boolean regarde = l.players().stream().anyMatch(p -> !p.isSpectator() && p.containerMenu instanceof Menu m && m.coffre == this);
			int angle = e.getValue(Bloc.COUVERCLE), vers = Math.clamp(angle + (regarde ? 1 : -1), 0, 3);
			if (vers != angle && angle == (regarde ? 0 : 3)) l.playSound(null, pos, BuiltInRegistries.SOUND_EVENT.getValue(Identifier.withDefaultNamespace("block.chest." + (regarde ? "open" : "close"))), SoundSource.BLOCKS, .5f, 1);
			voulu = voulu.setValue(Bloc.COUVERCLE, vers);
			if (voulu != e) l.setBlock(pos, voulu, Block.UPDATE_CLIENTS);
		}

		@Override protected void loadAdditional(ValueInput in) {
			super.loadAdditional(in);
			objets = NonNullList.withSize(sorte.total(), ItemStack.EMPTY);
			ContainerHelper.loadAllItems(in, objets);
			// Une sauvegarde remise en place peut porter une horloge en avance.
			vu = Math.min(Donnees.horloge(), in.getLongOr("vu", vu));
			cible.set(0, in.getIntOr("cible", -1));
		}

		@Override protected void saveAdditional(ValueOutput out) {
			super.saveAdditional(out);
			ContainerHelper.saveAllItems(out, objets);
			out.putLong("vu", vu);
			out.putInt("cible", cible.get(0));
		}

		@Override public int getContainerSize() { return objets.size(); }

		@Override protected NonNullList<ItemStack> getItems() { return objets; }

		@Override protected void setItems(NonNullList<ItemStack> l) { objets = l; }

		@Override protected Component getDefaultName() { return Component.translatable("block.cabane." + sorte.id); }

		@Override protected AbstractContainerMenu createMenu(int id, Inventory inv) { return new Menu(sorte, id, inv, this, cible); }

		@Override public boolean canPlaceItem(int i, ItemStack s) { return i < sorte.cases() || rune(s); }

		/** Les entonnoirs ne voient pas les cases à runes. */
		@Override public int[] getSlotsForFace(Direction d) { return IntStream.range(0, sorte.cases()).toArray(); }

		@Override public boolean canPlaceItemThroughFace(int i, ItemStack s, Direction d) { return true; }

		@Override public boolean canTakeItemThroughFace(int i, ItemStack s, Direction d) { return true; }
	}

	public static final class Menu extends AbstractContainerMenu {
		/** Place des cases dans l'écran : le coffre, puis la colonne des runes. */
		public static final int X = 9, Y = 22, RUNES_X = 183, RUNE_H = 21;
		private final Sorte sorte;
		public final ContainerData cible;
		private final Container coffre;

		Menu(Sorte s, int id, Inventory inv, Container c, ContainerData cible) {
			super(s.menu, id);
			checkContainerSize(c, s.total());
			sorte = s;
			coffre = c;
			this.cible = cible;
			for (int i = 0; i < s.cases(); i++) addSlot(new Slot(c, i, X + i % 9 * 18, Y + i / 9 * 18, Slot.Section.CONTAINER));
			for (int i = 0; i < s.runes; i++) addSlot(new Slot(c, s.cases() + i, RUNES_X, Y + i * RUNE_H, Slot.Section.INPUT) {
				@Override public boolean mayPlace(ItemStack o) { return rune(o); }

				/** Pour le jeu, ne change que le dessin. Pour Inventory Profiles, ces cases ne sont pas à trier : sans ça, il en sort les runes. */
				@Override public boolean isFake() { return true; }
			});
			addStandardInventorySlots(inv, X, Y + s.rangees * 18 + 14);
			addDataSlots(cible);
		}

		@Override public boolean stillValid(Player p) { return coffre.stillValid(p); }

		@Override
		public ItemStack quickMoveStack(Player p, int i) {
			Slot q = slots.get(i);
			ItemStack s = q.getItem(), avant = s.copy();
			int n = sorte.cases(), t = sorte.total();
			boolean bouge = !s.isEmpty() && (i < t ? moveItemStackTo(s, t, slots.size(), true) : rune(s) && moveItemStackTo(s, n, t, false) || moveItemStackTo(s, 0, n, false));
			if (!bouge) return ItemStack.EMPTY;
			if (s.isEmpty()) q.setByPlayer(ItemStack.EMPTY); else q.setChanged();
			return avant;
		}
	}
}
