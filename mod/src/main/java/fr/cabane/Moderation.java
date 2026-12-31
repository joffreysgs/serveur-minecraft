package fr.cabane;

import com.google.gson.JsonObject;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.server.permissions.PermissionLevel;

/** Le panneau /ff et les grades. Un membre de l'équipe ne peut agir que sur quelqu'un de moins gradé que lui. */
final class Moderation {
	static final List<String> RAISONS = List.of("Grief", "Vol", "Triche", "Insultes", "Spam", "Autre");
	static final List<String> DUREES = List.of("10m", "1h", "1d", "7d", "30d", "definitif");

	static boolean operateur(ServerPlayer p) { return Outils.serveur.getPlayerList().isOp(p.nameAndId()); }

	static boolean modere(ServerPlayer p) { return Donnees.de(p).grade.equipe() || operateur(p); }

	static boolean administre(ServerPlayer p) { return Donnees.de(p).grade.ordinal() <= Grade.ADMIN.ordinal() || operateur(p); }

	static void ouvrir(ServerPlayer p, String nom) {
		if (!modere(p)) { Outils.refuser(p, "Cette commande est réservée à l'équipe."); return; }
		Donnees.Joueur j = Donnees.parNom(nom);
		if (j == null) { Outils.refuser(p, "Aucun joueur nommé " + nom + " n'est encore venu."); return; }
		ServerPlayer c = Outils.enLigne(j.nom);
		JsonObject o = new JsonObject();
		o.addProperty("nom", j.nom);
		o.addProperty("grade", j.grade.nom);
		o.addProperty("fond", j.grade.fond);
		o.addProperty("encre", j.grade.encre);
		o.addProperty("enLigne", c != null);
		o.addProperty("gele", j.gele);
		o.addProperty("spectateur", p.isSpectator());
		o.addProperty("xray", Xray.actif(p));
		if (c != null) {
			o.addProperty("vie", Math.round(c.getHealth()));
			o.addProperty("faim", c.getFoodData().getFoodLevel());
			o.addProperty("ou", monde(c) + ", " + c.getBlockX() + " " + c.getBlockY() + " " + c.getBlockZ());
		} else o.addProperty("ou", "Déconnecté");
		o.addProperty("bilan", Outils.nombre(j.pieces) + " pièces, " + j.secondes / 3600 + " h de jeu");
		Reseau.envoyer(p, "moderation", o);
	}

	static String monde(ServerPlayer p) {
		return switch (Outils.dimension(p)) {
			case "minecraft:overworld" -> "Surface";
			case "minecraft:the_nether" -> "Nether";
			case "minecraft:the_end" -> "End";
			case Arene.DIM -> "Arène";
			default -> "Ailleurs";
		};
	}

