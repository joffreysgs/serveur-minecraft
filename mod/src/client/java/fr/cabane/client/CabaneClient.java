package fr.cabane.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.InputConstants;
import fr.cabane.Materiaux;
import fr.cabane.Reseau;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public final class CabaneClient implements ClientModInitializer {
	/** Dernières infos reçues du serveur, ou null ailleurs que sur la Cabane : l'interface du jeu reste alors normale. */
	static JsonObject hud;

	@Override
	public void onInitializeClient() {
		KeyMapping menu = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.cabane.menu", InputConstants.Type.KEYBOARD, InputConstants.KEY_H,
			KeyMapping.Category.register(Identifier.fromNamespaceAndPath("cabane", "cabane"))));
		ClientTickEvents.END_CLIENT_TICK.register(c -> { while (menu.consumeClick()) if (c.player != null) envoyer("ouvrir menu"); });
		ClientTickEvents.END_CLIENT_TICK.register(CabaneClient::sauter);
		ClientTickEvents.END_CLIENT_TICK.register(VueXray::instant);
		ClientPlayConnectionEvents.DISCONNECT.register((h, c) -> { hud = null; VueXray.recevoir(new JsonObject()); });
		ClientPlayNetworking.registerGlobalReceiver(Reseau.Etat.TYPE, (e, ctx) -> {
			JsonObject o = JsonParser.parseString(e.json()).getAsJsonObject();
			switch (o.get("genre").getAsString()) {
				case "hud" -> hud = o;
				case "xray" -> VueXray.recevoir(o);
				case "ecran" -> {
					if (ctx.client().gui.screen() instanceof EcranMenu m) m.recevoir(o);
					else ctx.client().gui.setScreen(new EcranMenu(o));
				}
				case "moderation" -> {
					if (ctx.client().gui.screen() instanceof EcranModeration m) m.recevoir(o);
					else ctx.client().gui.setScreen(new EcranModeration(o));
				}
				default -> { }
			}
		});
		// Sans recharge, la vitesse d'attaque n'a plus de sens.
		ItemTooltipCallback.EVENT.register((objet, ctx, drapeau, lignes) -> {
			lignes.removeIf(l -> l.getString().contains(Component.translatable("attribute.name.attack_speed").getString()));
			// Où trouver ce matériau, ce que fait cette arme.
			Identifier id = BuiltInRegistries.ITEM.getKey(objet.getItem());
			String aide = "aide.cabane." + id.getPath();
			if (id.getNamespace().equals("cabane") && Language.getInstance().has(aide)) lignes.add(Math.min(1, lignes.size()), Component.translatable(aide).withStyle(st -> st.withColor(0xB9C3DC)));
		});
		Hud.enregistrer();
		EcranCoffre.enregistrer();
		Creature3D.enregistrer();
		Armure3D.enregistrer();
	}

	private static boolean appuye, saute;

	/** Bottes en astrium : un seul saut de plus, jusqu'à toucher le sol. */
	private static void sauter(Minecraft c) {
		var p = c.player;
		if (p == null) return;
		boolean touche = c.options.keyJump.isDown(), neuf = touche && !appuye;
		appuye = touche;
		if (p.onGround() || p.isInWater() || p.onClimbable()) { saute = false; return; }
		if (!neuf || saute || hud == null || p.getAbilities().flying || p.isSpectator() || p.isPassenger() || !Materiaux.saute(p)) return;
		saute = true;
		var v = p.getDeltaMovement();
		p.setDeltaMovement(v.x, .5, v.z);
		envoyer("saut");
	}

	static void envoyer(String action) { if (ClientPlayNetworking.canSend(Reseau.Action.TYPE)) ClientPlayNetworking.send(new Reseau.Action(action)); }

	static Minecraft jeu() { return Minecraft.getInstance(); }
}
