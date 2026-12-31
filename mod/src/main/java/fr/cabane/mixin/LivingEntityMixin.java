package fr.cabane.mixin;

import fr.cabane.Combat;
import java.util.Optional;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Combat de la 1.7, côté victime. */
@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
	/** Un joueur déjà en l'air est relancé vers le haut : c'est ce qui permet d'enchaîner. */
	@Redirect(method = "knockback(DDDLnet/minecraft/world/damagesource/DamageSource;FZ)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;onGround()Z"))
	private boolean cabane$reculEnLair(LivingEntity e) { return e instanceof Player || e.onGround(); }

	@ModifyVariable(method = "hurtServer", at = @At("HEAD"), argsOnly = true)
	private float cabane$parade(float degats, ServerLevel l, DamageSource s) { return Combat.recus((LivingEntity) (Object) this, s, degats); }

	/** L'épée réduit, elle ne bloque pas comme un bouclier. */
	@Inject(method = "applyItemBlocking", at = @At("HEAD"), cancellable = true)
	private void cabane$pasUnBouclier(ServerLevel l, DamageSource s, float degats, CallbackInfoReturnable<Optional<Float>> ci) {
		if (Combat.pare((LivingEntity) (Object) this)) ci.setReturnValue(Optional.empty());
	}
}
