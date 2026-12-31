package fr.cabane;

import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BlocksAttacks;
import net.minecraft.world.item.component.ItemAttributeModifiers;

/** Le combat de la 1.7 : pas de recharge, parade à l'épée, recul en l'air. Le reste est dans les mixins PlayerMixin, LivingEntityMixin, FoodDataMixin et FishingHookMixin. */
public final class Combat {
	static void enregistrer() {
		DefaultItemComponentEvents.MODIFY.register(ctx -> ctx.modify(i -> epee(i) || hache(i), (b, i) -> {
			ItemAttributeModifiers a = b.get(DataComponents.ATTRIBUTE_MODIFIERS);
			if (a != null && BuiltInRegistries.ITEM.getKey(i).getNamespace().equals("minecraft")) b.set(DataComponents.ATTRIBUTE_MODIFIERS, degats(a, i));
			// La réduction est calculée dans pare() : ce composant ne sert qu'à lever l'épée au clic droit.
			if (epee(i)) b.set(DataComponents.BLOCKS_ATTACKS, new BlocksAttacks(0, 0, List.of(), new BlocksAttacks.ItemDamageFunction(1, 0, 0), Optional.empty(), Optional.empty(), Optional.empty()));
		}));
		// Une main gauche utile garde le clic droit : bouclier, nourriture, torche... L'épée ne pare que si elle est libre.
		UseItemCallback.EVENT.register((joueur, level, main) -> main == InteractionHand.MAIN_HAND && joueur.getItemInHand(main).is(ItemTags.SWORDS) && !libre(joueur.getOffhandItem()) ? InteractionResult.FAIL : InteractionResult.PASS);
	}

	private static String nom(Item i) { return BuiltInRegistries.ITEM.getKey(i).getPath(); }

	private static boolean epee(Item i) { return nom(i).endsWith("_sword") || nom(i).startsWith("epee_"); }

	private static boolean hache(Item i) { return nom(i).endsWith("_axe"); }

	private static boolean libre(ItemStack s) { return s.isEmpty() || s.is(Items.TOTEM_OF_UNDYING) || s.is(ItemTags.ARROWS); }

	/** L'épée redevient la meilleure arme : un point de plus pour elle, et la hache juste en dessous. */
	private static ItemAttributeModifiers degats(ItemAttributeModifiers a, Item i) {
		String n = nom(i);
		double hache = n.startsWith("netherite") ? 7 : n.startsWith("diamond") ? 6 : n.startsWith("iron") ? 5 : n.startsWith("stone") || n.startsWith("copper") ? 4 : 3;
		ItemAttributeModifiers.Builder b = ItemAttributeModifiers.builder();
		for (ItemAttributeModifiers.Entry e : a.modifiers()) {
			AttributeModifier m = e.modifier();
			if (e.attribute().equals(Attributes.ATTACK_DAMAGE)) m = new AttributeModifier(m.id(), epee(i) ? m.amount() + 1 : hache, m.operation());
			b.add(e.attribute(), m, EquipmentSlotGroup.MAINHAND);
		}
		return b.build();
	}

	/** Vrai si ce joueur a l'épée levée. */
	public static boolean pare(LivingEntity e) {
		ItemStack s = e.getItemBlockingWith();
		return s != null && s.is(ItemTags.SWORDS);
	}

	/** Dégâts reçus : l'épée levée en retire la moitié, de tous les côtés. */
	public static float recus(LivingEntity e, DamageSource s, float degats) {
		// Le bouclier d'un garde arrête l'essentiel de ce qui vient de face.
		if (e.getType() == Creatures.TYPES.get("garde") && s.getEntity() != null && !Cryptes.dansLeDos(e, s.getEntity())) degats *= .4f;
		return degats > 0 && !s.is(DamageTypeTags.BYPASSES_ARMOR) && pare(e) ? (degats + 1) / 2 : degats;
	}

	/** Contre un joueur, la vie remonte lentement, comme avant : manger ou une pomme dorée fait la différence. */
	public static boolean contreJoueur(ServerPlayer p) { return Zone.enCombat(p) || Duels.occupe(p); }
}
