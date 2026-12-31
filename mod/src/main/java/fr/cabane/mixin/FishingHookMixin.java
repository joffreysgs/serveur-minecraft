package fr.cabane.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FishingHook.class)
abstract class FishingHookMixin {
	/** L'hameçon repousse le joueur touché. */
	@Inject(method = "onHitEntity", at = @At("TAIL"))
	private void cabane$repousse(EntityHitResult r, CallbackInfo ci) {
		FishingHook h = (FishingHook) (Object) this;
		if (h.level() instanceof ServerLevel l && r.getEntity() instanceof ServerPlayer p) p.hurtServer(l, h.damageSources().thrown(h, h.getOwner()), 0);
	}
}
