package fr.cabane.mixin;

import fr.cabane.Cabane;
import fr.cabane.Metiers;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Retient les blocs posés par les joueurs : les recasser ne rapporte rien. */
@Mixin(BlockItem.class)
abstract class BlockItemMixin {
	@Inject(method = "place", at = @At("RETURN"))
	private void cabane$pose(BlockPlaceContext ctx, CallbackInfoReturnable<InteractionResult> ci) {
		if (!ctx.getLevel().isClientSide() && ci.getReturnValue().consumesAction()) {
			Cabane.pose(ctx.getLevel(), ctx.getClickedPos());
			if (ctx.getPlayer() instanceof ServerPlayer p) Metiers.planter(p, ctx.getClickedPos());
		}
	}
}
