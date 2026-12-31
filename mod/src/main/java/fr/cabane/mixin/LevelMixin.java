package fr.cabane.mixin;

import fr.cabane.Zone;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Level.class)
abstract class LevelMixin {
	@Inject(method = "setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z", at = @At("HEAD"), cancellable = true)
	private void cabane$fige(BlockPos pos, BlockState etat, int drapeaux, int profondeur, CallbackInfoReturnable<Boolean> ci) {
		if (Zone.fige((Level) (Object) this, pos, etat)) ci.setReturnValue(false);
	}
}
