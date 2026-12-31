package fr.cabane.mixin;

import fr.cabane.Metiers;
import fr.cabane.Zone;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Repas du fermier, et zone sûre. Dans la zone sûre, un objet ne s'utilise pas sur un bloc : ni poser, ni briquet, ni pelle. Ouvrir une porte reste possible. */
@Mixin(ItemStack.class)
abstract class ItemStackMixin {
	@Inject(method = "finishUsingItem", at = @At("HEAD"))
	private void cabane$mange(Level l, LivingEntity e, CallbackInfoReturnable<ItemStack> ci) { Metiers.mange(e, (ItemStack) (Object) this); }

	@Inject(method = "useOn", at = @At("HEAD"), cancellable = true)
	private void cabane$zone(UseOnContext ctx, CallbackInfoReturnable<InteractionResult> ci) {
		if (!(ctx.getPlayer() instanceof ServerPlayer p) || !Zone.interdit(p, ctx.getClickedPos()) && !Zone.interdit(p, ctx.getClickedPos().relative(ctx.getClickedFace()))) return;
		// Le jeu du joueur a déjà cru poser le bloc : on lui rend le bon nombre d'objets.
		p.inventoryMenu.sendAllDataToRemote();
		ci.setReturnValue(InteractionResult.FAIL);
	}
}
