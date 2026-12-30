package fr.cabane;

import java.lang.reflect.Method;
import java.util.UUID;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** Lit le propriétaire d'une parcelle dans Open Parties and Claims, sans en dépendre : absent ou changé, on n'affiche rien. */
final class Parcelles {
	private static boolean mort;

	static String nom(ServerPlayer p) {
		if (mort) return "";
		try {
			Object api = Class.forName("xaero.pac.common.server.api.OpenPACServerAPI").getMethod("get", MinecraftServer.class).invoke(null, Outils.serveur);
			Object gestion = api.getClass().getMethod("getServerClaimsManager").invoke(api);
			Method lire = Class.forName("xaero.pac.common.server.claims.api.IServerClaimsManagerAPI").getMethod("get", Identifier.class, int.class, int.class);
			Object claim = lire.invoke(gestion, p.level().dimension().identifier(), p.getBlockX() >> 4, p.getBlockZ() >> 4);
			if (claim == null) return "";
			UUID id = (UUID) Class.forName("xaero.pac.common.claims.player.api.IPlayerChunkClaimAPI").getMethod("getPlayerId").invoke(claim);
			if (id.equals(p.getUUID())) return "Chez toi";
			Donnees.Joueur j = Donnees.tout.joueurs.get(id);
			return j == null ? "Protégée" : "Chez " + j.nom;
		} catch (ReflectiveOperationException | LinkageError e) {
			mort = true;
			Cabane.LOG.warn("Les parcelles ne seront pas affichées : {}", e.toString());
			return "";
		}
	}
}
