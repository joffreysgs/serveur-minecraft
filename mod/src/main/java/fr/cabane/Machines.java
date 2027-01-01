package fr.cabane;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;

/** Le broyeur et la forge. Le serveur décide de tout : l'écran ne fait qu'envoyer le bouton cliqué. */
final class Machines {
	static final class Bloc extends Block {
		private final String page;

		Bloc(BlockBehaviour.Properties p, String page) { super(p); this.page = page; }

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(BlockStateProperties.HORIZONTAL_FACING); }

		/** La façade regarde celui qui la pose. */
		@Override
		public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, c.getHorizontalDirection().getOpposite()); }

		@Override
		protected InteractionResult useWithoutItem(BlockState e, Level l, BlockPos pos, Player j, BlockHitResult r) {
			if (j instanceof ServerPlayer p) {
				devant.put(p.getUUID(), new Poste(page, l, pos.immutable()));
				Actions.ouvrir(p, page);
			}
			return InteractionResult.SUCCESS;
		}
	}

	private record Poste(String page, Level monde, BlockPos pos) {}

	private static final Map<UUID, Poste> devant = new HashMap<>();
	private static final int PAR_CHARBON = 8, LINGOTS_AILES = 4;

	static void vider() { devant.clear(); }

	static void depart(ServerPlayer p) { devant.remove(p.getUUID()); }

	private static boolean present(ServerPlayer p, String page) {
		Poste d = devant.get(p.getUUID());
		return d != null && d.page.equals(page) && d.monde == p.level() && d.pos.closerToCenterThan(p.position(), 8) && d.monde.getBlockState(d.pos).getBlock() instanceof Bloc b && b.page.equals(page);
	}

	static int compter(ServerPlayer p, Item it) {
		int n = 0;
		for (int i = 0; i < 36; i++) if (p.getInventory().getItem(i).is(it)) n += p.getInventory().getItem(i).getCount();
		return n;
	}

	private static void prendre(ServerPlayer p, Item it, int n) {
		Inventory inv = p.getInventory();
		for (int i = 0; i < 36 && n > 0; i++) {
			ItemStack s = inv.getItem(i);
			if (!s.is(it)) continue;
			int pris = Math.min(n, s.getCount());
			s.shrink(pris);
			n -= pris;
		}
		inv.setChanged();
	}

	/** Prend n objets, ou rien s'il n'y en a pas assez. */
	static boolean retirer(ServerPlayer p, Item it, int n) {
		if (compter(p, it) < n) return false;
		prendre(p, it, n);
		return true;
	}

	static void donner(ServerPlayer p, ItemStack s) {
		while (!s.isEmpty()) {
			ItemStack part = s.split(Math.min(s.getCount(), s.getMaxStackSize()));
			if (!p.getInventory().add(part)) p.level().addFreshEntity(new ItemEntity(p.level(), p.getX(), p.getY(), p.getZ(), part));
		}
	}

	private static String id(Item i) { return BuiltInRegistries.ITEM.getKey(i).toString(); }

	// --- broyeur ---

	static void remplirBroyeur(ServerPlayer p, JsonObject o) {
		o.addProperty("ouvert", Metiers.broyeur(p));
		JsonArray l = new JsonArray();
		Materiaux.bruts().forEach((brut, lingot) -> {
			int n = compter(p, brut);
			if (n == 0) return;
			JsonObject x = new JsonObject();
			x.addProperty("objet", id(brut));
			x.addProperty("sortie", id(lingot));
			x.addProperty("ai", n);
			l.add(x);
		});
		o.add("bruts", l);
		o.addProperty("charbon", compter(p, Items.COAL) + compter(p, Items.CHARCOAL));
	}

	static void broyer(ServerPlayer p, String objet, int max) {
		if (!present(p, "broyeur") || max < 1 || !Metiers.broyeur(p)) return;
		Item brut = BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse(objet)), lingot = Materiaux.fondu(brut);
		if (lingot == null) return;
		int bois = compter(p, Items.CHARCOAL), charbon = compter(p, Items.COAL) + bois, n = Math.min(Math.min(max, compter(p, brut)), charbon * PAR_CHARBON);
		if (n == 0) { Outils.refuser(p, charbon == 0 ? "Il faut du charbon : un morceau broie " + PAR_CHARBON + " minerais." : "Tu n'en as pas sur toi."); return; }
		int brule = (n + PAR_CHARBON - 1) / PAR_CHARBON, deBois = Math.min(bois, brule);
		prendre(p, Items.CHARCOAL, deBois);
		prendre(p, Items.COAL, brule - deBois);
		prendre(p, brut, n);
		donner(p, new ItemStack(lingot, n * 2));
		if (n >= 4) Economie.travailler(p, Metiers.FORGERON, n / 4);
		Outils.son(Outils.nom(p), "block.grindstone.use");
	}

	// --- forge ---

	/** Ce que la forge peut faire de l'objet tenu en main. */
	static void remplirForge(ServerPlayer p, JsonObject o) {
		ItemStack s = p.getMainHandItem();
		String n = Materiaux.nom(s);
		o.addProperty("tenu", s.isEmpty() ? "" : id(s.getItem()));
		o.addProperty("titre", s.isEmpty() ? "" : s.getHoverName().getString());
		o.addProperty("usure", s.isDamageableItem() ? (s.getMaxDamage() - s.getDamageValue()) * 100 / s.getMaxDamage() : 100);
		JsonArray l = new JsonArray();
		Materiaux.Metal m = metal(n);
		if (m != null) {
			int cout = Metiers.prixReparation(p, reparation(s, n));
			if (cout > 0) option(p, l, "reparer", "Réparer entièrement", lingot(m), cout, null);
			Materiaux.Metal haut = suivant(n, m);
			if (haut != null) option(p, l, "ameliorer", "Passer en " + haut.id + ", enchantements gardés", lingot(haut), Metiers.prixAmelioration(p, Materiaux.PRIX.get(piece(n))), id(Materiaux.objet(piece(n) + "_" + haut.id)));
		}
		if (n.equals("plastron_astrium")) {
			option(p, l, "ailer", "Ajouter tes élytres", lingot(Materiaux.Metal.ASTRIUM), Metiers.prixAmelioration(p, LINGOTS_AILES), "cabane:plastron_aile");
			if (elytres(p) < 0) { JsonObject x = l.get(l.size() - 1).getAsJsonObject(); x.addProperty("possible", false); x.addProperty("texte", "Ajouter des élytres (à avoir sur toi)"); }
		}
		if (n.equals("plastron_aile")) option(p, l, "separer", "Séparer le plastron et les élytres", lingot(Materiaux.Metal.ASTRIUM), 0, "cabane:plastron_astrium");
		String depuis = conversion(s);
		if (depuis != null) option(p, l, "convertir", "Plaquer en " + metal(depuis).id + ", enchantements gardés", lingot(metal(depuis)), prixConversion(p, depuis), "cabane:" + depuis);
		if (n.equals("stick_god") && s.isDamaged()) option(p, l, "recharger", "Recharger pour 10 utilisations", recharge(p), Metiers.grandRuniste(p) ? 4 : 1, null);
		o.add("options", l);
	}

	private static void option(ServerPlayer p, JsonArray l, String action, String texte, Item lingot, int cout, String donne) {
		JsonObject x = new JsonObject();
		x.addProperty("action", action);
		x.addProperty("texte", texte);
		x.addProperty("cout", cout);
		x.addProperty("lingot", id(lingot));
		x.addProperty("ai", compter(p, lingot));
		x.addProperty("donne", donne == null ? "" : donne);
		x.addProperty("possible", compter(p, lingot) >= cout);
		l.add(x);
	}

	private static Item lingot(Materiaux.Metal m) { return Materiaux.objet("lingot_" + m.id); }

	private static Item recharge(ServerPlayer p) { return Materiaux.objet(Metiers.grandRuniste(p) ? "poussiere_etoile" : "ame_seigneur"); }

	private static final Map<String, String> PLAQUE = Map.of("iron", "ambrine", "diamond", "givrine", "netherite", "braisite"), PIECES = Map.of("helmet", "casque", "chestplate", "plastron", "leggings", "jambieres", "boots", "bottes");

	/** Notre pièce qui remplace cette pièce d'armure du jeu, ou null. */
	private static String conversion(ItemStack s) {
		String[] n = id(s.getItem()).replace("minecraft:", "").split("_");
		return n.length == 2 && PLAQUE.containsKey(n[0]) && PIECES.containsKey(n[1]) ? PIECES.get(n[1]) + "_" + PLAQUE.get(n[0]) : null;
	}

	/** Moitié prix par rapport à l'établi, puisqu'on part d'une armure. */
	private static int prixConversion(ServerPlayer p, String n) { return Metiers.prixAmelioration(p, (Materiaux.PRIX.get(piece(n)) + 1) / 2); }

	private static String piece(String n) { return n.contains("_") ? n.substring(0, n.indexOf('_')) : ""; }

	private static Materiaux.Metal metal(String n) {
		if (n.equals("plastron_aile")) return Materiaux.Metal.ASTRIUM;
		if (Materiaux.ARMES.containsKey(n)) return Materiaux.ARMES.get(n);
		if (Materiaux.PRIX.containsKey(piece(n))) for (Materiaux.Metal m : Materiaux.Metal.values()) if (n.endsWith("_" + m.id)) return m;
		return null;
	}

	private static Materiaux.Metal suivant(String n, Materiaux.Metal m) { return !Materiaux.ARMES.containsKey(n) && !n.equals("plastron_aile") && m.ordinal() + 1 < Materiaux.Metal.values().length ? Materiaux.Metal.values()[m.ordinal() + 1] : null; }

	/** Un lingot par quart d'usure entamé. */
	private static int reparation(ItemStack s, String n) { return s.isDamaged() ? (int) Math.ceil(s.getDamageValue() * 4.0 / s.getMaxDamage()) : 0; }

	private static int elytres(ServerPlayer p) {
		for (int i = 0; i < 36; i++) if (p.getInventory().getItem(i).is(Items.ELYTRA)) return i;
		return -1;
	}

	static void forger(ServerPlayer p, String action) {
		if (!present(p, "forge") || Duels.occupe(p)) return;
		ItemStack s = p.getMainHandItem();
		String n = Materiaux.nom(s);
		Materiaux.Metal m = metal(n);
		ItemStack neuf;
		if (action.equals("convertir")) {
			String vers = conversion(s);
			if (vers == null || !payer(p, lingot(metal(vers)), prixConversion(p, vers))) return;
			Economie.travailler(p, Metiers.FORGERON, 2 * Materiaux.PRIX.get(piece(vers)));
			neuf = copie(s, vers);
			neuf.setDamageValue(0);
			finir(p, neuf);
			return;
		}
		if (action.equals("recharger")) {
			if (!n.equals("stick_god") || !s.isDamaged() || !payer(p, recharge(p), Metiers.grandRuniste(p) ? 4 : 1)) return;
			s.setDamageValue(0);
			finir(p, s);
			return;
		}
		if (m == null) return;
		switch (action) {
			case "reparer" -> {
				int cout = Metiers.prixReparation(p, reparation(s, n));
				if (cout == 0 || !payer(p, lingot(m), cout)) return;
				Economie.travailler(p, Metiers.FORGERON, 4 * cout);
				s.setDamageValue(0);
				neuf = s;
			}
			case "ameliorer" -> {
				Materiaux.Metal haut = suivant(n, m);
				if (haut == null || !payer(p, lingot(haut), Metiers.prixAmelioration(p, Materiaux.PRIX.get(piece(n))))) return;
				Economie.travailler(p, Metiers.FORGERON, Materiaux.PRIX.get(piece(n)) * (2 + 2 * haut.ordinal()));
				neuf = copie(s, piece(n) + "_" + haut.id);
				neuf.setDamageValue(0);
			}
			case "ailer" -> {
				int e = elytres(p);
				if (!n.equals("plastron_astrium") || e < 0) return;
				// Les élytres sont gardées dans le plastron, avec leurs enchantements, pour être rendues telles quelles.
				String json = ItemStack.CODEC.encodeStart(Arene.ops(), p.getInventory().getItem(e)).getOrThrow().toString();
				if (!payer(p, lingot(Materiaux.Metal.ASTRIUM), Metiers.prixAmelioration(p, LINGOTS_AILES))) return;
				p.getInventory().setItem(e, ItemStack.EMPTY);
				neuf = copie(s, "plastron_aile");
				CompoundTag t = new CompoundTag();
				t.putString("elytres", json);
				neuf.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
			}
			case "separer" -> {
				if (!n.equals("plastron_aile")) return;
				CustomData d = s.get(DataComponents.CUSTOM_DATA);
				String json = d == null ? "" : d.copyTag().getStringOr("elytres", "");
				ItemStack ailes = json.isEmpty() ? new ItemStack(Items.ELYTRA) : ItemStack.CODEC.parse(Arene.ops(), JsonParser.parseString(json)).getOrThrow();
				neuf = copie(s, "plastron_astrium");
				neuf.remove(DataComponents.CUSTOM_DATA);
				donner(p, ailes);
			}
			default -> { return; }
		}
		if (action.equals("separer")) p.setItemInHand(InteractionHand.MAIN_HAND, neuf); else finir(p, neuf);
	}

	private static void finir(ServerPlayer p, ItemStack neuf) {
		Economie.fait(p, "forge");
		p.setItemInHand(InteractionHand.MAIN_HAND, neuf);
		Outils.son(Outils.nom(p), "block.anvil.use");
	}

	private static ItemStack copie(ItemStack s, String id) {
		ItemStack neuf = new ItemStack(Materiaux.objet(id));
		neuf.applyComponents(s.getComponentsPatch());
		return neuf;
	}

	private static boolean payer(ServerPlayer p, Item prix, int n) {
		if (retirer(p, prix, n)) return true;
		Outils.refuser(p, "Il t'en manque : " + n + " demandés.");
		return false;
	}
}
