package fr.cabane;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

/** Le serveur envoie du JSON à afficher, le joueur renvoie une action en texte. Toutes les règles restent côté serveur. */
public final class Reseau {
	public record Etat(String json) implements CustomPacketPayload {
		public static final Type<Etat> TYPE = new Type<>(id("etat"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Etat> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(1 << 18), Etat::json, Etat::new);
		@Override public Type<Etat> type() { return TYPE; }
	}

	public record Action(String texte) implements CustomPacketPayload {
		public static final Type<Action> TYPE = new Type<>(id("action"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Action> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(200), Action::texte, Action::new);
		@Override public Type<Action> type() { return TYPE; }
	}

	static Identifier id(String chemin) { return Identifier.fromNamespaceAndPath("cabane", chemin); }

	static void enregistrer() {
		PayloadTypeRegistry.clientboundPlay().register(Etat.TYPE, Etat.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Action.TYPE, Action.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Action.TYPE, (a, ctx) -> Actions.recevoir(ctx.player(), a.texte()));
	}

	static void envoyer(ServerPlayer p, String genre, JsonObject o) {
		if (!ServerPlayNetworking.canSend(p, Etat.TYPE)) return;
		o.addProperty("genre", genre);
		ServerPlayNetworking.send(p, new Etat(o.toString()));
	}
}
