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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Le broyeur et la forge. Le serveur décide de tout : l'écran ne fait qu'envoyer le bouton cliqué. */
final class Machines {
	static final class Bloc extends Block {
		private final String page;

		Bloc(BlockBehaviour.Properties p, String page) { super(p); this.page = page; }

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

	private static int compter(ServerPlayer p, Item it) {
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
			if (cout > 0) option(p, l, "reparer", "Réparer entièrement", m, cout, null);
			Materiaux.Metal haut = suivant(m);
			if (haut != null && !n.equals("plastron_aile")) option(p, l, "ameliorer", "Passer en " + haut.id + ", enchantements gardés", haut, Metiers.prixAmelioration(p, haut.ordinal(), Materiaux.PRIX.get(piece(n))), id(Materiaux.objet(piece(n) + "_" + haut.id)));
		}
		if (n.equals("plastron_astrium")) {
			option(p, l, "ailer", "Ajouter tes élytres", Materiaux.Metal.ASTRIUM, Metiers.prixAmelioration(p, 3, LINGOTS_AILES), "cabane:plastron_aile");
			if (elytres(p) < 0) { JsonObject x = l.get(l.size() - 1).getAsJsonObject(); x.addProperty("possible", false); x.addProperty("texte", "Ajouter des élytres (à avoir sur toi)"); }
		}
		if (n.equals("plastron_aile")) option(p, l, "separer", "Séparer le plastron et les élytres", Materiaux.Metal.ASTRIUM, 0, "cabane:plastron_astrium");
		o.add("options", l);
	}

	private static void option(ServerPlayer p, JsonArray l, String action, String texte, Materiaux.Metal m, int cout, String donne) {
		JsonObject x = new JsonObject();
		Item lingot = Materiaux.objet("lingot_" + m.id);
		x.addProperty("action", action);
		x.addProperty("texte", texte);
		x.addProperty("cout", cout);
		x.addProperty("lingot", id(lingot));
		x.addProperty("ai", compter(p, lingot));
		x.addProperty("donne", donne == null ? "" : donne);
		x.addProperty("possible", compter(p, lingot) >= cout);
		l.add(x);
	}

	private static String piece(String n) { return n.contains("_") ? n.substring(0, n.indexOf('_')) : ""; }

	private static Materiaux.Metal metal(String n) {
		if (n.equals("plastron_aile")) return Materiaux.Metal.ASTRIUM;
		if (Materiaux.PRIX.containsKey(piece(n))) for (Materiaux.Metal m : Materiaux.Metal.values()) if (n.endsWith("_" + m.id)) return m;
		return null;
	}

	private static Materiaux.Metal suivant(Materiaux.Metal m) { return m.ordinal() + 1 < Materiaux.Metal.values().length ? Materiaux.Metal.values()[m.ordinal() + 1] : null; }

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
		if (m == null) return;
		ItemStack neuf;
		switch (action) {
			case "reparer" -> {
				int cout = Metiers.prixReparation(p, reparation(s, n));
				if (cout == 0 || !payer(p, m, cout)) return;
				Economie.travailler(p, Metiers.FORGERON, 4 * cout);
				s.setDamageValue(0);
				neuf = s;
			}
			case "ameliorer" -> {
				Materiaux.Metal haut = suivant(m);
				if (haut == null || n.equals("plastron_aile") || !payer(p, haut, Metiers.prixAmelioration(p, haut.ordinal(), Materiaux.PRIX.get(piece(n))))) return;
				Economie.travailler(p, Metiers.FORGERON, Materiaux.PRIX.get(piece(n)) * (2 + 2 * haut.ordinal()));
				neuf = copie(s, piece(n) + "_" + haut.id);
				neuf.setDamageValue(0);
			}
			case "ailer" -> {
				int e = elytres(p);
				if (!n.equals("plastron_astrium") || e < 0) return;
				// Les élytres sont gardées dans le plastron, avec leurs enchantements, pour être rendues telles quelles.
				String json = ItemStack.CODEC.encodeStart(Arene.ops(), p.getInventory().getItem(e)).getOrThrow().toString();
				if (!payer(p, Materiaux.Metal.ASTRIUM, Metiers.prixAmelioration(p, 3, LINGOTS_AILES))) return;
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
		if (!action.equals("separer")) Economie.fait(p, "forge");
		p.setItemInHand(InteractionHand.MAIN_HAND, neuf);
		Outils.son(Outils.nom(p), "block.anvil.use");
	}

	private static ItemStack copie(ItemStack s, String id) {
		ItemStack neuf = new ItemStack(Materiaux.objet(id));
		neuf.applyComponents(s.getComponentsPatch());
		return neuf;
	}

	private static boolean payer(ServerPlayer p, Materiaux.Metal m, int n) {
		Item lingot = Materiaux.objet("lingot_" + m.id);
		if (compter(p, lingot) < n) { Outils.refuser(p, "Il te faut " + n + " lingots."); return false; }
		prendre(p, lingot, n);
		return true;
	}
}
