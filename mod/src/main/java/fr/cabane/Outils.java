package fr.cabane;

import com.google.gson.JsonObject;
import java.time.LocalDate;
import java.util.Locale;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** Petites fonctions partagées. Les effets sur le monde passent par les commandes du jeu, plus stables d'une version à l'autre. */
final class Outils {
	static MinecraftServer serveur;

	static void run(String commande) {
		serveur.getCommands().performPrefixedCommand(serveur.createCommandSourceStack().withSuppressedOutput(), commande);
	}

	static String nom(ServerPlayer p) { return p.getGameProfile().name(); }

	static ServerPlayer enLigne(String nom) { return serveur.getPlayerList().getPlayerByName(nom); }

	static String jour() { return LocalDate.now().toString(); }

	static String dimension(ServerPlayer p) { return p.level().dimension().identifier().toString(); }

	static String nombre(long n) { return String.format(Locale.FRANCE, "%,d", n).replace('\u202f', ' ').replace('\u00a0', ' '); }

	static int couleur(String hex) { return Integer.parseInt(hex.substring(1), 16); }

	static MutableComponent texte(String s, String couleur) { return Component.literal(s).withStyle(st -> st.withColor(couleur(couleur))); }

	static void dire(ServerPlayer p, String s) { p.sendSystemMessage(texte(s, "#f2f5fc")); }

	static void refuser(ServerPlayer p, String s) { p.sendSystemMessage(texte(s, "#ffb59e")); }

	static void annoncer(Component c) { serveur.getPlayerList().broadcastSystemMessage(c, false); }

	static MutableComponent bouton(String s, String commande) {
		return Component.literal(" [" + s + "]").withStyle(st -> st.withColor(couleur("#ffb84a")).withClickEvent(new ClickEvent.RunCommand(commande)));
	}

	static void titre(String cible, String titre, String sous, String couleur) {
		run("title " + cible + " times 5 40 10");
		run("title " + cible + " subtitle " + json(sous, "#f2f5fc"));
		run("title " + cible + " title " + json(titre, couleur));
	}

	static void son(String cible, String son) { run("execute as " + cible + " at @s run playsound minecraft:" + son + " master @s"); }

	static String json(String texte, String couleur) {
		JsonObject o = new JsonObject();
		o.addProperty("text", texte);
		o.addProperty("color", couleur);
		return o.toString();
	}

	static Donnees.Lieu ici(ServerPlayer p) {
		Donnees.Lieu l = new Donnees.Lieu();
		l.dim = dimension(p);
		l.x = p.getX(); l.y = p.getY(); l.z = p.getZ();
		l.yaw = p.getYRot(); l.pitch = p.getXRot();
		return l;
	}

	static void aller(ServerPlayer p, Donnees.Lieu l) {
		run(String.format(Locale.ROOT, "execute in %s run tp %s %.3f %.3f %.3f %.1f %.1f", l.dim, nom(p), l.x, l.y, l.z, l.yaw, l.pitch));
	}

	private static final String[] ATTRIBUTS = {"movement_speed", "jump_strength", "block_interaction_range", "entity_interaction_range"};

	static void immobiliser(String nom, boolean oui) {
		for (String a : ATTRIBUTS) {
			run("attribute " + nom + " minecraft:" + a + " modifier remove cabane:gel");
			if (oui) run("attribute " + nom + " minecraft:" + a + " modifier add cabane:gel -1 add_multiplied_total");
		}
	}
}
