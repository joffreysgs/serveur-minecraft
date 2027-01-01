package fr.cabane;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;

/** Tout ce que le mod retient, dans un fichier lisible du dossier du monde (donc inclus dans les sauvegardes). */
public final class Donnees {
	static final class Lieu {
		String dim; double x, y, z; float yaw, pitch;
	}

	static final class Joueur {
		String nom = "";
		Grade grade = Grade.JOUEUR;
		long pieces = 100, secondes;
		Map<String, Integer> metiers = new TreeMap<>();
		Map<String, Lieu> maisons = new LinkedHashMap<>();
		Lieu retour;
		String jourQuetes = "", jourCadeau = "", jourVentes = "";
		int[] progres = new int[3];
		boolean[] recues = new boolean[3];
		int serie, victoires, defaites, boss;
		long ventes;
		int cryptesFinies;
		/** Dernier jour où chaque niveau des Cryptes a donné son butin entier. */
		Map<String, String> cryptes = new TreeMap<>();
		boolean gele;
		/** Vrai quand le bonus du casque en astrium est posé sur le joueur. */
		transient boolean souffle;
		/** Boss déjà vaincus, et dernier jour où chacun a donné son matériau à coup sûr. */
		Map<String, String> bossJour = new TreeMap<>();
		/** Inventaire mis de côté pendant un duel, et endroit où revenir : gardés tant qu'ils n'ont pas été rendus. */
		JsonArray sac;
		Lieu avantArene;
		String modeAvant;
		/** Où revenir en quittant le mode spectateur. */
		Lieu avantSpectateur;
	}

	/** Un bloc qui travaille pour un joueur : spawner, foreuse, attrape-étoiles ou pousse ancienne. */
	static final class Ferme {
		String type, ame, minerai;
		UUID a;
		int niveau = 1, stock, charbon;
		long debut, avance, nuit;
	}

	static final class Tout {
		/** Par « dimension x y z ». */
		Map<String, Ferme> fermes = new LinkedHashMap<>();
		/** Souches récoltées, et quand elles suinteront de nouveau. */
		Map<String, Long> souches = new LinkedHashMap<>();
		Map<UUID, Joueur> joueurs = new LinkedHashMap<>();
		Map<String, Lieu> lieux = new TreeMap<>();
		/** Centre de l'île du spawn, nul tant qu'elle n'est pas construite. */
		Lieu ile;
		/** Secondes où le serveur a été allumé, jusqu'au dernier enregistrement. */
		long allume;
		/** Faux si cette île est la petite, d'avant Hautebrume. */
		boolean archipel;
	}

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static Path fichier;
	static Tout tout = new Tout();
	private static long depuis = System.nanoTime();

	/** Secondes où le serveur a été allumé, depuis toujours. Le temps du jeu ne convient pas : il s'arrête quand personne n'est connecté. */
	static long horloge() { return tout.allume + (System.nanoTime() - depuis) / 1_000_000_000; }

	static void charger(Path monde) {
		fichier = monde.resolve("cabane.json");
		tout = new Tout();
		depuis = System.nanoTime();
		if (!Files.exists(fichier)) return;
		try {
			Tout lu = GSON.fromJson(Files.readString(fichier), Tout.class);
			if (lu == null) throw new IOException("fichier vide");
			tout = lu;
		} catch (IOException | RuntimeException e) {
			// Démarrer avec des données vides écraserait celles des joueurs : mieux vaut refuser.
			throw new IllegalStateException(fichier + " est illisible. Restaure-le depuis une sauvegarde.", e);
		}
	}

	static void sauver() {
		if (fichier == null) return;
		long neuves = horloge() - tout.allume;
		tout.allume += neuves;
		depuis += neuves * 1_000_000_000;
		Path tmp = fichier.resolveSibling("cabane.json.tmp");
		try {
			Files.writeString(tmp, GSON.toJson(tout));
			Files.move(tmp, fichier, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
		} catch (IOException e) {
			Cabane.LOG.error("Les données n'ont pas pu être enregistrées", e);
		}
	}

	static Joueur de(ServerPlayer p) {
		Joueur j = tout.joueurs.computeIfAbsent(p.getUUID(), u -> new Joueur());
		j.nom = Outils.nom(p);
		return j;
	}

	static Joueur parNom(String nom) {
		for (Joueur j : tout.joueurs.values()) if (j.nom.equalsIgnoreCase(nom)) return j;
		return null;
	}
}
