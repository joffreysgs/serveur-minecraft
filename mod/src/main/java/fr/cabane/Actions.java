package fr.cabane;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;

/** Ce que les écrans demandent. Un joueur peut envoyer n'importe quoi : tout est revérifié ici ou dans la méthode appelée. */
final class Actions {
	private static final Map<UUID, Integer> compte = new HashMap<>();

	static void seconde() { compte.clear(); }

	static void recevoir(ServerPlayer p, String texte) {
		if (compte.merge(p.getUUID(), 1, Integer::sum) > 15) return;
		String[] m = texte.split(" ");
		try {
			traiter(p, m);
		} catch (NumberFormatException | ArrayIndexOutOfBoundsException e) {
			Cabane.LOG.warn("Action mal écrite de {} : {}", Outils.nom(p), texte.replaceAll("\\R", " "));
		}
	}

	private static void traiter(ServerPlayer p, String[] m) {
		switch (m[0]) {
			case "ouvrir" -> ouvrir(p, m[1]);
			case "maison" -> Lieux.maison(p, m[1]);
			case "poser" -> { Lieux.poserMaison(p, null); ouvrir(p, "menu"); }
			case "oter" -> { Lieux.oterMaison(p, m[1]); ouvrir(p, "menu"); }
			case "lieu" -> Lieux.lieu(p, m[1]);
			case "rejoindre" -> Lieux.demander(p, m[1]);
			case "cadeau" -> { Economie.cadeau(p); ouvrir(p, "menu"); }
			case "acheter" -> { Economie.acheter(p, m[1], Integer.parseInt(m[2])); ouvrir(p, "boutique"); }
			case "vendre" -> { Economie.vendre(p, m[1], Integer.parseInt(m[2])); ouvrir(p, "boutique"); }
			case "quete" -> { Economie.recevoirQuete(p, Integer.parseInt(m[1])); ouvrir(p, "quetes"); }
			case "defier" -> Duels.defier(p, m[1], m[2], Integer.parseInt(m[3]));
			case "repondre" -> Duels.repondre(p, m[1].equals("oui"));
			case "file" -> { Duels.file(p, m[1]); if (!Duels.occupe(p)) ouvrir(p, "duels"); }
			case "boss" -> { Boss.rejoindre(p, m.length > 1 ? m[1] : null); ouvrir(p, "boss"); }
			case "troquer" -> { Economie.troquer(p, m[1], m[2]); ouvrir(p, "troc"); }
			case "parcelle" -> {
				if (m[1].equals("proteger") && Zone.dedans(p)) Outils.refuser(p, "Le spawn est déjà protégé pour tout le monde.");
				else if (m[1].equals("proteger") || m[1].equals("liberer"))
					Outils.serveur.getCommands().performPrefixedCommand(p.createCommandSourceStack(), "openpac-claims " + (m[1].equals("proteger") ? "claim" : "unclaim"));
			}
			case "crypte" -> { Cryptes.demander(p, m[1]); if (!Cryptes.occupe(p)) ouvrir(p, "cryptes"); }
			case "broyer" -> { Machines.broyer(p, m[1], Integer.parseInt(m[2])); ouvrir(p, "broyeur"); }
			case "forger" -> { Machines.forger(p, m[1]); ouvrir(p, "forge"); }
			case "saut" -> { if (Materiaux.saute(p)) p.resetFallDistance(); }
			case "moderer" -> Moderation.agir(p, m);
			default -> { }
		}
	}

	static void ouvrir(ServerPlayer p, String page) {
		Donnees.Joueur j = Donnees.de(p);
		JsonObject o = new JsonObject();
		o.addProperty("page", page);
		o.addProperty("nom", Outils.nom(p));
		o.addProperty("grade", j.grade.nom);
		o.addProperty("fond", j.grade.fond);
		o.addProperty("encre", j.grade.encre);
		o.addProperty("pieces", j.pieces);
		o.addProperty("heures", j.secondes / 3600);
		o.addProperty("cadeau", Economie.cadeauPret(j));
		switch (page) {
			case "menu" -> {
				o.add("maisons", liste(j.maisons.keySet()));
				o.addProperty("maximum", Lieux.maximum(p));
				o.addProperty("amis", Outils.serveur.getPlayerCount() - 1);
				o.addProperty("equipe", Moderation.modere(p));
				JsonObject quete = Economie.queteEnCours(p);
				if (quete != null) o.add("quete", quete);
			}
			case "lieux" -> o.add("lieux", liste(Donnees.tout.lieux.keySet()));
			case "amis" -> {
				JsonArray a = new JsonArray();
				for (ServerPlayer c : Outils.serveur.getPlayerList().getPlayers()) if (c != p) a.add(Outils.nom(c));
				o.add("amis", a);
			}
			case "boutique" -> o.add("articles", Economie.boutique(p));
			case "troc" -> o.add("troc", Economie.troc(p));
			case "aventure" -> { Zone.aventure(p); return; }
			case "quetes" -> Economie.remplirProgres(p, o);
			case "duels" -> Duels.remplir(p, o);
			case "boss" -> Boss.remplir(p, o);
			case "metier0", "metier1", "metier2", "metier3", "metier4", "metier5" -> { Economie.remplirProgres(p, o); Metiers.remplir(p, page.charAt(6) - '0', o); o.addProperty("page", "metier"); }
			case "cryptes" -> Cryptes.remplir(p, o);
			case "broyeur" -> Machines.remplirBroyeur(p, o);
			case "forge" -> Machines.remplirForge(p, o);
			case "parcelles" -> o.addProperty("parcelle", Parcelles.nom(p));
			case "grades", "regles" -> { }
			default -> { return; }
		}
		Reseau.envoyer(p, "ecran", o);
	}

	private static JsonArray liste(Iterable<String> l) {
		JsonArray a = new JsonArray();
		for (String s : l) a.add(s);
		return a;
	}
}
