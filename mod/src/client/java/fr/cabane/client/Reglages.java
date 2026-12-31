package fr.cabane.client;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

/** Le choix de ce joueur, gardé sur son ordinateur : la taille de nos armes à l'écran, en pour cent. */
public final class Reglages {
	private static final Path FICHIER = FabricLoader.getInstance().getConfigDir().resolve("hautebrume.txt");
	private static int armes = lire();

	private static int lire() {
		try { return Math.clamp(Integer.parseInt(Files.readString(FICHIER).trim()), 40, 120); } catch (IOException | NumberFormatException e) { return 100; }
	}

	public static int armes() { return armes; }

	static void changer() {
		armes = armes >= 120 ? 40 : armes + 20;
		// Non enregistré, le réglage vaut quand même jusqu'à la fermeture du jeu.
		try { Files.writeString(FICHIER, "" + armes); } catch (IOException e) { org.slf4j.LoggerFactory.getLogger("Cabane").warn("Réglage non enregistré", e); }
	}
}