	/** Lance une commande au nom du modérateur, avec les droits qu'il faut : le journal garde ainsi le bon auteur. */
	private static void commander(ServerPlayer p, String c) {
		Outils.serveur.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(LevelBasedPermissionSet.forLevel(PermissionLevel.byId(3))), c);
	}

	static void agir(ServerPlayer p, String[] m) {
		if (!modere(p) || m.length < 2) return;
		String quoi = m[1];
		if (quoi.equals("invisible")) { commander(p, "vanish"); return; }
		if (quoi.equals("spectateur") || quoi.equals("xray")) {
			if (Lieux.libre(p, true)) { if (quoi.equals("xray")) Xray.basculer(p); else spectateur(p); }
			return;
		}
		if (m.length < 3) return;
		Donnees.Joueur j = Donnees.parNom(m[2]);
		if (j == null) return;
		ServerPlayer c = Outils.enLigne(j.nom);
		boolean soi = c == p;
		if (!soi && !operateur(p) && j.grade.ordinal() <= Donnees.de(p).grade.ordinal()) { Outils.refuser(p, j.nom + " est au moins aussi gradé que toi."); return; }
		switch (quoi) {
			case "avertir", "expulser", "mute", "ban" -> {
				if (m.length < 5 || !RAISONS.contains(m[3]) || !DUREES.contains(m[4]) || soi) return;
				String fin = " " + j.nom + " ", raison = m[3], d = m[4];
				commander(p, switch (quoi) {
					case "avertir" -> "warn" + fin + raison;
					case "expulser" -> "kick" + fin + raison;
					case "mute" -> d.equals("definitif") ? "mute" + fin + raison : "tempmute" + fin + d + " " + raison;
					default -> d.equals("definitif") ? "ban" + fin + raison : "tempban" + fin + d + " " + raison;
				});
				return;
			}
			case "demute" -> { commander(p, "unmute " + j.nom); return; }
			default -> { }
		}
		if (c == null) { Outils.refuser(p, j.nom + " n'est plus en ligne."); return; }
		switch (quoi) {
			case "voir" -> { if (Lieux.libre(p, true)) { Donnees.de(p).retour = Outils.ici(p); Outils.aller(p, Outils.ici(c)); } }
			case "ramener" -> { if (!Duels.occupe(c) && !Boss.occupe(c)) { Donnees.de(c).retour = Outils.ici(c); Outils.aller(c, Outils.ici(p)); } else Outils.refuser(p, j.nom + " est en plein combat."); }
			case "geler" -> {
				if (Duels.occupe(c) || Boss.occupe(c)) { Outils.refuser(p, j.nom + " est en plein combat."); return; }
				j.gele = !j.gele;
				Outils.immobiliser(j.nom, j.gele);
				Outils.titre(j.nom, j.gele ? "Tu es gelé" : "Tu es libre", j.gele ? "Un modérateur veut te parler" : "", j.gele ? "#6fc3d8" : "#8fc255");
				Donnees.sauver();
				ouvrir(p, j.nom);
			}
			case "soigner" -> { Arene.soigner(c); ouvrir(p, j.nom); }
			case "inventaire" -> commander(p, "view inv " + j.nom);
			case "coffre" -> commander(p, "view echest " + j.nom);
			default -> { }
		}
	}

	/** Entre en spectateur, ou revient en survie là où on était : sinon on se servirait directement dans ce qu'on a vu. */
	static void spectateur(ServerPlayer p) {
		Donnees.Joueur j = Donnees.de(p);
		boolean sort = p.isSpectator();
		if (sort && j.avantSpectateur != null) Outils.aller(p, j.avantSpectateur);
		j.avantSpectateur = sort ? null : Outils.ici(p);
		Donnees.sauver();
		Outils.run("gamemode " + (sort ? "survival" : "spectator") + " " + Outils.nom(p));
	}

	static void preparerEquipes() {
		for (Grade g : Grade.values()) {
			String t = equipe(g);
			Outils.run("team add " + t);
			Outils.run("team modify " + t + " prefix " + Outils.json("[" + g.nom + "] ", g == Grade.JOUEUR ? "#b8a78e" : g == Grade.MODO ? g.fond : eclaircir(g.fond)));
		}
	}

	private static String equipe(Grade g) { return "cabane_" + g.ordinal(); }

	private static String eclaircir(String hex) {
		int c = Outils.couleur(hex), r = 0;
		for (int d = 16; d >= 0; d -= 8) { int v = c >> d & 255; r = r << 8 | v + (255 - v) / 4; }
		return String.format("#%06x", r);
	}

	static void afficherGrade(ServerPlayer p) { Outils.run("team join " + equipe(Donnees.de(p).grade) + " " + Outils.nom(p)); }

	static boolean grader(String nom, Grade g) {
		Donnees.Joueur j = Donnees.parNom(nom);
		if (j == null) return false;
		j.grade = g;
		Donnees.sauver();
		ServerPlayer p = Outils.enLigne(j.nom);
		if (p != null) { afficherGrade(p); Outils.serveur.getCommands().sendCommands(p); Outils.dire(p, "Tu es maintenant " + g.nom + "."); }
		return true;
	}
}
