package fr.cabane.mixin;

import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Combat de la 1.7, côté attaquant. */
@Mixin(Player.class)
abstract class PlayerMixin extends LivingEntity {
	private PlayerMixin(EntityType<? extends LivingEntity> t, Level l) { super(t, l); }

	/** Plus de recharge entre deux coups. Les lances gardent la leur : elles n'existaient pas. */
	@Inject(method = "getCurrentItemAttackStrengthDelay", at = @At("HEAD"), cancellable = true)
	private void cabane$sansRecharge(CallbackInfoReturnable<Float> ci) {
		if (!getMainHandItem().has(DataComponents.MINIMUM_ATTACK_CHARGE)) ci.setReturnValue(.01f);
	}

	/** Un coup touche une seule cible. */
	@Inject(method = "isSweepAttack", at = @At("HEAD"), cancellable = true)
	private void cabane$sansBalayage(CallbackInfoReturnable<Boolean> ci) { ci.setReturnValue(false); }

	/** On peut faire un coup critique en courant. */
	@Redirect(method = "canCriticalAttack", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;isSprinting()Z"))
	private boolean cabane$critiqueEnCourant(Player p) { return false; }

	/** Le recul d'un coup donné en courant s'ajoute au premier au lieu de le diviser par deux. */
	@Redirect(method = "causeExtraKnockback", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;knockback(DDDLnet/minecraft/world/damagesource/DamageSource;FZ)V"))
	private void cabane$reculEnCourant(LivingEntity cible, double force, double x, double z, DamageSource s, float degats, boolean pare) {
		if (!(cible instanceof Player)) { cible.knockback(force, x, z, s, degats, pare); return; }
		double reste = 1 - cible.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
		if (reste > 0) cible.push(-x * force * reste, .1, -z * force * reste);
	}

	/** Boules de neige, œufs et canne à pêche repoussent de nouveau les joueurs : un coup presque sans dégât, car zéro serait ignoré. */
	@ModifyVariable(method = "hurtServer", at = @At("HEAD"), argsOnly = true)
	private float cabane$projectileSansDegat(float degats, ServerLevel l, DamageSource s) {
		Entity d = s.getDirectEntity();
		return degats == 0 && d instanceof Projectile ? .001f : degats;
	}

	/** Les joueurs étaient un peu plus faciles à toucher. */
	@Override
	public float getPickRadius() { return .1f; }
}
