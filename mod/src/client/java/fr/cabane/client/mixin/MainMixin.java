package fr.cabane.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import fr.cabane.client.Reglages;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Nos objets à la première personne, à la taille choisie par le joueur. */
@Mixin(FirstPersonHandsAndItemsRenderer.class)
abstract class MainMixin {
	@Inject(method = "submitArmWithItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V"))
	private void cabane$taille(PlayerRenderState joueur, FirstPersonHandsAndItemsRenderState etat, float a, float b, InteractionHand main, float c, ItemStack s, float d, PoseStack p, SubmitNodeCollector n, int lumiere, CallbackInfo ci) {
		if (Reglages.armes() == 100 || !BuiltInRegistries.ITEM.getKey(s.getItem()).getNamespace().equals("cabane")) return;
		float k = Reglages.armes() / 100f;
		p.scale(k, k, k);
	}
}
