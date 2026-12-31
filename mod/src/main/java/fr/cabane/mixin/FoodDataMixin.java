package fr.cabane.mixin;

import fr.cabane.Combat;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.food.FoodData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(FoodData.class)
abstract class FoodDataMixin {
	/** 20 est le niveau de faim qui déclenche le soin rapide : hors d'atteinte pendant un combat entre joueurs, il reste le soin lent. */
	@ModifyConstant(method = "tick", constant = @Constant(intValue = 20))
	private int cabane$soinLent(int faim, ServerPlayer p) { return Combat.contreJoueur(p) ? 21 : faim; }
}
