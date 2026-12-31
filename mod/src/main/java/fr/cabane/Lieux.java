package fr.cabane;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import net.minecraft.server.level.ServerPlayer;

/** Maisons, lieux publics, téléportation entre amis et retour. */
final class Lieux {
	static final Pattern NOM = Pattern.compile("[\\p{L}0-9_-]{1,16}");
	private static final int MAISONS = 3, MAISONS_HABITUE = 5;

	private record Demande(UUID de, long fin) {}

	private static final Map<UUID, Demande> demandes = new HashMap<>();

	static void vider() { demandes.clear(); }

	/** Faux pour un joueur gelé, en duel ou face à un boss : il ne peut ni se téléporter ni commencer autre chose. */
	static boolean libre(ServerPlayer p, boolean expliquer) {
		String non = Donnees.de(p).gele ? "Tu es gelé par un modérateur." : Duels.occupe(p) ? "Finis d'abord ton duel." : Boss.occupe(p) ? "Finis d'abord le combat." : Cryptes.occupe(p) ? "Tu es dans les Cryptes. Pour sortir : /cryptes quitter." : null;
		if (non != null && expliquer) Outils.refuser(p, non);
		return non == null;
	}

	static void partir(ServerPlayer p, Donnees.Lieu l, String ou) {
		if (!libre(p, true)) return;
		if (Zone.enCombat(p)) { Outils.refuser(p, "Tu es en plein combat. Attends 15 secondes sans te battre."); return; }
		Donnees.de(p).retour = Outils.ici(p);
		Outils.aller(p, l);
		Outils.son(Outils.nom(p), "entity.enderman.teleport");
		Outils.dire(p, ou);
	}

	static int maximum(ServerPlayer p) { return Donnees.de(p).grade == Grade.JOUEUR ? MAISONS : MAISONS_HABITUE; }

	static void maison(ServerPlayer p, String nom) {
		Map<String, Donnees.Lieu> m = Donnees.de(p).maisons;
		if (nom == null && !m.isEmpty()) nom = m.keySet().iterator().next();
		Donnees.Lieu l = nom == null ? null : m.get(nom);
		if (l == null) { Outils.refuser(p, nom == null ? "Tu n'as pas encore de maison. Tape /sethome là où tu veux revenir." : "Tu n'as pas de maison nommée " + nom + "."); return; }
		partir(p, l, (nom.equals("spawn") ? "Te voilà au spawn." : "Te voilà à " + nom + "."));
	}

	static void poserMaison(ServerPlayer p, String nom) {
		Map<String, Donnees.Lieu> m = Donnees.de(p).maisons;
		for (int i = 1; nom == null; i++) if (!m.containsKey("Maison" + i)) nom = "Maison" + i;
		if (!NOM.matcher(nom).matches()) { Outils.refuser(p, "Le nom doit faire 1 à 16 lettres ou chiffres, sans espace."); return; }
		if (!libre(p, true) || Arene.dedans(p)) return;
		if (p.isSpectator()) { Outils.refuser(p, "Reviens d'abord en survie."); return; }
		if (!m.containsKey(nom) && m.size() >= maximum(p)) { Outils.refuser(p, "Tu as déjà " + m.size() + " maisons. Supprime-en une avec /delhome."); return; }
		m.put(nom, Outils.ici(p));
		Donnees.sauver();
		Outils.dire(p, "Maison " + nom + " enregistrée ici.");
	}

	static void oterMaison(ServerPlayer p, String nom) {
		if (Donnees.de(p).maisons.remove(nom) == null) Outils.refuser(p, "Tu n'as pas de maison nommée " + nom + ".");
		else Outils.dire(p, "Maison " + nom + " supprimée.");
	}

	static void lieu(ServerPlayer p, String nom) {
		Donnees.Lieu l = Donnees.tout.lieux.get(nom);
		if (l == null) { Outils.refuser(p, "Ce lieu n'existe pas encore. Un admin peut le créer avec /setwarp " + nom + "."); return; }
		partir(p, l, (nom.equals("spawn") ? "Te voilà au spawn." : "Te voilà à " + nom + "."));
	}

	static void poserLieu(ServerPlayer p, String nom) {
		if (!NOM.matcher(nom).matches()) { Outils.refuser(p, "Le nom doit faire 1 à 16 lettres ou chiffres, sans espace."); return; }
		Donnees.tout.lieux.put(nom, Outils.ici(p));
		Donnees.sauver();
		Outils.dire(p, "Lieu public " + nom + " enregistré ici.");
	}

	static void retour(ServerPlayer p) {
		Donnees.Lieu l = Donnees.de(p).retour;
		if (l == null) Outils.refuser(p, "Il n'y a nulle part où revenir.");
		else partir(p, l, "Te voilà revenu.");
	}

	static void demander(ServerPlayer p, String nom) {
		ServerPlayer c = Outils.enLigne(nom);
		if (c == null || c == p) { Outils.refuser(p, "Ce joueur n'est pas en ligne."); return; }
		if (!libre(p, true)) return;
		demandes.put(c.getUUID(), new Demande(p.getUUID(), System.currentTimeMillis() + 60_000));
		Outils.dire(p, "Demande envoyée à " + Outils.nom(c) + ".");
		c.sendSystemMessage(Outils.texte(Outils.nom(p) + " veut te rejoindre.", "#ffb84a").append(Outils.bouton("Accepter", "/tpaccept")).append(Outils.bouton("Refuser", "/tpdeny")));
		Outils.son(Outils.nom(c), "block.note_block.bell");
	}

	static void repondre(ServerPlayer p, boolean oui) {
		Demande d = demandes.remove(p.getUUID());
		ServerPlayer c = d == null ? null : Outils.serveur.getPlayerList().getPlayer(d.de);
		if (c == null || d.fin < System.currentTimeMillis()) { Outils.refuser(p, "Tu n'as pas de demande en attente."); return; }
		if (!oui) { Outils.dire(c, Outils.nom(p) + " préfère rester seul."); return; }
		if (!libre(p, true)) return;
		partir(c, Outils.ici(p), "Te voilà près de " + Outils.nom(p) + ".");
	}
}
